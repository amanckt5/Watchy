package com.watchy.data.model

enum class PartyStatus {
    LOBBY,
    WATCHING,
    PAUSED,
    ENDED
}

data class Party(
    val id: String,
    val roomCode: String,
    val title: String,
    val host: User,
    val members: List<User> = emptyList(),
    val currentMedia: MediaItem? = null,
    val status: PartyStatus = PartyStatus.LOBBY,
    val isPrivate: Boolean = false,
    val passcode: String? = null,
    val maxParticipants: Int = 10,
    val createdAt: Long = System.currentTimeMillis()
)
