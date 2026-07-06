package com.example.sharemate.data.entity

/**
 * An accepted friend stored in the subcollection
 * `users/{userId}/friends/{friendUserId}`.
 *
 * Denormalized profile data avoids extra lookups when rendering
 * the friends list. A background sync can refresh stale names/avatars.
 */
data class FriendEntity(
    val userId: String = "",
    val displayName: String = "",
    val accountName: String = "",
    val avatarUrl: String = "",
    val addedAt: Long = System.currentTimeMillis()
)
