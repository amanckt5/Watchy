package com.wachy.viewmodel

import androidx.lifecycle.ViewModel
import com.wachy.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DmUiState(
    val conversations: List<DmConversation> = emptyList(),
    val messagesByConversation: Map<String, List<DmMessage>> = emptyMap(),
    /**
     * Local retention store for non-deletable 1-to-1 DM privacy events (screenshot / screen recording).
     * NOTE: True cross-device permanence requires an authoritative backend database & realtime sync.
     */
    val protectedEventsByConversation: Map<String, List<DmMessage>> = emptyMap(),
    /**
     * Simulated peer-side message store for mock representation of single-side vs both-sides deletion.
     * In production, BOTH_SIDES deletion must be executed authoritatively by the backend server.
     */
    val peerVisibleConversationIds: Set<String> = emptySet(),
    val deletionHistory: List<DmDeletionRecord> = emptyList(),
    val connectionRequests: List<ConnectionRequest> = emptyList(),
    val outgoingFriendRequestIds: Set<String> = emptySet(),
    val friendIds: Set<String> = emptySet(),
    val blockedUserIds: Set<String> = emptySet(),
    val blockedByUserIds: Set<String> = emptySet(),
    val searchQuery: String = "",
    val selectedProfile: DmContactProfile? = null,
    val toastMessage: String? = null
) {
    val pendingRequestsCount: Int
        get() = connectionRequests.size

    val visibleConversations: List<DmConversation>
        get() {
            val q = searchQuery.trim().lowercase()
            return conversations
                .asSequence()
                .filter { it.participantId !in blockedUserIds && it.participantId !in blockedByUserIds }
                .filter { it.isFriend || it.participantId in friendIds }
                .filter { conv ->
                    if (q.isEmpty()) true
                    else {
                        val cleanUser = q.removePrefix("@")
                        conv.participantName.lowercase().contains(q) ||
                            conv.participantUsername.lowercase().contains(cleanUser) ||
                            conv.formattedPreview.lowercase().contains(q)
                    }
                }
                .sortedByDescending { it.latestMessageTimeMillis }
                .toList()
        }

    fun isUserBlocked(userId: String): Boolean =
        userId in blockedUserIds || userId in blockedByUserIds

    fun canJoinOrInteractInParty(userId: String): Boolean = !isUserBlocked(userId)
}

class DmViewModel : ViewModel() {

    companion object {
        private const val MAX_MESSAGES_PER_THREAD = 200
        private const val MAX_DELETION_RECORDS = 50
        private const val CURRENT_USER_ID = "user_guest_1"
    }

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<DmUiState> = _uiState.asStateFlow()

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openConversation(conversationId: String) {
        _uiState.update { state ->
            val updatedConvs = state.conversations.map { conv ->
                if (conv.id == conversationId && conv.unreadCount > 0) {
                    conv.copy(unreadCount = 0)
                } else {
                    conv
                }
            }
            state.copy(conversations = updatedConvs)
        }
    }

    fun sendMessage(
        conversationId: String,
        text: String,
        type: DmMessageType = DmMessageType.TEXT,
        attachmentLabel: String? = null,
        mediaUri: String? = null
    ) {
        val trimmed = text.trim()
        if (type == DmMessageType.TEXT && trimmed.isEmpty()) return

        val now = System.currentTimeMillis()
        val timeLabel = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(now))
        val previewText = when (type) {
            DmMessageType.TEXT -> trimmed
            DmMessageType.IMAGE -> trimmed.ifEmpty { "Photo" }
            DmMessageType.VIDEO -> attachmentLabel?.takeIf { it.isNotBlank() } ?: trimmed.ifEmpty { "Video" }
            DmMessageType.ATTACHMENT -> attachmentLabel?.takeIf { it.isNotBlank() } ?: trimmed.ifEmpty { "Attachment" }
            DmMessageType.SCREENSHOT_EVENT -> "Screenshot taken"
            DmMessageType.SCREEN_RECORDING_EVENT -> "Screen recording detected"
        }

        val newMessage = DmMessage(
            id = "dm_msg_${UUID.randomUUID()}",
            conversationId = conversationId,
            senderId = CURRENT_USER_ID,
            content = previewText,
            type = type,
            attachmentLabel = attachmentLabel,
            mediaUri = mediaUri,
            timestampMillis = now,
            timestampLabel = timeLabel,
            isOutgoing = true,
            status = DmMessageStatus.SENT
        )

