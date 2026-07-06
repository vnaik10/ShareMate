package com.example.sharemate.data.repo

import android.util.Log
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceInvitationEntity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles space invitations — sending, accepting, and rejecting.
 *
 * ## Cache-First Architecture
 *
 * [getIncomingInvitations] uses a shared [StateFlow] cache per userId.
 * First call starts one Firestore listener; subsequent calls return
 * the same flow instantly — no re-fetch, instant tab switch.
 *
 * Accepting an invitation:
 *   1. Marks the invitation as "accepted"
 *   2. Adds the invitee's UID to `space.memberUserIds[]`
 *   3. Creates a [MemberEntity] linked to the invitee
 */
@Singleton
class SpaceInvitationRepository @Inject constructor() {

    private val db = FirebaseFirestore.getInstance()
    private val invitationsCol = db.collection("spaceInvitations")

    companion object {
        private const val TAG = "SpaceInviteRepo"
    }

    // ── Cache infrastructure ────────────────────────────────────────────────
    private val invitationsCache = ConcurrentHashMap<String, MutableStateFlow<List<SpaceInvitationEntity>>>()
    private val invitationsListeners = ConcurrentHashMap<String, ListenerRegistration>()

    /** Send a space invitation. Returns the invitation doc ID. */
    suspend fun sendInvitation(
        fromUserId: String,
        fromDisplayName: String,
        fromAvatarUrl: String,
        toUserId: String,
        spaceId: Long,
        spaceName: String
    ): String {
        // Prevent duplicate pending invitations
        val existing = invitationsCol
            .whereEqualTo("toUserId", toUserId)
            .whereEqualTo("spaceId", spaceId)
            .whereEqualTo("status", "pending")
            .get().await()
        if (!existing.isEmpty) return existing.documents.first().id

        val invitation = SpaceInvitationEntity(
            fromUserId = fromUserId,
            toUserId = toUserId,
            spaceId = spaceId,
            spaceName = spaceName,
            fromDisplayName = fromDisplayName,
            fromAvatarUrl = fromAvatarUrl
        )
        val docRef = invitationsCol.document()
        val withId = invitation.copy(id = docRef.id)
        docRef.set(withId).await()
        return docRef.id
    }

    /**
     * Accept a space invitation:
     * 1. Read and validate the invitation document
     * 2. Update invitation status → "accepted"
     * 3. Add invitee UID to `space.memberUserIds`
     * 4. Create a MemberEntity for the invitee in the space
     * 5. Increment numberOfPeople
     *
     * @return The accepted [SpaceInvitationEntity] so the caller can
     *         access fromUserId / spaceName without a second read.
     */
    suspend fun acceptInvitation(
        invitationId: String,
        inviteeUserId: String,
        inviteeDisplayName: String,
        inviteeAvatarUrl: String = ""
    ): SpaceInvitationEntity {
        // 1. Read and validate
        val doc = invitationsCol.document(invitationId).get().await()
        val invitation = doc.toObject(SpaceInvitationEntity::class.java)
            ?: throw IllegalStateException("Invitation $invitationId not found")

        // 2. Mark accepted
        invitationsCol.document(invitationId).update("status", "accepted").await()

        // 3. Add user to space's memberUserIds array
        db.collection("spaces").document(invitation.spaceId.toString())
            .update("memberUserIds", FieldValue.arrayUnion(inviteeUserId)).await()

        // 4. Create a MemberEntity for this user in the space
        val memberId = System.currentTimeMillis()
        val member = MemberEntity(
            id = memberId,
            name = inviteeDisplayName,
            spaceId = invitation.spaceId,
            userId = inviteeUserId,
            avatarUrl = inviteeAvatarUrl
        )
        db.collection("members").document(memberId.toString()).set(member).await()

        // 5. Increment numberOfPeople
        db.collection("spaces").document(invitation.spaceId.toString())
            .update("numberOfPeople", FieldValue.increment(1)).await()

        Log.d(TAG, "Invitation $invitationId accepted — $inviteeUserId joined space ${invitation.spaceId}")

        return invitation
    }

    /** Reject a space invitation. */
    suspend fun rejectInvitation(invitationId: String) {
        invitationsCol.document(invitationId).update("status", "rejected").await()
    }

    /**
     * Stream of incoming pending space invitations for a user.
     *
     * **Cached:** First call starts one Firestore listener. All subsequent
     * calls return the same StateFlow with cached data + live updates.
     */
    fun getIncomingInvitations(userId: String): StateFlow<List<SpaceInvitationEntity>> {
        return invitationsCache.getOrPut(userId) {
            Log.d(TAG, "Cache MISS — starting invitations listener for user=$userId")
            val flow = MutableStateFlow<List<SpaceInvitationEntity>>(emptyList())
            val listener = invitationsCol
                .whereEqualTo("toUserId", userId)
                .whereEqualTo("status", "pending")
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        Log.e(TAG, "getIncomingInvitations listener error for user=$userId", e)
                        return@addSnapshotListener
                    }
                    val invitations = snapshot?.documents?.mapNotNull {
                        it.toObject(SpaceInvitationEntity::class.java)
                    }?.sortedByDescending { it.createdAt } ?: emptyList()
                    Log.d(TAG, "Incoming invitations for $userId: ${invitations.size} pending")
                    flow.value = invitations
                }
            invitationsListeners[userId] = listener
            flow
        }
    }

    /** Check if a user already has a pending invitation for a specific space. */
    suspend fun hasPendingInvitation(userId: String, spaceId: Long): Boolean {
        val result = invitationsCol
            .whereEqualTo("toUserId", userId)
            .whereEqualTo("spaceId", spaceId)
            .whereEqualTo("status", "pending")
            .get().await()
        return !result.isEmpty
    }

    /** Check if a user is already a member of a space. */
    suspend fun isUserInSpace(userId: String, spaceId: Long): Boolean {
        val spaceDoc = db.collection("spaces").document(spaceId.toString()).get().await()
        val memberUserIds = spaceDoc.get("memberUserIds") as? List<*> ?: emptyList<String>()
        return userId in memberUserIds
    }
}
