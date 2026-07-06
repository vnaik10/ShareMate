package com.example.sharemate.data.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sharemate.data.entity.NotificationEntity
import com.example.sharemate.data.entity.NotificationType
import com.example.sharemate.data.entity.SpaceInvitationEntity
import com.example.sharemate.data.repo.NotificationRepository
import com.example.sharemate.data.repo.SpaceInvitationRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * ViewModel for space invitations — invite friends, accept/reject.
 */
@HiltViewModel
class SpaceInvitationViewModel @Inject constructor(
    private val invitationRepo: SpaceInvitationRepository,
    private val notificationRepo: NotificationRepository
) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val uid: String get() = auth.uid ?: ""

    // ── Incoming invitations ────────────────────────────────────────────────

    val incomingInvitations: StateFlow<List<SpaceInvitationEntity>> = flow {
        if (uid.isNotEmpty()) emitAll(invitationRepo.getIncomingInvitations(uid))
        else emit(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val invitationCount: StateFlow<Int> = incomingInvitations
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    // ── Actions ─────────────────────────────────────────────────────────────

    suspend fun hasPendingInvitation(userId: String, spaceId: Long): Boolean {
        return invitationRepo.hasPendingInvitation(userId, spaceId)
    }

    /**
     * Invite a friend to join a space.
     */
    fun inviteFriendToSpace(
        friendUserId: String,
        spaceId: Long,
        spaceName: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                // Check if already a member
                if (invitationRepo.isUserInSpace(friendUserId, spaceId)) {
                    onError("User is already in this space")
                    return@launch
                }

                // Check for existing pending invitation
                if (invitationRepo.hasPendingInvitation(friendUserId, spaceId)) {
                    onError("Invitation already sent")
                    return@launch
                }

                // Get current user profile
                val userDoc = db.collection("users").document(uid).get().await()
                val myName = userDoc.getString("displayName") ?: ""
                val myAvatar = userDoc.getString("avatarUrl") ?: ""

                invitationRepo.sendInvitation(
                    fromUserId = uid,
                    fromDisplayName = myName,
                    fromAvatarUrl = myAvatar,
                    toUserId = friendUserId,
                    spaceId = spaceId,
                    spaceName = spaceName
                )

                // Notify the friend
                notificationRepo.createNotification(
                    NotificationEntity(
                        userId = friendUserId,
                        type = NotificationType.SPACE_INVITATION_RECEIVED.name,
                        title = "Space Invitation",
                        message = "$myName invited you to join \"$spaceName\"",
                        spaceId = spaceId,
                        spaceName = spaceName
                    )
                )

                onSuccess()
            } catch (e: Exception) {
                Log.e("SpaceInviteVM", "Invite failed", e)
                onError(e.message ?: "Failed to send invitation")
            }
        }
    }

    /**
     * Accept a space invitation — adds user to the space.
     * The repository returns the invitation data, so we use it
     * directly instead of a redundant second Firestore read.
     */
    fun acceptInvitation(
        invitationId: String,
        onSuccess: (spaceName: String) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val userDoc = db.collection("users").document(uid).get().await()
                val myName = userDoc.getString("displayName") ?: "User"
                val myAvatar = userDoc.getString("avatarUrl") ?: ""

                // acceptInvitation now returns the invitation data
                val invitation = invitationRepo.acceptInvitation(
                    invitationId = invitationId,
                    inviteeUserId = uid,
                    inviteeDisplayName = myName,
                    inviteeAvatarUrl = myAvatar
                )

                // Notify the sender using returned invitation data
                if (invitation.fromUserId.isNotEmpty()) {
                    notificationRepo.createNotification(
                        NotificationEntity(
                            userId = invitation.fromUserId,
                            type = NotificationType.SPACE_INVITATION_ACCEPTED.name,
                            title = "Invitation Accepted",
                            message = "$myName joined \"${invitation.spaceName}\"",
                            spaceId = invitation.spaceId,
                            spaceName = invitation.spaceName
                        )
                    )
                }

                onSuccess(invitation.spaceName)
            } catch (e: Exception) {
                Log.e("SpaceInviteVM", "Accept failed", e)
                onError(e.message ?: "Failed to accept invitation")
            }
        }
    }

    /**
     * Reject a space invitation.
     */
    fun rejectInvitation(invitationId: String) {
        viewModelScope.launch {
            try {
                invitationRepo.rejectInvitation(invitationId)
            } catch (e: Exception) {
                Log.e("SpaceInviteVM", "Reject failed", e)
            }
        }
    }
}