        _uiState.update { state ->
            val existingMessages = state.messagesByConversation[conversationId] ?: emptyList()
            val boundedMessages = boundThreadPreservingProtectedEvents(existingMessages + newMessage)
            val updatedMessagesMap = state.messagesByConversation + (conversationId to boundedMessages)
            val updatedConvs = state.conversations.map { conv ->
                if (conv.id == conversationId) {
                    conv.copy(
                        latestMessageText = previewText,
                        latestMessageType = type,
                        latestAttachmentLabel = attachmentLabel,
                        latestMessageTimeMillis = now,
                        latestMessageTimeLabel = "Just now",
                        isLatestOutgoing = true,
                        latestMessageStatus = DmMessageStatus.SENT,
                        unreadCount = 0
                    )
                } else {
                    conv
                }
            }
            state.copy(
                conversations = updatedConvs,
                messagesByConversation = updatedMessagesMap,
                peerVisibleConversationIds = state.peerVisibleConversationIds + conversationId
            )
        }
    }

    fun toggleMuteConversation(conversationId: String) {
        _uiState.update { state ->
            var toast = ""
            val updated = state.conversations.map { conv ->
                if (conv.id == conversationId) {
                    val nextMuted = !conv.isMuted
                    toast = if (nextMuted) "Muted ${conv.participantName}" else "Unmuted ${conv.participantName}"
                    conv.copy(isMuted = nextMuted)
                } else {
                    conv
                }
            }
            state.copy(
                conversations = updated,
                toastMessage = toast.ifEmpty { null }
            )
        }
    }

    /**
     * Executes conversation deletion in one of two modes:
     * - CURRENT_USER_ONLY: removes the conversation and history from the current user's DM list only;
     *   the peer's copy remains intact in [peerVisibleConversationIds].
     * - BOTH_SIDES: removes the conversation and history for both participants (locally represented
     *   by also removing from [peerVisibleConversationIds]; a real backend must perform this authoritatively).
     */
    fun deleteConversation(
        conversationId: String,
        mode: DmDeleteMode = DmDeleteMode.CURRENT_USER_ONLY
    ) {
        _uiState.update { state ->
            val target = state.conversations.find { it.id == conversationId } ?: return@update state
            val record = DmDeletionRecord(
                conversationId = conversationId,
                participantId = target.participantId,
                mode = mode,
                deletedAtMillis = System.currentTimeMillis()
            )
            val updatedPeerVisible = when (mode) {
                DmDeleteMode.CURRENT_USER_ONLY -> state.peerVisibleConversationIds
                DmDeleteMode.BOTH_SIDES -> state.peerVisibleConversationIds - conversationId
            }
            val toast = when (mode) {
                DmDeleteMode.CURRENT_USER_ONLY ->
                    "Deleted chat with ${target.participantName} from your side"
                DmDeleteMode.BOTH_SIDES ->
                    "Deleted chat with ${target.participantName} for both sides"
            }
            state.copy(
                conversations = state.conversations.filterNot { it.id == conversationId },
                messagesByConversation = state.messagesByConversation - conversationId,
                peerVisibleConversationIds = updatedPeerVisible,
                deletionHistory = (state.deletionHistory + record).takeLast(MAX_DELETION_RECORDS),
                toastMessage = toast
            )
        }
    }

    /**
     * Records a permanent, non-deletable system event inside a 1-to-1 DM when the OS reports
     * a screenshot (Android 14+ API 34) or screen recording (Android 15+ API 35).
     *
     * IMPORTANT: In the current mock architecture this persists only in local in-memory state.
     * Cross-device visibility and tamper-proof permanence require future backend synchronization.
     */
    fun recordScreenCaptureEvent(conversationId: String, type: DmMessageType) {
        if (type != DmMessageType.SCREENSHOT_EVENT && type != DmMessageType.SCREEN_RECORDING_EVENT) {
            return
        }
        val now = System.currentTimeMillis()
        val timeLabel = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(now))
        val label = formatDmPreview(type, "", null)

        _uiState.update { state ->
            if (state.conversations.none { it.id == conversationId }) return@update state
            val existing = state.messagesByConversation[conversationId].orEmpty()
            // Prevent duplicate burst events for the same capture within 1.5s
            val duplicate = existing.lastOrNull { it.type == type && (now - it.timestampMillis) < 1500L }
            if (duplicate != null) return@update state

            val eventMessage = DmMessage(
                id = "dm_evt_${UUID.randomUUID()}",
                conversationId = conversationId,
                senderId = "system",
                content = label,
                type = type,
                attachmentLabel = label,
                timestampMillis = now,
                timestampLabel = timeLabel,
                isOutgoing = false,
                status = null
            )

            val protectedList = state.protectedEventsByConversation[conversationId].orEmpty() + eventMessage
            val updatedThread = boundThreadPreservingProtectedEvents(existing + eventMessage)
            val updatedConvs = state.conversations.map { conv ->
                if (conv.id == conversationId) {
                    conv.copy(
                        latestMessageText = label,
                        latestMessageType = type,
                        latestAttachmentLabel = label,
                        latestMessageTimeMillis = now,
                        latestMessageTimeLabel = "Just now",
                        isLatestOutgoing = false,
                        latestMessageStatus = null
                    )
                } else {
                    conv
                }
            }
            state.copy(
                conversations = updatedConvs,
                messagesByConversation = state.messagesByConversation + (conversationId to updatedThread),
                protectedEventsByConversation = state.protectedEventsByConversation + (conversationId to protectedList)
            )
        }
    }

    /**
     * Deletes/unsends a SINGLE message inside a DM thread (works for BOTH outgoing and incoming
     * messages — "My DM, My Control").
     * - Protected system events (screenshot / screen recording) CANNOT be deleted or unsent.
     * - CURRENT_USER_ONLY: removes the message from your view only.
     * - BOTH_SIDES: removes the message from both sides (locally simulated; requires an
     *   authoritative backend delete + realtime sync event in production).
     */
    fun deleteMessage(
        conversationId: String,
        messageId: String,
        mode: DmDeleteMode = DmDeleteMode.CURRENT_USER_ONLY
    ) {
        _uiState.update { state ->
            val thread = state.messagesByConversation[conversationId] ?: return@update state
            val target = thread.firstOrNull { it.id == messageId } ?: return@update state
            if (target.isProtectedSystemEvent) {
                return@update state.copy(toastMessage = "This privacy event cannot be deleted")
            }
            val remaining = thread.filterNot { it.id == messageId }
            val newest = remaining.lastOrNull()

            val updatedConvs = state.conversations.map { conv ->
                if (conv.id != conversationId) {
                    conv
                } else if (newest != null) {
                    conv.copy(
                        latestMessageText = newest.content,
                        latestMessageType = newest.type,
                        latestAttachmentLabel = newest.attachmentLabel,
                        latestMessageTimeMillis = newest.timestampMillis,
                        latestMessageTimeLabel = newest.timestampLabel,
                        isLatestOutgoing = newest.isOutgoing,
                        latestMessageStatus = newest.status
                    )
                } else {
                    conv.copy(
                        latestMessageText = "No messages",
                        latestMessageType = DmMessageType.TEXT,
                        latestAttachmentLabel = null,
                        isLatestOutgoing = false,
                        latestMessageStatus = null
                    )
                }
            }

            val toast = when (mode) {
                DmDeleteMode.CURRENT_USER_ONLY -> "Deleted for you"
                DmDeleteMode.BOTH_SIDES -> "Unsent for both sides"
            }
            state.copy(
                conversations = updatedConvs,
                messagesByConversation = state.messagesByConversation + (conversationId to remaining),
                toastMessage = toast
            )
        }
    }

    fun sendFriendRequest(userId: String, displayName: String) {
        _uiState.update { state ->
            if (userId.isBlank() ||
                userId == CURRENT_USER_ID ||
                state.isUserBlocked(userId) ||
                userId in state.friendIds ||
                state.conversations.any { it.participantId == userId && it.isFriend } ||
                state.connectionRequests.any { it.senderId == userId } ||
                userId in state.outgoingFriendRequestIds
            ) {
                return@update state
            }
            state.copy(
                outgoingFriendRequestIds = state.outgoingFriendRequestIds + userId,
                toastMessage = "Friend request sent to $displayName"
            )
        }
    }

    /**
     * Unified Connection Request acceptance (Friend = DM Contact):
     * Establishes friendship AND ensures a DM contact/conversation entry is available.
     */
    fun acceptConnectionRequest(requestId: String) {
        _uiState.update { state ->
            val req = state.connectionRequests.find { it.id == requestId } ?: return@update state
            if (state.isUserBlocked(req.senderId)) return@update state
            val now = System.currentTimeMillis()
            val updatedFriends = state.friendIds + req.senderId
            val existingConv = state.conversations.find { it.participantId == req.senderId }
            val convId = existingConv?.id ?: "conv_${req.senderId}"

            val introText = req.introMessage?.takeIf { it.isNotBlank() }
            val initialMsg = introText?.let {
                DmMessage(
                    id = "dm_msg_${UUID.randomUUID()}",
                    conversationId = convId,
                    senderId = req.senderId,
                    content = it,
                    type = DmMessageType.TEXT,
                    timestampMillis = now,
                    timestampLabel = "Just now",
                    isOutgoing = false,
                    status = null
                )
            }

            val updatedConvs = if (existingConv != null) {
                state.conversations.map { conv ->
                    if (conv.id == existingConv.id) {
                        conv.copy(
                            isFriend = true,
                            latestMessageText = introText ?: conv.latestMessageText,
                            latestMessageType = if (introText != null) DmMessageType.TEXT else conv.latestMessageType,
                            latestMessageTimeMillis = if (introText != null) now else conv.latestMessageTimeMillis,
                            latestMessageTimeLabel = if (introText != null) "Just now" else conv.latestMessageTimeLabel,
                            isLatestOutgoing = if (introText != null) false else conv.isLatestOutgoing,
                            latestMessageStatus = if (introText != null) null else conv.latestMessageStatus,
                            unreadCount = if (introText != null) conv.unreadCount + 1 else conv.unreadCount
                        )
                    } else {
                        conv
                    }
                }
            } else {
                val newConv = DmConversation(
                    id = convId,
                    participantId = req.senderId,
                    participantName = req.displayName,
                    participantUsername = req.username,
                    participantBio = req.bio,
                    isFriend = true,
                    isOnline = req.isOnline,
                    participantAllowsOnlineStatus = req.allowsOnlineStatus,
                    latestMessageText = introText ?: "Connected — say hello!",
                    latestMessageType = DmMessageType.TEXT,
                    latestMessageTimeMillis = now,
                    latestMessageTimeLabel = "Just now",
                    isLatestOutgoing = false,
                    latestMessageStatus = null,
                    unreadCount = if (introText != null) 1 else 0
                )
                listOf(newConv) + state.conversations
            }

            val updatedMessagesMap = if (initialMsg != null) {
                val existingThread = state.messagesByConversation[convId] ?: emptyList()
                val bounded = (existingThread + initialMsg).takeLast(MAX_MESSAGES_PER_THREAD)
                state.messagesByConversation + (convId to bounded)
            } else {
                state.messagesByConversation
            }

            state.copy(
                connectionRequests = state.connectionRequests.filterNot { it.id == requestId },
                outgoingFriendRequestIds = state.outgoingFriendRequestIds - req.senderId,
                friendIds = updatedFriends,
                conversations = updatedConvs,
                messagesByConversation = updatedMessagesMap,
                peerVisibleConversationIds = state.peerVisibleConversationIds + convId,
                toastMessage = "Connected with ${req.displayName}"
            )
        }
    }

    fun declineConnectionRequest(requestId: String) {
        _uiState.update { state ->
            val req = state.connectionRequests.find { it.id == requestId } ?: return@update state
            state.copy(
                connectionRequests = state.connectionRequests.filterNot { it.id == requestId },
                toastMessage = "Declined request from ${req.displayName}"
            )
        }
    }

    fun blockConnectionRequest(requestId: String) {
        val req = _uiState.value.connectionRequests.find { it.id == requestId } ?: return
        blockUser(req.senderId, req.username)
    }

    /**
     * Blocks a user: removes friendship, removes conversations and pending requests,
     * and records them in [blockedUserIds] so they cannot interact or join parties.
     */
    fun blockUser(userId: String, username: String) {
        _uiState.update { state ->
            val removedConvIds = state.conversations
                .filter { it.participantId == userId }
                .map { it.id }
                .toSet()

            state.copy(
                blockedUserIds = state.blockedUserIds + userId,
                friendIds = state.friendIds - userId,
                outgoingFriendRequestIds = state.outgoingFriendRequestIds - userId,
                conversations = state.conversations.filterNot { it.participantId == userId },
                messagesByConversation = state.messagesByConversation - removedConvIds,
                peerVisibleConversationIds = state.peerVisibleConversationIds - removedConvIds,
                connectionRequests = state.connectionRequests.filterNot { it.senderId == userId },
                selectedProfile = null,
                toastMessage = "Blocked @$username"
            )
        }
    }

    fun openProfile(profile: DmContactProfile) {
        _uiState.update { it.copy(selectedProfile = profile) }
    }

    fun dismissProfile() {
        _uiState.update { it.copy(selectedProfile = null) }
    }

    fun startOrOpenConversationWithFriend(profile: DmContactProfile): String {
        val state = _uiState.value
        if (state.isUserBlocked(profile.userId)) return ""
        val existing = state.conversations.find { it.participantId == profile.userId }
        if (existing != null) {
            return existing.id
        }

        val convId = "conv_${profile.userId}"
        val now = System.currentTimeMillis()
        val newConv = DmConversation(
            id = convId,
            participantId = profile.userId,
            participantName = profile.displayName,
            participantUsername = profile.username,
            participantBio = profile.bio,
            isFriend = true,
            isOnline = profile.isOnline,
            participantAllowsOnlineStatus = profile.allowsOnlineStatus,
            latestMessageText = "Say hi to ${profile.displayName}",
            latestMessageType = DmMessageType.TEXT,
            latestMessageTimeMillis = now,
            latestMessageTimeLabel = "Now",
            isLatestOutgoing = false,
            latestMessageStatus = null,
            unreadCount = 0
        )
        _uiState.update { current ->
            val preservedEvents = current.protectedEventsByConversation[convId].orEmpty()
            val updatedMessagesMap = if (preservedEvents.isNotEmpty() && current.messagesByConversation[convId].isNullOrEmpty()) {
                current.messagesByConversation + (convId to preservedEvents)
            } else {
                current.messagesByConversation
            }
            current.copy(
                conversations = listOf(newConv) + current.conversations,
                messagesByConversation = updatedMessagesMap,
                friendIds = current.friendIds + profile.userId,
                peerVisibleConversationIds = current.peerVisibleConversationIds + convId,
                selectedProfile = null
            )
        }
        return convId
    }

    private fun boundThreadPreservingProtectedEvents(messages: List<DmMessage>): List<DmMessage> {
        if (messages.size <= MAX_MESSAGES_PER_THREAD) return messages
        val recentSlice = messages.takeLast(MAX_MESSAGES_PER_THREAD)
        val recentIds = recentSlice.mapTo(HashSet()) { it.id }
        val olderProtected = messages.filter { it.isProtectedSystemEvent && it.id !in recentIds }
        return (olderProtected + recentSlice).sortedBy { it.timestampMillis }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun createInitialState(): DmUiState {
        val now = System.currentTimeMillis()
        val conversations = listOf(
            DmConversation(
                id = "conv_elena",
                participantId = "u_elena",
                participantName = "Elena Rostova",
                participantUsername = "elena_films",
                participantBio = "Sci-fi enthusiast & weekend cinema host.",
                isFriend = true,
                isOnline = true,
                participantAllowsOnlineStatus = true,
                latestMessageText = "Photo",
                latestMessageType = DmMessageType.IMAGE,
                latestMessageTimeMillis = now - 2 * 60_000L,
                latestMessageTimeLabel = "2m",
                isLatestOutgoing = false,
                latestMessageStatus = null,
                unreadCount = 2
            ),
            DmConversation(
                id = "conv_aryan",
                participantId = "u_aryan",
                participantName = "Aryan Sharma",
                participantUsername = "aryan_cine",
                participantBio = "IMAX collector & late-night soundtracks.",
                isFriend = true,
                isOnline = true,
                participantAllowsOnlineStatus = true,
                latestMessageText = "Sounds great, let's queue the director's cut tonight!",
                latestMessageType = DmMessageType.TEXT,
                latestMessageTimeMillis = now - 14 * 60_000L,
                latestMessageTimeLabel = "14m",
                isLatestOutgoing = true,
                latestMessageStatus = DmMessageStatus.READ,
                unreadCount = 0
            ),
            DmConversation(
                id = "conv_kenji",
                participantId = "u_kenji",
                participantName = "Kenji Sato",
                participantUsername = "kenji_s",
                participantBio = "Animation frames, jazz & indie films.",
                isFriend = true,
                isOnline = true,
                participantAllowsOnlineStatus = false, // Privacy setting disabled: never show green ring
                latestMessageText = "Sent you the timestamp for that scene",
                latestMessageType = DmMessageType.TEXT,
                latestMessageTimeMillis = now - 60 * 60_000L,
                latestMessageTimeLabel = "1h",
                isLatestOutgoing = true,
                latestMessageStatus = DmMessageStatus.SENT,
                unreadCount = 0
            ),
            DmConversation(
                id = "conv_maya",
                participantId = "u_maya",
                participantName = "Maya Chen",
                participantUsername = "maya_chen",
                participantBio = "Film student & documentary fan.",
                isFriend = true,
                isOnline = false,
                participantAllowsOnlineStatus = true,
                latestMessageText = "Video",
                latestMessageType = DmMessageType.VIDEO,
                latestMessageTimeMillis = now - 3 * 3600_000L,
                latestMessageTimeLabel = "3h",
                isLatestOutgoing = false,
                latestMessageStatus = null,
                unreadCount = 1
            ),
            DmConversation(
                id = "conv_sneha",
                participantId = "u_sneha",
                participantName = "Sneha Kapoor",
                participantUsername = "sneha_r",
                participantBio = "Thriller & mystery binge watcher.",
                isFriend = true,
                isOnline = true,
                participantAllowsOnlineStatus = true,
                latestMessageText = "Voice note",
                latestMessageType = DmMessageType.ATTACHMENT,
                latestAttachmentLabel = "Voice note",
                latestMessageTimeMillis = now - 24 * 3600_000L,
                latestMessageTimeLabel = "Yesterday",
                isLatestOutgoing = true,
                latestMessageStatus = DmMessageStatus.READ,
                unreadCount = 0
            ),
            DmConversation(
                id = "conv_david",
                participantId = "u_david",
                participantName = "David Kim",
                participantUsername = "david_k",
                participantBio = "Anime & OST curator.",
                isFriend = true,
                isOnline = false,
                participantAllowsOnlineStatus = true,
                latestMessageText = "Let me know once you finish episode 6 so we can discuss the ending.",
                latestMessageType = DmMessageType.TEXT,
                latestMessageTimeMillis = now - 48 * 3600_000L,
                latestMessageTimeLabel = "Tue",
                isLatestOutgoing = true,
                latestMessageStatus = DmMessageStatus.SENT,
                unreadCount = 0,
                isMuted = true
            )
        )

        val messages = mapOf(
            "conv_elena" to listOf(
                DmMessage(
                    id = "m_e_1",
                    conversationId = "conv_elena",
                    senderId = CURRENT_USER_ID,
                    content = "Did you end up grabbing the 4K remaster?",
                    type = DmMessageType.TEXT,
                    timestampMillis = now - 15 * 60_000L,
                    timestampLabel = "1:45 PM",
                    isOutgoing = true,
                    status = DmMessageStatus.READ
                ),
                DmMessage(
                    id = "m_e_2",
                    conversationId = "conv_elena",
                    senderId = "u_elena",
                    content = "Yes! The color grading looks unreal on OLED.",
                    type = DmMessageType.TEXT,
                    timestampMillis = now - 5 * 60_000L,
                    timestampLabel = "1:55 PM",
                    isOutgoing = false
                ),
                DmMessage(
                    id = "m_e_3",
                    conversationId = "conv_elena",
                    senderId = "u_elena",
                    content = "Still frame from the opening sequence",
                    type = DmMessageType.IMAGE,
                    attachmentLabel = "Photo",
                    timestampMillis = now - 2 * 60_000L,
                    timestampLabel = "1:58 PM",
                    isOutgoing = false
                )
            ),
            "conv_aryan" to listOf(
                DmMessage(
                    id = "m_a_1",
                    conversationId = "conv_aryan",
                    senderId = "u_aryan",
                    content = "Are we doing the extended cut or theatrical tonight?",
                    type = DmMessageType.TEXT,
                    timestampMillis = now - 22 * 60_000L,
                    timestampLabel = "1:38 PM",
                    isOutgoing = false
                ),
                DmMessage(
                    id = "m_a_2",
                    conversationId = "conv_aryan",
                    senderId = CURRENT_USER_ID,
                    content = "Sounds great, let's queue the director's cut tonight!",
                    type = DmMessageType.TEXT,
                    timestampMillis = now - 14 * 60_000L,
                    timestampLabel = "1:46 PM",
                    isOutgoing = true,
                    status = DmMessageStatus.READ
                )
            ),
            "conv_kenji" to listOf(
                DmMessage(
                    id = "m_k_1",
                    conversationId = "conv_kenji",
                    senderId = "u_kenji",
                    content = "Which scene had that hand-drawn background?",
                    type = DmMessageType.TEXT,
                    timestampMillis = now - 70 * 60_000L,
                    timestampLabel = "12:50 PM",
                    isOutgoing = false
                ),
                DmMessage(
                    id = "m_k_2",
                    conversationId = "conv_kenji",
                    senderId = CURRENT_USER_ID,
                    content = "Sent you the timestamp for that scene",
                    type = DmMessageType.TEXT,
                    timestampMillis = now - 60 * 60_000L,
                    timestampLabel = "1:00 PM",
                    isOutgoing = true,
                    status = DmMessageStatus.SENT
                )
            ),
            "conv_maya" to listOf(
                DmMessage(
                    id = "m_m_1",
                    conversationId = "conv_maya",
                    senderId = "u_maya",
                    content = "Trailer clip from the festival",
                    type = DmMessageType.VIDEO,
                    attachmentLabel = "Video",
                    timestampMillis = now - 3 * 3600_000L,
                    timestampLabel = "11:02 AM",
                    isOutgoing = false
                )
            ),
            "conv_sneha" to listOf(
                DmMessage(
                    id = "m_s_1",
                    conversationId = "conv_sneha",
                    senderId = CURRENT_USER_ID,
                    content = "Voice note",
                    type = DmMessageType.ATTACHMENT,
                    attachmentLabel = "Voice note",
                    timestampMillis = now - 24 * 3600_000L,
                    timestampLabel = "Yesterday",
                    isOutgoing = true,
                    status = DmMessageStatus.READ
                )
            ),
            "conv_david" to listOf(
                DmMessage(
                    id = "m_d_1",
                    conversationId = "conv_david",
                    senderId = CURRENT_USER_ID,
                    content = "Let me know once you finish episode 6 so we can discuss the ending.",
                    type = DmMessageType.TEXT,
                    timestampMillis = now - 48 * 3600_000L,
                    timestampLabel = "Tue",
                    isOutgoing = true,
                    status = DmMessageStatus.SENT
                )
            )
        )

        val connectionRequests = listOf(
            ConnectionRequest(
                id = "conn_req_1",
                senderId = "u_kai",
                displayName = "Kai Tanaka",
                username = "kai_cinema",
                bio = "Sci-fi and IMAX enthusiast.",
                introMessage = "Hey Alex! Loved your recs in Global Chat—mind if we connect?",
                requestedAtLabel = "12m ago",
                isOnline = true,
                allowsOnlineStatus = true
            ),
            ConnectionRequest(
                id = "conn_req_2",
                senderId = "u_lucas",
                displayName = "Lucas Meyer",
                username = "lucas_m",
                bio = "Composer & soundtrack nerd.",
                introMessage = null,
                requestedAtLabel = "35m ago",
                isOnline = true,
                allowsOnlineStatus = true
            ),
            ConnectionRequest(
                id = "conn_req_3",
                senderId = "u_nadia",
                displayName = "Nadia Volkov",
                username = "nadia_v",
                bio = "Classic noir & European cinema.",
                introMessage = "Hi! Would love to coordinate this weekend's film marathon.",
                requestedAtLabel = "2h ago",
                isOnline = true,
                allowsOnlineStatus = false
            )
        )

        return DmUiState(
            conversations = conversations,
            messagesByConversation = messages,
            peerVisibleConversationIds = conversations.map { it.id }.toSet(),
            connectionRequests = connectionRequests,
            friendIds = setOf("u_elena", "u_aryan", "u_kenji", "u_maya", "u_sneha", "u_david")
        )
    }
}
