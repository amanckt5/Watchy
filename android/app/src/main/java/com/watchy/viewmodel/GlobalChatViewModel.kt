package com.watchy.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

val ALLOWED_GLOBAL_CHAT_EMOJIS = listOf(
    "❤️", "👍", "👎", "😆", "😭", "🤡", "💀", "💋", "🐧"
)

data class GlobalChatComment(
    val id: String,
    val messageId: String,
    val senderId: String,
    val senderName: String,
    val senderUsername: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSelf: Boolean = false,
    val isOnline: Boolean = true,
    val reactions: Map<String, Int> = emptyMap(),
    val userReaction: String? = null
)

data class GlobalChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val senderUsername: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSelf: Boolean = false,
    val isOnline: Boolean = true,
    val reactions: Map<String, Int> = emptyMap(),
    val userReaction: String? = null,
    val commentCount: Int = 0
)

data class MutedUser(
    val userId: String,
    val displayName: String,
    val username: String,
    val mutedAt: Long = System.currentTimeMillis()
)

data class GlobalChatUiState(
    val allMessages: List<GlobalChatMessage> = emptyList(),
    val commentsByMessageId: Map<String, List<GlobalChatComment>> = emptyMap(),
    val mutedUsers: List<MutedUser> = emptyList(),
    val inputText: String = "",
    val commentInputText: String = "",
    val activeCommentMessageId: String? = null,
    val isSettingsOpen: Boolean = false,
    val selectedProfileUser: ProfilePreviewData? = null,
    val reportTarget: ReportTargetData? = null,
    val reportSuccess: Boolean = false,
    val notificationsEnabled: Boolean = true
) {
    val visibleMessages: List<GlobalChatMessage>
        get() {
            val mutedIds = mutedUsers.map { it.userId }.toSet()
            return allMessages.filter { it.senderId !in mutedIds }
        }

    val activeCommentMessage: GlobalChatMessage?
        get() = allMessages.find { it.id == activeCommentMessageId }

    val activeComments: List<GlobalChatComment>
        get() {
            val mutedIds = mutedUsers.map { it.userId }.toSet()
            val list = commentsByMessageId[activeCommentMessageId] ?: emptyList()
            return list.filter { it.senderId !in mutedIds }
        }
}

data class ProfilePreviewData(
    val userId: String,
    val displayName: String,
    val username: String,
    val isOnline: Boolean = true,
    val bio: String = "Cinema Enthusiast • Active in Watchy Global Chat."
)

data class ReportTargetData(
    val targetId: String,
    val authorName: String,
    val authorUsername: String,
    val contentSnippet: String
)

class GlobalChatViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GlobalChatUiState())
    val uiState: StateFlow<GlobalChatUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        val now = System.currentTimeMillis()
        val initialMessages = listOf(
            GlobalChatMessage(
                id = "msg_1",
                senderId = "u_101",
                senderName = "Alex Chen",
                senderUsername = "alexc_cinema",
                content = "Welcome to Watchy Global! Who is ready for the Interstellar watch party tonight? 🚀🎬",
                timestamp = now - 1000 * 60 * 18,
                isSelf = false,
                isOnline = true,
                reactions = mapOf("❤️" to 14, "👍" to 8, "🐧" to 3),
                commentCount = 3
            ),
            GlobalChatMessage(
                id = "msg_2",
                senderId = "u_102",
                senderName = "Elena Rostova",
                senderUsername = "elena_films",
                content = "The cinematography in Dune Part Two is genuinely unmatched this decade. Greig Fraser is a genius.",
                timestamp = now - 1000 * 60 * 15,
                isSelf = false,
                isOnline = true,
                reactions = mapOf("👍" to 6, "❤️" to 5, "💀" to 2),
                commentCount = 2
            ),
            GlobalChatMessage(
                id = "msg_3",
                senderId = "self",
                senderName = "You",
                senderUsername = "watchy_hero",
                content = "I've already got my popcorn ready! What time does the room open?",
                timestamp = now - 1000 * 60 * 11,
                isSelf = true,
                isOnline = true,
                reactions = mapOf("❤️" to 3, "😆" to 1),
                userReaction = "❤️",
                commentCount = 1
            ),
            GlobalChatMessage(
                id = "msg_4",
                senderId = "u_103",
                senderName = "Marcus Brody",
                senderUsername = "brody_streams",
                content = "Room opens at 8:00 PM EST. Room Code will be broadcasted right here in Global Chat!",
                timestamp = now - 1000 * 60 * 7,
                isSelf = false,
                isOnline = false,
                reactions = mapOf("👍" to 12, "❤️" to 9),
                commentCount = 1
            ),
            GlobalChatMessage(
                id = "msg_5",
                senderId = "u_104",
                senderName = "Sarah Jenkins",
                senderUsername = "sarah_j",
                content = "Also doing an Anime Studio Ghibli marathon right after! Spirited Away + Princess Mononoke ✨",
                timestamp = now - 1000 * 60 * 2,
                isSelf = false,
                isOnline = true,
                reactions = mapOf("❤️" to 19, "👍" to 4, "😭" to 2),
                commentCount = 2
            )
        )

        val initialComments = mapOf(
            "msg_1" to listOf(
                GlobalChatComment(
                    id = "c_1_1",
                    messageId = "msg_1",
                    senderId = "u_102",
                    senderName = "Elena Rostova",
                    senderUsername = "elena_films",
                    content = "Count me in! The sound mixing on the docking scene is pure perfection in 4K.",
                    timestamp = now - 1000 * 60 * 16,
                    reactions = mapOf("👍" to 4)
                ),
                GlobalChatComment(
                    id = "c_1_2",
                    messageId = "msg_1",
                    senderId = "u_103",
                    senderName = "Marcus Brody",
                    senderUsername = "brody_streams",
                    content = "Setting up my 7.1 surround sound right now!",
                    timestamp = now - 1000 * 60 * 14,
                    reactions = mapOf("❤️" to 2)
                ),
                GlobalChatComment(
                    id = "c_1_3",
                    messageId = "msg_1",
                    senderId = "self",
                    senderName = "You",
                    senderUsername = "watchy_hero",
                    content = "Can't wait to watch it together with the synchronized player!",
                    timestamp = now - 1000 * 60 * 10,
                    isSelf = true,
                    reactions = mapOf("👍" to 1)
                )
            ),
            "msg_2" to listOf(
                GlobalChatComment(
                    id = "c_2_1",
                    messageId = "msg_2",
                    senderId = "u_104",
                    senderName = "Sarah Jenkins",
                    senderUsername = "sarah_j",
                    content = "Giedi Prime in infrared black-and-white gave me chills in the theater.",
                    timestamp = now - 1000 * 60 * 13,
                    reactions = mapOf("❤️" to 5)
                ),
                GlobalChatComment(
                    id = "c_2_2",
                    messageId = "msg_2",
                    senderId = "u_101",
                    senderName = "Alex Chen",
                    senderUsername = "alexc_cinema",
                    content = "Agreed, Denis Villeneuve delivered a cinematic masterpiece.",
                    timestamp = now - 1000 * 60 * 12,
                    reactions = mapOf("👍" to 3)
                )
            ),
            "msg_3" to listOf(
                GlobalChatComment(
                    id = "c_3_1",
                    messageId = "msg_3",
                    senderId = "u_103",
                    senderName = "Marcus Brody",
                    senderUsername = "brody_streams",
                    content = "Doors open 15 mins prior for pre-show sound checks!",
                    timestamp = now - 1000 * 60 * 9,
                    reactions = mapOf("❤️" to 1)
                )
            ),
            "msg_4" to listOf(
                GlobalChatComment(
                    id = "c_4_1",
                    messageId = "msg_4",
                    senderId = "u_102",
                    senderName = "Elena Rostova",
                    senderUsername = "elena_films",
                    content = "Copy that! Will be on standby.",
                    timestamp = now - 1000 * 60 * 5,
                    reactions = mapOf("👍" to 2)
                )
            ),
            "msg_5" to listOf(
                GlobalChatComment(
                    id = "c_5_1",
                    messageId = "msg_5",
                    senderId = "u_101",
                    senderName = "Alex Chen",
                    senderUsername = "alexc_cinema",
                    content = "Joe Hisaishi soundtracks on high fidelity are sublime.",
                    timestamp = now - 1000 * 60 * 1,
                    reactions = mapOf("❤️" to 6)
                ),
                GlobalChatComment(
                    id = "c_5_2",
                    messageId = "msg_5",
                    senderId = "u_102",
                    senderName = "Elena Rostova",
                    senderUsername = "elena_films",
                    content = "I'll join right after Interstellar finishes!",
                    timestamp = now - 1000 * 30,
                    reactions = mapOf("🐧" to 2)
                )
            )
        )

        _uiState.update {
            it.copy(
                allMessages = initialMessages,
                commentsByMessageId = initialComments
            )
        }
    }

    // Input handlers
    fun onInputTextChanged(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun onCommentInputTextChanged(text: String) {
        _uiState.update { it.copy(commentInputText = text) }
    }

    fun setActiveCommentMessageId(messageId: String?) {
        _uiState.update { it.copy(activeCommentMessageId = messageId, commentInputText = "") }
    }

    // Send Message
    fun sendMessage() {
        val text = _uiState.value.inputText.trim()
        if (text.isBlank()) return

        val newMessage = GlobalChatMessage(
            id = "msg_${System.currentTimeMillis()}",
            senderId = "self",
            senderName = "You",
            senderUsername = "watchy_hero",
            content = text,
            timestamp = System.currentTimeMillis(),
            isSelf = true,
            isOnline = true,
            commentCount = 0
        )

        _uiState.update { state ->
            state.copy(
                allMessages = state.allMessages + newMessage,
                inputText = ""
            )
        }
    }

    // Send Comment
    fun sendComment(messageId: String) {
        val text = _uiState.value.commentInputText.trim()
        if (text.isBlank()) return

        val newComment = GlobalChatComment(
            id = "c_${messageId}_${System.currentTimeMillis()}",
            messageId = messageId,
            senderId = "self",
            senderName = "You",
            senderUsername = "watchy_hero",
            content = text,
            timestamp = System.currentTimeMillis(),
            isSelf = true,
            isOnline = true
        )

        _uiState.update { state ->
            val existing = state.commentsByMessageId[messageId] ?: emptyList()
            val updatedMap = state.commentsByMessageId.toMutableMap().apply {
                put(messageId, existing + newComment)
            }
            val updatedMessages = state.allMessages.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(commentCount = msg.commentCount + 1)
                } else {
                    msg
                }
            }
            state.copy(
                commentsByMessageId = updatedMap,
                allMessages = updatedMessages,
                commentInputText = ""
            )
        }
    }

    // Toggle reaction on message
    fun addReaction(messageId: String, emoji: String) {
        if (emoji !in ALLOWED_GLOBAL_CHAT_EMOJIS) return

        _uiState.update { state ->
            val updated = state.allMessages.map { msg ->
                if (msg.id == messageId) {
                    val currentReactions = msg.reactions.toMutableMap()
                    val prevReaction = msg.userReaction
                    val isRemoving = prevReaction == emoji

                    if (prevReaction != null) {
                        val count = currentReactions[prevReaction] ?: 1
                        if (count <= 1) currentReactions.remove(prevReaction)
                        else currentReactions[prevReaction] = count - 1
                    }

                    val nextUserReaction = if (isRemoving) null else emoji
                    if (!isRemoving) {
                        val newCount = (currentReactions[emoji] ?: 0) + 1
                        currentReactions[emoji] = newCount
                    }

                    msg.copy(
                        reactions = currentReactions,
                        userReaction = nextUserReaction
                    )
                } else {
                    msg
                }
            }
            state.copy(allMessages = updated)
        }
    }

    // Toggle reaction on comment
    fun addCommentReaction(messageId: String, commentId: String, emoji: String) {
        if (emoji !in ALLOWED_GLOBAL_CHAT_EMOJIS) return

        _uiState.update { state ->
            val comments = state.commentsByMessageId[messageId] ?: return@update state
            val updatedComments = comments.map { comment ->
                if (comment.id == commentId) {
                    val currentReactions = comment.reactions.toMutableMap()
                    val prevReaction = comment.userReaction
                    val isRemoving = prevReaction == emoji

                    if (prevReaction != null) {
                        val count = currentReactions[prevReaction] ?: 1
                        if (count <= 1) currentReactions.remove(prevReaction)
                        else currentReactions[prevReaction] = count - 1
                    }

                    val nextUserReaction = if (isRemoving) null else emoji
                    if (!isRemoving) {
                        val newCount = (currentReactions[emoji] ?: 0) + 1
                        currentReactions[emoji] = newCount
                    }

                    comment.copy(
                        reactions = currentReactions,
                        userReaction = nextUserReaction
                    )
                } else {
                    comment
                }
            }
            val updatedMap = state.commentsByMessageId.toMutableMap().apply {
                put(messageId, updatedComments)
            }
            state.copy(commentsByMessageId = updatedMap)
        }
    }

    // Mute user
    fun muteUser(userId: String, displayName: String, username: String) {
        _uiState.update { state ->
            if (state.mutedUsers.any { it.userId == userId }) {
                state
            } else {
                val newMuted = state.mutedUsers + MutedUser(
                    userId = userId,
                    displayName = displayName,
                    username = username
                )
                state.copy(
                    mutedUsers = newMuted,
                    selectedProfileUser = null
                )
            }
        }
    }

    // Unmute user
    fun unmuteUser(userId: String) {
        _uiState.update { state ->
            state.copy(mutedUsers = state.mutedUsers.filterNot { it.userId == userId })
        }
    }

    // Settings
    fun openSettings(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    // Profile Dialog
    fun selectProfileUser(userId: String, displayName: String, username: String, isOnline: Boolean) {
        _uiState.update {
            it.copy(
                selectedProfileUser = ProfilePreviewData(
                    userId = userId,
                    displayName = displayName,
                    username = username,
                    isOnline = isOnline
                )
            )
        }
    }

    fun dismissProfileUser() {
        _uiState.update { it.copy(selectedProfileUser = null) }
    }

    // Reporting
    fun initiateReport(targetId: String, authorName: String, authorUsername: String, contentSnippet: String) {
        _uiState.update {
            it.copy(
                reportTarget = ReportTargetData(
                    targetId = targetId,
                    authorName = authorName,
                    authorUsername = authorUsername,
                    contentSnippet = contentSnippet
                ),
                reportSuccess = false
            )
        }
    }

    fun submitReport() {
        _uiState.update { it.copy(reportSuccess = true) }
    }

    fun dismissReport() {
        _uiState.update { it.copy(reportTarget = null, reportSuccess = false) }
    }

    // Global Chat Notification Preference (Inside Global Chat Settings)
    fun toggleNotifications() {
        _uiState.update { it.copy(notificationsEnabled = !it.notificationsEnabled) }
    }
}
