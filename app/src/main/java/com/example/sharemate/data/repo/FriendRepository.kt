package com.example.sharemate.data.repo

import android.util.Log
import com.example.sharemate.data.entity.FriendEntity
import com.example.sharemate.data.entity.FriendRequestEntity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles friend requests (send / accept / reject / cancel) and the friends list.
 *
 * Firestore layout:
 *   friendRequests/{pairId}             → single doc per user-pair (deterministic ID)
 *   users/{userId}/friends/{friendUid}  → accepted friends (denormalized)
 *
 * ## Cache-First Architecture
 *
 * Real-time streams (friends list, incoming/outgoing requests) use shared
 * [StateFlow] caches per userId. The first call starts a single Firestore
 * snapshot listener; subsequent calls return the same flow instantly —
 * no new listener, no re-fetch, instant tab switch.
 *
 * Design decisions:
 *   • Deterministic doc ID = min(uid1,uid2)_max(uid1,uid2)
 *     → guarantees exactly ONE request document per pair, zero duplicates.
 *   • Listeners use single-field queries + in-memory filtering
 *     → works with Firestore's automatic single-field indexes, no composite index needed.
 *   • Full state machine: none → pending → accepted / rejected / cancelled → pending (re-send)
 */
@Singleton
class FriendRepository @Inject constructor() {

    private val db = FirebaseFirestore.getInstance()
    private val requestsCol = db.collection("friendRequests")

    companion object {
        private const val TAG = "FriendRepo"

        /**
         * Deterministic document ID for a friend request between two users.
         * Always produces the same ID regardless of who is sender / receiver.
         */
        fun requestPairId(uid1: String, uid2: String): String {
            val sorted = listOf(uid1, uid2).sorted()
            return "${sorted[0]}_${sorted[1]}"
        }
    }

    // ── Cache infrastructure ────────────────────────────────────────────────
    private val friendsCache = ConcurrentHashMap<String, MutableStateFlow<List<FriendEntity>>>()
    private val friendsListeners = ConcurrentHashMap<String, ListenerRegistration>()

    private val incomingRequestsCache = ConcurrentHashMap<String, MutableStateFlow<List<FriendRequestEntity>>>()
    private val incomingRequestsListeners = ConcurrentHashMap<String, ListenerRegistration>()

    private val outgoingRequestsCache = ConcurrentHashMap<String, MutableStateFlow<List<FriendRequestEntity>>>()
    private val outgoingRequestsListeners = ConcurrentHashMap<String, ListenerRegistration>()

    // ─── Search ─────────────────────────────────────────────────────────────

