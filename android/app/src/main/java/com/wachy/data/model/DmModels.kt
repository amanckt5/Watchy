package com.wachy.data.model

/**
 * Strictly two outgoing message statuses:
 * - SENT: single neutral grey tick
 * - READ: double blue (#2563EB) ticks
 */
enum class DmMessageStatus {
    SENT,
    READ
}

enum class DmMessageType {
    TEXT,
    IMAGE,
    VIDEO,
    ATTACHMENT,
    SCREENSHOT_EVENT,
    SCREEN_RECORDING_EVENT
}

enum class DmDeleteMode {
    CURRENT_USER_ONLY,
    BOTH_SIDES
}

data class DmDeletionRecord(
    val conversationId: String,
    val participantId: String,
    val mode: DmDeleteMode,
    val deletedAtMillis: Long
)

data class DmMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val content: String,
    val type: DmMessageType = DmMessageType.TEXT,
    val attachmentLabel: String? = null,
    val mediaUri: String? = null,
    val timestampMillis: Long,
    val timestampLabel: String,
    val isOutgoing: Boolean,
    val status: DmMessageStatus? = if (isOutgoing) DmMessageStatus.SENT else null
) {
    /**
     * Security/privacy audit events (e.g. screenshot / screen recording inside 1-to-1 DM)
     * cannot be deleted or unsent by either participant.
     */
    val isProtectedSystemEvent: Boolean
        get() = type == DmMessageType.SCREENSHOT_EVENT || type == DmMessageType.SCREEN_RECORDING_EVENT
}

data class DmConversation(
    val id: String,
    val participantId: String,
    val participantName: String,
    val participantUsername: String,
    val participantBio: String,
    val isFriend: Boolean,
    val isOnline: Boolean,
    val participantAllowsOnlineStatus: Boolean,
    val latestMessageText: String,
    val latestMessageType: DmMessageType = DmMessageType.TEXT,
    val latestAttachmentLabel: String? = null,
    val latestMessageTimeMillis: Long,
    val latestMessageTimeLabel: String,
    val isLatestOutgoing: Boolean,
    val latestMessageStatus: DmMessageStatus? = null,
    val unreadCount: Int = 0,
    val isMuted: Boolean = false
) {
    /**
     * Presence indicator is only shown when the participant is online AND has enabled
     * online status visibility.
     */
    val shouldShowOnlineRing: Boolean
        get() = isOnline && participantAllowsOnlineStatus

    val formattedPreview: String
        get() = formatDmPreview(latestMessageType, latestMessageText, latestAttachmentLabel)
}

/**
 * Unified connection request model (Friend = DM Contact).
 * Accepting establishes friendship and enables the one-to-one DM relationship.
 */
data class ConnectionRequest(
    val id: String,
    val senderId: String,
    val displayName: String,
    val username: String,
    val bio: String,
    val introMessage: String? = null,
    val requestedAtLabel: String,
    val isOnline: Boolean,
    val allowsOnlineStatus: Boolean
) {
    val shouldShowOnlineRing: Boolean
        get() = isOnline && allowsOnlineStatus
}

data class DmContactProfile(
    val userId: String,
    val displayName: String,
    val username: String,
    val bio: String,
    val isFriend: Boolean,
    val isOnline: Boolean,
    val allowsOnlineStatus: Boolean,
    val canDirectMessage: Boolean = isFriend
) {
    val shouldShowOnlineRing: Boolean
        get() = isOnline && allowsOnlineStatus
}

fun formatDmPreview(
    type: DmMessageType,
    text: String,
    attachmentLabel: String? = null
): String {
    return when (type) {
        DmMessageType.TEXT -> text
        DmMessageType.IMAGE -> "Photo"
        DmMessageType.VIDEO -> "Video"
        DmMessageType.ATTACHMENT -> attachmentLabel?.takeIf { it.isNotBlank() } ?: "Attachment"
        DmMessageType.SCREENSHOT_EVENT -> "Screenshot taken"
        DmMessageType.SCREEN_RECORDING_EVENT -> "Screen recording detected"
    }
}
