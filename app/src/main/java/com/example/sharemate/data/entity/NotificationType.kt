package com.example.sharemate.data.entity

/**
 * All notification event types supported by the in-app notification center.
 * Stored as the string name in [NotificationEntity.type].
 */
enum class NotificationType {
    EXPENSE_ADDED,
    EXPENSE_DELETED,
    EXPENSE_EDITED,
    SETTLEMENT_PAID,
    MEMBER_ADDED,
    SPACE_CREATED,
    SPACE_DELETED,
    FRIEND_REQUEST_RECEIVED,
    FRIEND_REQUEST_ACCEPTED,
    SPACE_INVITATION_RECEIVED,
    SPACE_INVITATION_ACCEPTED,
    MEMBER_LEFT_SPACE,
    MEMBER_REMOVED_FROM_SPACE,
    ADMIN_AUTO_PROMOTED
}
