package com.watchy.data.model

enum class MediaType {
    VIDEO_URL,
    STREAM,
    LOCAL_SYNC,
    SCREEN_SHARE
}

data class MediaItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val mediaType: MediaType = MediaType.VIDEO_URL,
    val durationSeconds: Long = 0L,
    val currentPositionSeconds: Long = 0L,
    val isPlaying: Boolean = false,
    val thumbnailUrl: String? = null
)
