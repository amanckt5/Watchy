package com.watchy.data.repository

import com.watchy.data.model.MediaItem
import com.watchy.data.model.MediaType
import com.watchy.data.model.Message
import com.watchy.data.model.MessageType
import com.watchy.data.model.Party
import com.watchy.data.model.PartyStatus
import com.watchy.data.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class MockWatchyRepositoryImpl : WatchyRepository {

    private val defaultUser = User(
        id = "user_guest_1",
        username = "alex_watcher",
        displayName = "Alex Rivers",
        avatarUrl = null,
        isHost = true,
        isOnline = true
    )

    private val _currentUser = MutableStateFlow<User?>(defaultUser)
    private val _activeParty = MutableStateFlow<Party?>(null)
    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    private val _recentParties = MutableStateFlow<List<Party>>(createMockRecentParties())

    override fun getCurrentUser(): Flow<User?> = _currentUser.asStateFlow()
    override fun getActiveParty(): Flow<Party?> = _activeParty.asStateFlow()
    override fun getPartyMessages(partyId: String): Flow<List<Message>> = _messages.asStateFlow()
    override fun getRecentParties(): Flow<List<Party>> = _recentParties.asStateFlow()

    override suspend fun updateCurrentUser(user: User) {
        _currentUser.value = user
    }

    override suspend fun createParty(title: String, isPrivate: Boolean): Party {
        val user = _currentUser.value ?: defaultUser
        val party = Party(
            id = UUID.randomUUID().toString(),
            roomCode = (100000..999999).random().toString(),
            title = title.ifBlank { "Movie Night Party" },
            host = user.copy(isHost = true),
            members = listOf(user),
            currentMedia = MediaItem(
                id = "media_sample_1",
                title = "Cosmic Odyssey (Trailer 4K)",
                subtitle = "Sci-Fi / 2m 45s",
                mediaType = MediaType.VIDEO_URL,
                durationSeconds = 165L,
                currentPositionSeconds = 0L,
                isPlaying = false
            ),
            status = PartyStatus.LOBBY,
            isPrivate = isPrivate
        )
        _activeParty.value = party
        _messages.value = listOf(
            Message(
                id = "sys_msg_1",
                senderId = "system",
                senderName = "System",
                content = "Party room created! Share code ${party.roomCode} to invite friends.",
                type = MessageType.SYSTEM
            )
        )
        return party
    }

    override suspend fun joinParty(roomCode: String): Result<Party> {
        val user = _currentUser.value ?: defaultUser
        if (roomCode.length != 6) {
            return Result.failure(IllegalArgumentException("Room code must be 6 digits"))
        }

        val party = Party(
            id = UUID.randomUUID().toString(),
            roomCode = roomCode,
            title = "Cyberpunk Series Watch",
            host = User(
                id = "host_99",
                username = "maya_streams",
                displayName = "Maya Chen",
                isHost = true,
                isOnline = true
            ),
            members = listOf(
                User(id = "host_99", username = "maya_streams", displayName = "Maya Chen", isHost = true),
                user.copy(isHost = false),
                User(id = "user_3", username = "kenji", displayName = "Kenji Sato")
            ),
            currentMedia = MediaItem(
                id = "media_sample_2",
                title = "Neon Nights: Episode 1",
                subtitle = "Action / Anime",
                durationSeconds = 1420L,
                currentPositionSeconds = 340L,
                isPlaying = true
            ),
            status = PartyStatus.WATCHING,
            isPrivate = false
        )
        _activeParty.value = party
        return Result.success(party)
    }

    override suspend fun leaveParty() {
        _activeParty.value = null
        _messages.value = emptyList()
    }

    override suspend fun sendMessage(content: String) {
        val user = _currentUser.value ?: defaultUser
        val newMessage = Message(
            id = UUID.randomUUID().toString(),
            senderId = user.id,
            senderName = user.displayName,
            content = content,
            type = MessageType.TEXT
        )
        _messages.value = _messages.value + newMessage
    }

    override suspend fun updateMedia(mediaItem: MediaItem) {
        _activeParty.value = _activeParty.value?.copy(currentMedia = mediaItem)
    }

    override suspend fun setPlaybackState(isPlaying: Boolean, positionSeconds: Long) {
        _activeParty.value = _activeParty.value?.let { party ->
            party.copy(
                currentMedia = party.currentMedia?.copy(
                    isPlaying = isPlaying,
                    currentPositionSeconds = positionSeconds
                )
            )
        }
    }

    private fun createMockRecentParties(): List<Party> {
        val host = User("u1", "sam", "Sam Wilson")
        return listOf(
            Party(
                id = "p1",
                roomCode = "849201",
                title = "Anime Weekend Marathon",
                host = host,
                members = listOf(host, defaultUser),
                status = PartyStatus.LOBBY
            ),
            Party(
                id = "p2",
                roomCode = "519342",
                title = "Gaming Tournament Highlights",
                host = User("u2", "jordan", "Jordan Lee"),
                status = PartyStatus.WATCHING
            )
        )
    }
}
