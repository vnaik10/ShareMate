package com.example.sharemate.data.entity

/**
 * A pending space invitation stored in Firestore:
 * `spaceInvitations/{id}`.
 *
 * When accepted, the invitee's UID is added to the space's
 * `memberUserIds` array and a corresponding [MemberEntity] is created.
 */
data class SpaceInvitationEntity(
    val id: String = "",
    val fromUserId: String = "",
    val toUserId: String = "",
    val spaceId: Long = 0,
    val spaceName: String = "",
    val fromDisplayName: String = "",
    val fromAvatarUrl: String = "",
    val status: String = "pending",   // pending | accepted | rejected
    val createdAt: Long = System.currentTimeMillis()
)
