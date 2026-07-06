package com.example.sharemate.data.repo

import android.util.Log
import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

/**
 * Singleton repository for spaces, members, and expenses.
 *
 * ## Cache-First Architecture
 *
 * Every real-time query (members-by-space, expenses-by-space, all-spaces)
 * uses a **shared [StateFlow] cache** backed by a single Firestore snapshot
 * listener per unique query key.
 *
 * Benefits:
 *  - **Instant tab switches:** returning to a previously-visited tab emits
 *    the last-known data immediately — no loading spinner, no re-fetch.
 *  - **Real-time updates:** Firestore listeners keep the cache up-to-date
 *    in the background, exactly like Instagram / WhatsApp.
 *  - **Offline resilience:** even without network, the in-memory StateFlow
 *    retains its last value, so tab-switching still shows data.
 *  - **Single listener per query:** three screens collecting members for
 *    the same spaceId share ONE Firestore listener instead of three.
 *
 * Cache lifetime = process lifetime (repository is @Singleton via Hilt).
 * Mutations (add/delete/update) are automatically reflected because the
 * Firestore snapshot listener pushes updates through the shared StateFlow.
 */
class ExpenseRepository {
    private val db = FirebaseFirestore.getInstance()

    companion object {
        private const val TAG = "ExpenseRepo"
    }

    // ── Error state for UI ──────────────────────────────────────────────
    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState.asStateFlow()
    fun clearError() { _errorState.value = null }

    // =====================================================================
    //  CACHE INFRASTRUCTURE
    // =====================================================================

    // ── Members cache: spaceId → live StateFlow ─────────────────────────
    private val membersCache = ConcurrentHashMap<Long, MutableStateFlow<List<MemberEntity>?>>()
    private val membersListeners = ConcurrentHashMap<Long, ListenerRegistration>()

    // ── Expenses cache: spaceId → live StateFlow ────────────────────────
    private val expensesCache = ConcurrentHashMap<Long, MutableStateFlow<List<ExpenseEntity>?>>()
    private val expensesListeners = ConcurrentHashMap<Long, ListenerRegistration>()

    // ── Spaces cache: userId → live StateFlow ───────────────────────────
    private val spacesCache = ConcurrentHashMap<String, MutableStateFlow<List<SpaceEntity>?>>()
    private val spacesListeners = ConcurrentHashMap<String, ListenerRegistration>()

    // ── Space detail cache: spaceId → SpaceEntity (one-shot lookups) ────
    private val spaceDetailCache = ConcurrentHashMap<Long, SpaceEntity>()

    // ── All-members cache (global listener) ─────────────────────────────
    private var allMembersFlow: MutableStateFlow<List<MemberEntity>>? = null
    private var allMembersListener: ListenerRegistration? = null

    // ── Members-by-userId cache ─────────────────────────────────────────
    private val membersByUserIdCache = ConcurrentHashMap<String, MutableStateFlow<List<MemberEntity>>>()
    private val membersByUserIdListeners = ConcurrentHashMap<String, ListenerRegistration>()

    // ── Expenses-by-member cache ────────────────────────────────────────
    private val expensesByMemberCache = ConcurrentHashMap<Long, MutableStateFlow<List<ExpenseEntity>>>()
    private val expensesByMemberListeners = ConcurrentHashMap<Long, ListenerRegistration>()

    // =====================================================================
    //  SPACES
    // =====================================================================

