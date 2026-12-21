package com.wachy.data.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

enum class CategoryFilter(val displayName: String, val headingDescription: String) {
    INVITED("Invited", "Parties you've been invited to"),
    FRIENDS("Friends", "Parties your friends are watching"),
    TRENDING("Trending", "Trending watch parties"),
    ALL("All", "All watch parties")
}

enum class RoomPrivacy(val displayName: String) {
    PUBLIC("Public"),
    FRIENDS_ONLY("Friends Only"),
    PRIVATE("Private"),
    INVITE_ONLY("Private")
}

@Immutable
data class WatchPartyCardData(
    val id: String,
    val roomCode: String,
    val title: String,
    val videoTitle: String = title,
    val hostName: String,
    val hostAvatarUrl: String? = null,
    val isHostOnline: Boolean = true,
    val isHostVip: Boolean = false,
    val currentParticipants: Int,
    val maxParticipants: Int = 50,
    val privacy: RoomPrivacy = RoomPrivacy.PUBLIC,
    val roomType: RoomType = RoomType.WATCH_PARTY,
    val source: String = "YouTube",
    val category: String = "All",
    val isLive: Boolean = true,
    val mediaSubtitle: String? = null,
    val bannerGradientColors: List<Long> = listOf(0xFF1E1E2E, 0xFF11111B),
    val backdropImageUrl: String? = null,
    @DrawableRes val thumbnailResId: Int? = null,
    val isInvited: Boolean = false,
    val hasFriendInside: Boolean = false,
    val isTrending: Boolean = false,
    val invitationId: String? = null,
    val isApprovedPrivate: Boolean = false
)

data class WatchedHistoryItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val lastWatchedTime: String,
    val progressPercent: Float,
    val hostName: String
)

data class FriendActivityItem(
    val id: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String? = null,
    val isOnline: Boolean = true,
    val currentPartyTitle: String? = null
)

enum class AppLanguage(val code: String, val nativeName: String, val englishName: String, val flag: String) {
    ENGLISH("en", "English (US)", "English", "🇺🇸"),
    SPANISH("es", "Español", "Spanish", "🇪🇸"),
    HINDI("hi", "हिन्दी", "Hindi", "🇮🇳"),
    FRENCH("fr", "Français", "French", "🇫🇷"),
    GERMAN("de", "Deutsch", "German", "🇩🇪"),
    JAPANESE("ja", "日本語", "Japanese", "🇯🇵"),
    PORTUGUESE("pt", "Português", "Portuguese", "🇧🇷"),
    KOREAN("ko", "한국어", "Korean", "🇰🇷")
}

enum class WachyPermissionType {
    NOTIFICATIONS,
    MICROPHONE,
    GALLERY_PHOTOS,
    CAMERA,
    LOCATION
}

enum class FriendRequestAlertMode {
    POPUP,
    SILENT
}