    /** Search users by @accountName (case-insensitive prefix match). */
    suspend fun searchByAccountName(query: String): List<Map<String, Any>> {
        if (query.isBlank()) return emptyList()
        val lower = query.lowercase().trim()
        return try {
            val snapshot = db.collection("users")
                .whereGreaterThanOrEqualTo("accountName", lower)
                .whereLessThanOrEqualTo("accountName", lower + "\uf8ff")
                .limit(15)
                .get().await()
            snapshot.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                data + ("uid" to doc.id)
            }
        } catch (e: Exception) {
            Log.e(TAG, "searchByAccountName failed", e)
            emptyList()
        }
    }

    /** Look up a single user by their UID. */
    suspend fun searchByUid(uid: String): Map<String, Any>? {
        if (uid.isBlank()) return null
        return try {
            val doc = db.collection("users").document(uid.trim()).get().await()
            if (doc.exists()) (doc.data ?: emptyMap()) + ("uid" to doc.id) else null
        } catch (e: Exception) {
            Log.e(TAG, "searchByUid failed", e)
            null
        }
    }

    // ─── Friend Requests ────────────────────────────────────────────────────

    /**
     * Send a friend request.
     *
     * Uses a deterministic doc ID so only ONE request ever exists per user pair.
     * Handles all prior states:
     *   • pending   → no-op (already sent)
     *   • accepted  → no-op (already friends)
     *   • rejected / cancelled → re-activates to "pending"
     *   • not found → creates new doc
     *
     * Also cleans up any legacy random-ID docs from before the migration.
     */
    suspend fun sendFriendRequest(
        fromUserId: String,
        fromDisplayName: String,
        fromAccountName: String,
        fromAvatarUrl: String,
        toUserId: String,
        toDisplayName: String,
        toAccountName: String,
        toAvatarUrl: String
    ): String {
        val pairId = requestPairId(fromUserId, toUserId)
        val docRef = requestsCol.document(pairId)

        // ── 1. Direct lookup by deterministic ID (no compound query) ────
        try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val status = existing.getString("status") ?: ""
                when (status) {
                    "pending" -> {
                        Log.d(TAG, "Request already pending: $pairId")
                        return pairId
                    }
                    "accepted" -> {
                        Log.d(TAG, "Already friends: $pairId")
                        return pairId
                    }
                    "rejected", "cancelled" -> {
                        // Re-send: overwrite with fresh pending request
                        Log.d(TAG, "Re-activating $status request to pending: $pairId")
                        docRef.set(
                            FriendRequestEntity(
                                id = pairId,
                                fromUserId = fromUserId,
                                toUserId = toUserId,
                                fromDisplayName = fromDisplayName,
                                fromAccountName = fromAccountName,
                                fromAvatarUrl = fromAvatarUrl,
                                toDisplayName = toDisplayName,
                                toAccountName = toAccountName,
                                toAvatarUrl = toAvatarUrl,
                                status = "pending",
                                createdAt = System.currentTimeMillis()
                            )
                        ).await()
                        return pairId
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Deterministic doc lookup failed, continuing", e)
        }

        // ── 2. Clean up any legacy random-ID docs between these users ───
        try {
            cleanupLegacyRequests(fromUserId, toUserId)
        } catch (e: Exception) {
            Log.w(TAG, "Legacy cleanup failed (non-fatal)", e)
        }

        // ── 3. Create new request with deterministic ID ─────────────────
        val request = FriendRequestEntity(
            id = pairId,
            fromUserId = fromUserId,
            toUserId = toUserId,
            fromDisplayName = fromDisplayName,
            fromAccountName = fromAccountName,
            fromAvatarUrl = fromAvatarUrl,
            toDisplayName = toDisplayName,
            toAccountName = toAccountName,
            toAvatarUrl = toAvatarUrl,
            status = "pending",
            createdAt = System.currentTimeMillis()
        )
        docRef.set(request).await()
        Log.d(TAG, "Created new friend request: $pairId")
        return pairId
    }

    /**
     * Delete any old random-ID request docs between two users.
     * Uses single-field queries (no composite index needed).
     */
    private suspend fun cleanupLegacyRequests(uid1: String, uid2: String) {
        val pairId = requestPairId(uid1, uid2)

        // Find docs where uid1 sent to uid2 (query by fromUserId only, filter in memory)
        val fromUid1 = requestsCol.whereEqualTo("fromUserId", uid1).get().await()
        val legacyDocs1 = fromUid1.documents.filter {
            it.getString("toUserId") == uid2 && it.id != pairId
        }

        // Find docs where uid2 sent to uid1
        val fromUid2 = requestsCol.whereEqualTo("fromUserId", uid2).get().await()
        val legacyDocs2 = fromUid2.documents.filter {
            it.getString("toUserId") == uid1 && it.id != pairId
        }

        val allLegacy = legacyDocs1 + legacyDocs2
        if (allLegacy.isNotEmpty()) {
            Log.d(TAG, "Cleaning up ${allLegacy.size} legacy request doc(s)")
            val batch = db.batch()
            allLegacy.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    /**
     * Accept a friend request — atomically updates the request status
     * and writes to both users' friends subcollections.
     */
    suspend fun acceptFriendRequest(requestId: String) {
        if (requestId.isBlank()) {
            Log.e(TAG, "acceptFriendRequest called with empty requestId!")
            return
        }
        Log.d(TAG, "acceptFriendRequest: fetching doc '$requestId'")
        val doc = requestsCol.document(requestId).get().await()
        if (!doc.exists()) {
            Log.e(TAG, "acceptFriendRequest: doc '$requestId' does not exist!")
            return
        }
        val request = doc.toObject(FriendRequestEntity::class.java)
        if (request == null) {
            Log.e(TAG, "acceptFriendRequest: failed to deserialize doc '$requestId'")
            return
        }

        Log.d(TAG, "acceptFriendRequest: status='${request.status}', from='${request.fromUserId}', to='${request.toUserId}'")
        if (request.status != "pending") {
            Log.w(TAG, "Cannot accept request with status '${request.status}'")
            return
        }

        val now = System.currentTimeMillis()
        val batch = db.batch()

        // Update request status
        batch.update(requestsCol.document(requestId), "status", "accepted")

        // Add to sender's friends list
        batch.set(
            db.collection("users").document(request.fromUserId)
                .collection("friends").document(request.toUserId),
            FriendEntity(
                userId = request.toUserId,
                displayName = request.toDisplayName,
                accountName = request.toAccountName,
                avatarUrl = request.toAvatarUrl,
                addedAt = now
            )
        )

        // Add to receiver's friends list
        batch.set(
            db.collection("users").document(request.toUserId)
                .collection("friends").document(request.fromUserId),
            FriendEntity(
                userId = request.fromUserId,
                displayName = request.fromDisplayName,
                accountName = request.fromAccountName,
                avatarUrl = request.fromAvatarUrl,
                addedAt = now
            )
        )

        batch.commit().await()
        Log.d(TAG, "Accepted friend request: $requestId")
    }

    /** Reject a friend request. */
    suspend fun rejectFriendRequest(requestId: String) {
        if (requestId.isBlank()) {
            Log.e(TAG, "rejectFriendRequest called with empty requestId!")
            return
        }
        val doc = requestsCol.document(requestId).get().await()
        if (!doc.exists()) {
            Log.e(TAG, "rejectFriendRequest: doc '$requestId' does not exist!")
            return
        }
        val status = doc.getString("status") ?: ""
        if (status != "pending") {
            Log.w(TAG, "Cannot reject request with status '$status'")
            return
        }
        requestsCol.document(requestId).update("status", "rejected").await()
        Log.d(TAG, "Rejected friend request: $requestId")
    }

    /** Cancel an outgoing friend request. */
    suspend fun cancelFriendRequest(requestId: String) {
        if (requestId.isBlank()) {
            Log.e(TAG, "cancelFriendRequest called with empty requestId!")
            return
        }
        val doc = requestsCol.document(requestId).get().await()
        if (!doc.exists()) return
        val status = doc.getString("status") ?: ""
        if (status != "pending") {
            Log.w(TAG, "Cannot cancel request with status '$status'")
            return
        }
        requestsCol.document(requestId).update("status", "cancelled").await()
        Log.d(TAG, "Cancelled friend request: $requestId")
    }

    /**
     * Remove an accepted friend from both users' lists,
     * and clean up the request document so they can re-request later.
     */
    suspend fun removeFriend(currentUserId: String, friendUserId: String) {
        val batch = db.batch()

        // Remove from both friends subcollections
        batch.delete(
            db.collection("users").document(currentUserId)
                .collection("friends").document(friendUserId)
        )
        batch.delete(
            db.collection("users").document(friendUserId)
                .collection("friends").document(currentUserId)
        )

        // Delete the request doc so users can re-request
        val pairId = requestPairId(currentUserId, friendUserId)
        batch.delete(requestsCol.document(pairId))

        batch.commit().await()
        Log.d(TAG, "Removed friend + cleaned up request: $pairId")

        // Also clean up any legacy random-ID docs
        try { cleanupLegacyRequests(currentUserId, friendUserId) }
        catch (e: Exception) { Log.w(TAG, "Legacy cleanup on unfriend failed (non-fatal)", e) }
    }

    // ─── Real-time Streams (Cached) ─────────────────────────────────────────

    /**
     * Stream of accepted friends for a user.
     *
     * **Cached:** First call starts one Firestore listener. All subsequent
     * calls return the same StateFlow with cached data + live updates.
     */
    fun getFriends(userId: String): StateFlow<List<FriendEntity>> {
        return friendsCache.getOrPut(userId) {
            Log.d(TAG, "Cache MISS — starting friends listener for user=$userId")
            val flow = MutableStateFlow<List<FriendEntity>>(emptyList())
            val listener = db.collection("users").document(userId)
                .collection("friends")
                .orderBy("addedAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        Log.w(TAG, "getFriends listener error for user=$userId", e)
                        return@addSnapshotListener
                    }
                    val friends = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(FriendEntity::class.java)?.copy(userId = doc.id)
                    } ?: emptyList()
                    flow.value = friends
                    Log.d(TAG, "Cache HIT — friends updated for user=$userId, count=${friends.size}")
                }
            friendsListeners[userId] = listener
            flow
        }
    }

    /**
     * Stream of incoming pending friend requests.
     *
     * **Cached:** Shared listener per userId, status filtered in-memory.
     *
     * Uses a SINGLE-field query (toUserId only) so no composite index is needed.
     */
    fun getIncomingRequests(userId: String): StateFlow<List<FriendRequestEntity>> {
        return incomingRequestsCache.getOrPut(userId) {
            Log.d(TAG, "Cache MISS — starting incoming-requests listener for user=$userId")
            val flow = MutableStateFlow<List<FriendRequestEntity>>(emptyList())
            val listener = requestsCol
                .whereEqualTo("toUserId", userId)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        Log.w(TAG, "getIncomingRequests listener error for user=$userId", e)
                        return@addSnapshotListener
                    }
                    val requests = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(FriendRequestEntity::class.java)?.copy(id = doc.id)
                    }
                        ?.filter { it.status == "pending" }
                        ?.sortedByDescending { it.createdAt }
                        ?: emptyList()
                    Log.d(TAG, "Incoming requests for $userId: ${requests.size} (ids: ${requests.map { it.id }})")
                    flow.value = requests
                }
            incomingRequestsListeners[userId] = listener
            flow
        }
    }

    /**
     * Stream of outgoing pending friend requests.
     *
     * **Cached:** Shared listener per userId, status filtered in-memory.
     *
     * Uses a SINGLE-field query (fromUserId only) so no composite index is needed.
     */
    fun getOutgoingRequests(userId: String): StateFlow<List<FriendRequestEntity>> {
        return outgoingRequestsCache.getOrPut(userId) {
            Log.d(TAG, "Cache MISS — starting outgoing-requests listener for user=$userId")
            val flow = MutableStateFlow<List<FriendRequestEntity>>(emptyList())
            val listener = requestsCol
                .whereEqualTo("fromUserId", userId)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        Log.w(TAG, "getOutgoingRequests listener error for user=$userId", e)
                        return@addSnapshotListener
                    }
                    val requests = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(FriendRequestEntity::class.java)?.copy(id = doc.id)
                    }
                        ?.filter { it.status == "pending" }
                        ?.sortedByDescending { it.createdAt }
                        ?: emptyList()
                    Log.d(TAG, "Outgoing requests for $userId: ${requests.size} (ids: ${requests.map { it.id }})")
                    flow.value = requests
                }
            outgoingRequestsListeners[userId] = listener
            flow
        }
    }

    // ─── Lookup helpers ─────────────────────────────────────────────────────

    /** Check if two users are already friends. */
    suspend fun areFriends(userId: String, otherUserId: String): Boolean {
        // Try cache first
        val cached = friendsCache[userId]
        if (cached != null) {
            return cached.value.any { it.userId == otherUserId }
        }
        // Fallback to Firestore
        val doc = db.collection("users").document(userId)
            .collection("friends").document(otherUserId).get().await()
        return doc.exists()
    }

    /**
     * Direct-lookup the request between two users by deterministic ID.
     * Returns null if no request exists.
     */
    suspend fun getRequestBetweenUsers(uid1: String, uid2: String): FriendRequestEntity? {
        val pairId = requestPairId(uid1, uid2)
        return try {
            val doc = requestsCol.document(pairId).get().await()
            if (doc.exists()) doc.toObject(FriendRequestEntity::class.java)?.copy(id = doc.id) else null
        } catch (e: Exception) {
            Log.w(TAG, "getRequestBetweenUsers failed", e)
            null
        }
    }

    /**
     * Check if there's a pending request between two users.
     * Uses direct doc lookup — no compound query needed.
     */
    suspend fun hasPendingRequest(userId: String, otherUserId: String): Boolean {
        val request = getRequestBetweenUsers(userId, otherUserId)
        return request != null && request.status == "pending"
    }
}
