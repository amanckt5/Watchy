package com.wachy.data.model

enum class NotificationCategory(val displayName: String) {
    SECURITY("Security"),
    INVITATIONS("Invitations"),
    FRIEND_REQUESTS("Friend Requests")
}

data class WachyNotification(
    val id: String,
    val category: NotificationCategory,
    val title: String,
    val description: String,
    val timestampMs: Long,
    val isRead: Boolean = false,
    /**
     * Non-null when this Security notification mirrors a moderation action
     * issued by the Wachy Team. Allows direct appeal access without duplicate rows.
     */
    val moderationActionId: String? = null,
    val isSecurityAuditProtected: Boolean = false,
    val actionLabel: String? = null
)
