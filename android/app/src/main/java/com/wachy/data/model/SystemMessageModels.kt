package com.wachy.data.model

enum class SystemMessageCategory(val displayName: String) {
    INFO("Information"),
    IMPORTANT("Important"),
    MAINTENANCE("Maintenance"),
    EMERGENCY("Emergency"),
    UPDATE("Update Announcement"),
    MODERATION("Moderation")
}

enum class SystemMessagePriority(val level: Int) {
    LOW(1),
    NORMAL(2),
    HIGH(3),
    CRITICAL(4)
}

data class SystemMessage(
    val id: String,
    val title: String,
    val body: String,
    val sender: String = "Wachy Team",
    val timestampMs: Long,
    val category: SystemMessageCategory,
    val priority: SystemMessagePriority,
    val isRead: Boolean = false,
    val expiresAtMs: Long? = null,
    val targetGroup: String = "all",
    /**
     * Optional link to an authoritative moderation record so System Messages can render
     * ban/restriction details and open the Wachy Team appeal flow without duplicating data.
     */
    val moderationAction: ModerationActionRecord? = null
) {
    val isExpired: Boolean
        get() {
            if (expiresAtMs == null) return false
            // Important, Emergency, and Moderation messages are preserved even past expiry
            if (category == SystemMessageCategory.EMERGENCY ||
                category == SystemMessageCategory.IMPORTANT ||
                category == SystemMessageCategory.MODERATION
            ) {
                return false
            }
            return System.currentTimeMillis() > expiresAtMs
        }
}
