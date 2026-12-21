package com.wachy.data.model

enum class SystemMessageCategory(val displayName: String) {
    INFO("Information"),
    IMPORTANT("Important"),
    MAINTENANCE("Maintenance"),
    EMERGENCY("Emergency"),
    UPDATE("Update Announcement")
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
    val targetGroup: String = "all"
) {
    val isExpired: Boolean
        get() {
            if (expiresAtMs == null) return false
            // Important and Emergency messages are preserved even past expiry according to policy
            if (category == SystemMessageCategory.EMERGENCY || category == SystemMessageCategory.IMPORTANT) {
                return false
            }
            return System.currentTimeMillis() > expiresAtMs
        }
}
