package com.example.sharemate.data.entity

/**
 * Represents a single notification stored in Firestore under
 * `users/{userId}/notifications/{notificationId}`.
 */
data class NotificationEntity(
    val id: String = "",
    val userId: String = "",
    val type: String = "",            // One of NotificationType values
    val title: String = "",
    val message: String = "",
    val spaceId: Long = 0,
    val spaceName: String = "",
    val relatedEntityId: Long = 0,    // expenseId, memberId, etc.
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