    /**
     * Returns all spaces where the user is a member (shared or owned).
     *
     * **Cached:** First call starts a Firestore snapshot listener and stores
     * results in a [StateFlow]. Subsequent calls return the same flow
     * instantly — no new listener, no re-fetch.
     *
     * Legacy spaces (using old `userId` field) are migrated in a one-time
     * fire-and-forget check that does NOT block the real-time emission.
     */
    fun getAllSpaces(userId: String): StateFlow<List<SpaceEntity>?> {
        if (userId.isEmpty()) {
            return MutableStateFlow(emptyList())
        }

        return spacesCache.getOrPut(userId) {
            Log.d(TAG, "Cache MISS — starting spaces listener for user=$userId")
            val flow = MutableStateFlow<List<SpaceEntity>?>(null)

            // One-time legacy migration — runs once, never blocks the snapshot listener.
            db.collection("spaces")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener { legacySnap ->
                    legacySnap.documents.mapNotNull {
                        it.toObject(SpaceEntity::class.java)
                    }.filter { it.memberUserIds.isEmpty() }
                        .forEach { legacy ->
                            db.collection("spaces").document(legacy.id.toString())
                                .update(
                                    mapOf(
                                        "ownerUserId" to userId,
                                        "memberUserIds" to listOf(userId)
                                    )
                                )
                        }
                }

            // Real-time listener — single instance per userId
            val listener = db.collection("spaces")
                .whereArrayContains("memberUserIds", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        _errorState.value = error.localizedMessage ?: "Failed to load spaces"
                        Log.w(TAG, "Spaces listener error for user=$userId", error)
                        return@addSnapshotListener
                    }
                    _errorState.value = null
                    val spaces = snapshot?.documents?.mapNotNull {
                        it.toObject(SpaceEntity::class.java)
                    } ?: emptyList()

                    // Also update space detail cache as a side-effect
                    spaces.forEach { space -> spaceDetailCache[space.id] = space }

                    flow.value = spaces
                    Log.d(TAG, "Cache HIT — spaces updated for user=$userId, count=${spaces.size}")
                }
            spacesListeners[userId] = listener
            flow
        }
    }

    /**
     * Retrieves a single space by ID.
     *
     * **Cached:** Returns from in-memory cache if available (populated as a
     * side-effect of [getAllSpaces] and [getMembersBySpace] listeners).
     * Falls back to a Firestore read on cache miss and stores the result.
     */
    suspend fun getSpaceById(spaceId: Long): SpaceEntity? {
        // Try cache first
        spaceDetailCache[spaceId]?.let { return it }

        // Cache miss — fetch from Firestore
        return try {
            val doc = db.collection("spaces").document(spaceId.toString())
                .get().await()
            doc.toObject(SpaceEntity::class.java)?.also { space ->
                spaceDetailCache[spaceId] = space
            }
        } catch (e: Exception) {
            Log.w(TAG, "getSpaceById($spaceId) failed", e)
            null
        }
    }

    /**
     * Creates a new space. Automatically populates [ownerUserId] and
     * [memberUserIds] so the space is visible in shared-space queries.
     */
    suspend fun insertSpace(space: SpaceEntity): Long {
        val id = if (space.id == 0L) System.currentTimeMillis() else space.id
        val uid = space.userId
        val newSpace = space.copy(
            id = id,
            ownerUserId = uid.ifEmpty { space.ownerUserId },
            memberUserIds = if (space.memberUserIds.isEmpty() && uid.isNotEmpty())
                listOf(uid) else space.memberUserIds,
            adminUserIds = if (space.adminUserIds.isEmpty() && uid.isNotEmpty())
                listOf(uid) else space.adminUserIds
        )
        db.collection("spaces").document(id.toString()).set(newSpace)
        // Update cache immediately for snappy UI
        spaceDetailCache[id] = newSpace
        return id
    }

    /**
     * Fully delete a space and all its associated members and expenses.
     * Used internally when the last member leaves.
     */
    suspend fun deleteSpaceEntirely(spaceId: Long) {
        // Delete all expenses for this space
        val expensesSnap = db.collection("expenses")
            .whereEqualTo("spaceId", spaceId).get().await()
        db.runBatch { batch ->
            expensesSnap.documents.forEach { batch.delete(it.reference) }
        }.await()

        // Delete all members for this space
        val membersSnap = db.collection("members")
            .whereEqualTo("spaceId", spaceId).get().await()
        db.runBatch { batch ->
            membersSnap.documents.forEach { batch.delete(it.reference) }
        }.await()

        // Delete the space itself
        db.collection("spaces").document(spaceId.toString()).delete().await()

        // Invalidate all caches for this space
        spaceDetailCache.remove(spaceId)
        membersCache.remove(spaceId)?.let { /* flow is now stale */ }
        membersListeners.remove(spaceId)?.remove()
        expensesCache.remove(spaceId)?.let { /* flow is now stale */ }
        expensesListeners.remove(spaceId)?.remove()
    }

    suspend fun updateSpace(spaceId: Long, name: String, numberOfPeople: Int) {
        val updates = mapOf(
            "name" to name,
            "numberOfPeople" to numberOfPeople
        )
        db.collection("spaces").document(spaceId.toString()).update(updates).await()
        // Invalidate detail cache so next read gets fresh data
        spaceDetailCache.remove(spaceId)
    }

    suspend fun getSpaceNameById(spaceId: Long): String? {
        return getSpaceById(spaceId)?.name
    }

    /** Check if a user is currently a member of a space. */
    suspend fun isUserMemberOfSpace(userId: String, spaceId: Long): Boolean {
        // Try cache first
        val cached = spaceDetailCache[spaceId]
        if (cached != null) return userId in cached.memberUserIds
        // Fallback to Firestore
        val doc = db.collection("spaces").document(spaceId.toString()).get().await()
        val memberIds = doc.get("memberUserIds") as? List<*> ?: emptyList<String>()
        return userId in memberIds
    }

    /**
     * Remove a user from a shared space ("leave space").
     *
     * ## Admin Succession (WhatsApp-style)
     * - If the leaving user is an admin and the LAST admin, a random
     *   remaining member is auto-promoted to admin.
     * - If the leaving user is the LAST member, the entire space
     *   (+ members + expenses) is deleted from Firestore.
     *
     * @return [LeaveSpaceResult] describing what happened.
     */
    suspend fun leaveSpace(userId: String, spaceId: Long): LeaveSpaceResult {
        // 1. Read current space state
        val spaceDoc = db.collection("spaces").document(spaceId.toString()).get().await()
        val currentMemberIds = (spaceDoc.get("memberUserIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val currentAdminIds = (spaceDoc.get("adminUserIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val ownerUid = spaceDoc.getString("ownerUserId") ?: spaceDoc.getString("userId") ?: ""

        // Effective admin list (fallback to owner for legacy spaces)
        val effectiveAdmins = if (currentAdminIds.isEmpty() && ownerUid.isNotEmpty()) listOf(ownerUid) else currentAdminIds
        val isLeavingUserAdmin = userId in effectiveAdmins || userId == ownerUid
        val remainingMemberIds = currentMemberIds.filter { it != userId }

        // 2. LAST MEMBER → delete entire space
        if (remainingMemberIds.isEmpty()) {
            deleteSpaceEntirely(spaceId)
            return LeaveSpaceResult.SpaceDeleted
        }

        // 3. Admin succession: if leaving user is the last admin, promote a random remaining member
        var promotedUserId: String? = null
        if (isLeavingUserAdmin) {
            val remainingAdmins = effectiveAdmins.filter { it != userId && it in remainingMemberIds }
            if (remainingAdmins.isEmpty()) {
                // Pick a random remaining member to promote
                promotedUserId = remainingMemberIds.random()
                db.collection("spaces").document(spaceId.toString())
                    .update("adminUserIds", FieldValue.arrayUnion(promotedUserId)).await()
                // Transfer ownership too
                db.collection("spaces").document(spaceId.toString())
                    .update("ownerUserId", promotedUserId).await()
            }
        }

        // 4. Remove leaving user from memberUserIds and adminUserIds
        db.collection("spaces").document(spaceId.toString())
            .update("memberUserIds", FieldValue.arrayRemove(userId)).await()
        db.collection("spaces").document(spaceId.toString())
            .update("adminUserIds", FieldValue.arrayRemove(userId)).await()

        // 5. Delete the member entity linked to this userId in this space
        val membersSnap = db.collection("members")
            .whereEqualTo("spaceId", spaceId)
            .whereEqualTo("userId", userId)
            .get().await()
        membersSnap.documents.forEach { it.reference.delete().await() }

        // 6. Decrement numberOfPeople
        db.collection("spaces").document(spaceId.toString())
            .update("numberOfPeople", FieldValue.increment(-1)).await()

        // 7. Invalidate space detail cache
        spaceDetailCache.remove(spaceId)

        return if (promotedUserId != null) {
            LeaveSpaceResult.AdminSuccession(promotedUserId)
        } else {
            LeaveSpaceResult.Left
        }
    }

    /**
     * Result of a [leaveSpace] operation.
     */
    sealed class LeaveSpaceResult {
        /** User left normally. */
        object Left : LeaveSpaceResult()
        /** User was the last admin — [newAdminUserId] was auto-promoted. */
        data class AdminSuccession(val newAdminUserId: String) : LeaveSpaceResult()
        /** User was the last member — space was deleted entirely. */
        object SpaceDeleted : LeaveSpaceResult()
    }

    /** Check if a user is an admin of a space. Falls back to ownerUserId for legacy spaces. */
    suspend fun isUserAdmin(userId: String, spaceId: Long): Boolean {
        // Try cache first for speed
        val cachedSpace = spaceDetailCache[spaceId]
        if (cachedSpace != null) {
            val adminIds = cachedSpace.adminUserIds
            if (userId in adminIds) return true
            if (adminIds.isEmpty()) {
                val owner = cachedSpace.ownerUserId.ifEmpty { cachedSpace.userId }
                return userId == owner
            }
            return false
        }

        // Fallback to Firestore
        val doc = db.collection("spaces").document(spaceId.toString()).get().await()
        val adminIds = doc.get("adminUserIds") as? List<*> ?: emptyList<String>()
        if (userId in adminIds) return true
        if (adminIds.isEmpty()) {
            val owner = doc.getString("ownerUserId") ?: doc.getString("userId") ?: ""
            return userId == owner
        }
        return false
    }

    /** Promote a user to admin. */
    suspend fun addAdmin(spaceId: Long, userId: String) {
        db.collection("spaces").document(spaceId.toString())
            .update("adminUserIds", FieldValue.arrayUnion(userId)).await()
        // Invalidate so admin status refreshes
        spaceDetailCache.remove(spaceId)
    }

    /** Demote a user from admin. */
    suspend fun removeAdmin(spaceId: Long, userId: String) {
        db.collection("spaces").document(spaceId.toString())
            .update("adminUserIds", FieldValue.arrayRemove(userId)).await()
        spaceDetailCache.remove(spaceId)
    }

    /**
     * Remove a member from a space entirely (admin action).
     *
     * Handles admin succession if the removed member was the last admin,
     * and returns info about what happened so the VM can send notifications.
     *
     * @return The userId of an auto-promoted admin, or null if no succession was needed.
     */
    suspend fun removeMemberFromSpace(spaceId: Long, memberId: Long, memberUserId: String?): String? {
        var promotedUserId: String? = null

        // Handle admin succession if removing an admin
        if (!memberUserId.isNullOrEmpty()) {
            val spaceDoc = db.collection("spaces").document(spaceId.toString()).get().await()
            val currentAdminIds = (spaceDoc.get("adminUserIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val currentMemberIds = (spaceDoc.get("memberUserIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val ownerUid = spaceDoc.getString("ownerUserId") ?: spaceDoc.getString("userId") ?: ""

            val effectiveAdmins = if (currentAdminIds.isEmpty() && ownerUid.isNotEmpty()) listOf(ownerUid) else currentAdminIds
            val isRemovedUserAdmin = memberUserId in effectiveAdmins || memberUserId == ownerUid

            if (isRemovedUserAdmin) {
                val remainingMembers = currentMemberIds.filter { it != memberUserId }
                val remainingAdmins = effectiveAdmins.filter { it != memberUserId && it in remainingMembers }
                if (remainingAdmins.isEmpty() && remainingMembers.isNotEmpty()) {
                    promotedUserId = remainingMembers.random()
                    db.collection("spaces").document(spaceId.toString())
                        .update("adminUserIds", FieldValue.arrayUnion(promotedUserId)).await()
                    db.collection("spaces").document(spaceId.toString())
                        .update("ownerUserId", promotedUserId).await()
                }
            }

            // Remove from memberUserIds and adminUserIds
            db.collection("spaces").document(spaceId.toString())
                .update("memberUserIds", FieldValue.arrayRemove(memberUserId)).await()
            db.collection("spaces").document(spaceId.toString())
                .update("adminUserIds", FieldValue.arrayRemove(memberUserId)).await()
        }

        // Delete the member document
        db.collection("members").document(memberId.toString()).delete().await()

        // Decrement numberOfPeople
        db.collection("spaces").document(spaceId.toString())
            .update("numberOfPeople", FieldValue.increment(-1)).await()

        // Invalidate space detail cache
        spaceDetailCache.remove(spaceId)

        return promotedUserId
    }

    // =====================================================================
    //  MEMBERS
    // =====================================================================

    /**
     * Returns all members globally.
     *
     * **Cached:** Single shared listener + StateFlow for the entire
     * members collection. Used by balance calculations and exports.
     */
    fun getAllMembers(): StateFlow<List<MemberEntity>> {
        if (allMembersFlow == null) {
            synchronized(this) {
                if (allMembersFlow == null) {
                    Log.d(TAG, "Cache MISS — starting global members listener")
                    val flow = MutableStateFlow<List<MemberEntity>>(emptyList())
                    val listener = db.collection("members").addSnapshotListener { snapshot, e ->
                        if (e != null) {
                            _errorState.value = e.localizedMessage ?: "Failed to load members"
                            Log.w(TAG, "All-members listener error", e)
                            return@addSnapshotListener
                        }
                        _errorState.value = null
                        val members = snapshot?.documents?.mapNotNull {
                            it.toObject(MemberEntity::class.java)
                        } ?: emptyList()
                        flow.value = members
                    }
                    allMembersFlow = flow
                    allMembersListener = listener
                }
            }
        }
        return allMembersFlow!!
    }

    /**
     * Returns members for a specific space.
     *
     * **Cached:** First call for a given [spaceId] starts a Firestore
     * snapshot listener. Subsequent calls (from HomeScreen, MembersScreen,
     * SpaceScreen, etc.) return the SAME [StateFlow] — zero re-fetch,
     * instant tab switch, real-time updates still flowing.
     */
    fun getMembersBySpace(spaceId: Long): StateFlow<List<MemberEntity>?> {
        return membersCache.getOrPut(spaceId) {
            Log.d(TAG, "Cache MISS — starting members listener for space=$spaceId")
            val flow = MutableStateFlow<List<MemberEntity>?>(null)
            val listener = db.collection("members")
                .whereEqualTo("spaceId", spaceId)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        _errorState.value = e.localizedMessage ?: "Failed to load members"
                        Log.w(TAG, "Members listener error for space=$spaceId", e)
                        return@addSnapshotListener
                    }
                    _errorState.value = null
                    val members = snapshot?.documents?.mapNotNull {
                        it.toObject(MemberEntity::class.java)
                    } ?: emptyList()
                    flow.value = members
                    Log.d(TAG, "Cache HIT — members updated for space=$spaceId, count=${members.size}")
                }
            membersListeners[spaceId] = listener
            flow
        }
    }

    /**
     * Returns members associated with a specific userId.
     *
     * **Cached:** Shared listener per userId.
     */
    fun getMembersByUserId(userId: String): StateFlow<List<MemberEntity>> {
        return membersByUserIdCache.getOrPut(userId) {
            Log.d(TAG, "Cache MISS — starting members-by-userId listener for user=$userId")
            val flow = MutableStateFlow<List<MemberEntity>>(emptyList())
            val listener = db.collection("members")
                .whereEqualTo("userId", userId)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        _errorState.value = e.localizedMessage ?: "Failed to load members"
                        Log.w(TAG, "Members-by-userId listener error for user=$userId", e)
                        return@addSnapshotListener
                    }
                    _errorState.value = null
                    val members = snapshot?.documents?.mapNotNull {
                        it.toObject(MemberEntity::class.java)
                    } ?: emptyList()
                    flow.value = members
                }
            membersByUserIdListeners[userId] = listener
            flow
        }
    }

    suspend fun updateMemberUserId(memberId: Long, userId: String) {
        db.collection("members").document(memberId.toString()).update("userId", userId).await()
    }

    suspend fun insertMember(member: MemberEntity): Long {
        val id = if (member.id == 0L) System.currentTimeMillis() else member.id
        val newMember = member.copy(id = id)
        db.collection("members").document(id.toString()).set(newMember).await()
        // Keep numberOfPeople in sync
        if (member.spaceId > 0) {
            db.collection("spaces").document(member.spaceId.toString())
                .update("numberOfPeople", FieldValue.increment(1))
            // Invalidate space detail cache
            spaceDetailCache.remove(member.spaceId)
        }
        return id
    }

    suspend fun insertMembers(members: List<MemberEntity>): List<Long> {
        val ids = mutableListOf<Long>()
        db.runBatch { batch ->
            members.forEach {
                val id = if (it.id == 0L) System.currentTimeMillis() + (ids.size) else it.id // Need unique id
                val newMember = it.copy(id = id)
                val docRef = db.collection("members").document(id.toString())
                batch.set(docRef, newMember)
                ids.add(id)
            }
        }.await()
        // Keep numberOfPeople in sync — increment by the number of members added
        val spaceId = members.firstOrNull()?.spaceId ?: 0L
        if (spaceId > 0 && members.isNotEmpty()) {
            db.collection("spaces").document(spaceId.toString())
                .update("numberOfPeople", FieldValue.increment(members.size.toLong()))
            spaceDetailCache.remove(spaceId)
        }
        return ids
    }

    suspend fun deleteMember(member: MemberEntity) {
        db.collection("members").document(member.id.toString()).delete().await()
        // Keep numberOfPeople in sync
        if (member.spaceId > 0) {
            db.collection("spaces").document(member.spaceId.toString())
                .update("numberOfPeople", FieldValue.increment(-1))
            spaceDetailCache.remove(member.spaceId)
        }
    }

    suspend fun updateMemberName(memberId: Long, newName: String) {
        db.collection("members").document(memberId.toString()).update("name", newName).await()
    }

    suspend fun getMemberCountInSpace(spaceId: Long): Int {
        // Try cache first
        val cached = membersCache[spaceId]
        if (cached != null && cached.value?.isNotEmpty() == true) {
            return cached.value!!.size
        }
        // Fallback to Firestore
        val snapshot = db.collection("members").whereEqualTo("spaceId", spaceId).get().await()
        return snapshot.size()
    }

    // =====================================================================
    //  EXPENSES
    // =====================================================================

    /**
     * Returns expenses for a specific space as a real-time flow.
     *
     * **Cached:** Same pattern as members — one listener per spaceId,
     * shared across SettlementScreen, HomeScreen, ActivityScreen, etc.
     */
    fun getExpensesBySpaceFlow(spaceId: Long): StateFlow<List<ExpenseEntity>?> {
        return expensesCache.getOrPut(spaceId) {
            Log.d(TAG, "Cache MISS — starting expenses listener for space=$spaceId")
            val flow = MutableStateFlow<List<ExpenseEntity>?>(null)
            val listener = db.collection("expenses")
                .whereEqualTo("spaceId", spaceId)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        _errorState.value = e.localizedMessage ?: "Failed to load expenses"
                        Log.w(TAG, "Expenses listener error for space=$spaceId", e)
                        return@addSnapshotListener
                    }
                    _errorState.value = null
                    val expenses = snapshot?.documents?.mapNotNull {
                        it.toObject(ExpenseEntity::class.java)
                    }?.sortedBy { it.createdAt } ?: emptyList()
                    flow.value = expenses
                    Log.d(TAG, "Cache HIT — expenses updated for space=$spaceId, count=${expenses.size}")
                }
            expensesListeners[spaceId] = listener
            flow
        }
    }

    /**
     * Returns all expenses globally (real-time flow).
     * Note: This is a heavier query — prefer [getExpensesBySpaceFlow] when possible.
     */
    fun getAllExpenses(): Flow<List<ExpenseEntity>> {
        // This is rarely called; keep as non-cached callbackFlow for now
        return kotlinx.coroutines.flow.callbackFlow {
            val listener = db.collection("expenses")
                .orderBy("createdAt")
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        _errorState.value = e.localizedMessage ?: "Failed to load expenses"
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    _errorState.value = null
                    val expenses = snapshot?.documents?.mapNotNull {
                        it.toObject(ExpenseEntity::class.java)
                    } ?: emptyList()
                    trySend(expenses)
                }
            awaitClose { listener.remove() }
        }
    }

    /**
     * Returns expenses paid by a specific member.
     *
     * **Cached:** Shared listener per memberId.
     */
    fun getExpensesPaidByMember(memberId: Long): StateFlow<List<ExpenseEntity>> {
        return expensesByMemberCache.getOrPut(memberId) {
            Log.d(TAG, "Cache MISS — starting expenses-by-member listener for member=$memberId")
            val flow = MutableStateFlow<List<ExpenseEntity>>(emptyList())
            val listener = db.collection("expenses")
                .whereEqualTo("paidById", memberId)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        _errorState.value = e.localizedMessage ?: "Failed to load expenses"
                        Log.w(TAG, "Expenses-by-member listener error for member=$memberId", e)
                        return@addSnapshotListener
                    }
                    _errorState.value = null
                    val expenses = snapshot?.documents?.mapNotNull {
                        it.toObject(ExpenseEntity::class.java)
                    } ?: emptyList()
                    flow.value = expenses
                }
            expensesByMemberListeners[memberId] = listener
            flow
        }
    }

    suspend fun insertExpense(expense: ExpenseEntity): Long {
        val id = if (expense.id == 0L) System.currentTimeMillis() else expense.id
        val newExpense = expense.copy(id = id)
        db.collection("expenses").document(id.toString()).set(newExpense).await()
        return id
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        db.collection("expenses").document(expense.id.toString()).delete().await()
    }

    suspend fun updateExpense(expense: ExpenseEntity) {
        db.collection("expenses").document(expense.id.toString()).set(expense).await()
    }

    suspend fun updateExpenseDetails(expenseId: Long, description: String, amount: Double) {
        val updates = mapOf(
            "description" to description,
            "amount" to amount
        )
        db.collection("expenses").document(expenseId.toString()).update(updates).await()
    }

    // =====================================================================
    //  EXPORT HELPERS
    // =====================================================================

    suspend fun getMembersForSpaceList(spaceId: Long): List<MemberEntity> {
        // Try cache first for instant export
        val cached = membersCache[spaceId]
        if (cached != null && cached.value?.isNotEmpty() == true) {
            return cached.value!!
        }
        // Fallback to Firestore
        val snapshot = db.collection("members").whereEqualTo("spaceId", spaceId).get().await()
        return snapshot.documents.mapNotNull { it.toObject(MemberEntity::class.java) }
    }

    suspend fun getExpensesBySpace(spaceId: Long): List<ExpenseEntity> {
        // Try cache first
        val cached = expensesCache[spaceId]
        if (cached != null && cached.value?.isNotEmpty() == true) {
            return cached.value!!
        }
        // Fallback to Firestore
        val snapshot = db.collection("expenses")
            .whereEqualTo("spaceId", spaceId)
            .get().await()
        return snapshot.documents.mapNotNull { it.toObject(ExpenseEntity::class.java) }
            .sortedBy { it.createdAt }
    }
}

// ── Extension: await() for Firebase Tasks ─────────────────────────────────
// (Already available via kotlinx-coroutines-play-services, imported at top)