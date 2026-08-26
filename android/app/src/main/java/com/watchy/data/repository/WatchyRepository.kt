package com.watchy.data.repository

import com.watchy.data.model.MediaItem
import com.watchy.data.model.Message
import com.watchy.data.model.Party
import com.watchy.data.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Main repository interface for Watchy.
 * Provides a clean boundary so mock data can later be swapped with real APIs/WebSockets/WebRTC.
 */
interface WatchyRepository {
    fun getCurrentUser(): Flow<User?>
    fun getActiveParty(): Flow<Party?>
    fun getPartyMessages(partyId: String): Flow<List<Message>>
    fun getRecentParties(): Flow<List<Party>>

    suspend fun updateCurrentUser(user: User)
    suspend fun createParty(title: String, isPrivate: Boolean): Party
    suspend fun joinParty(roomCode: String): Result<Party>
    suspend fun leaveParty()
    suspend fun sendMessage(content: String)
    suspend fun updateMedia(mediaItem: MediaItem)
    suspend fun setPlaybackState(isPlaying: Boolean, positionSeconds: Long)
}
