package com.example.sharemate.data.entity

/**
 * A pending, accepted, or rejected friend request stored in
 * Firestore: `friendRequests/{id}`.
 */
data class FriendRequestEntity(
    val id: String = "",
    val fromUserId: String = "",
    val toUserId: String = "",
    val fromDisplayName: String = "",
    val fromAccountName: String = "",
    val fromAvatarUrl: String = "",
    val toDisplayName: String = "",
    val toAccountName: String = "",
    val toAvatarUrl: String = "",
    val status: String = "pending",   // pending | accepted | rejected
    val createdAt: Long = System.currentTimeMillis()
)
