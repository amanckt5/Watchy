package com.wachy.data.model

import java.net.URI
import java.util.Locale

enum class RoomType(val displayName: String) {
    WATCH_PARTY("Watch Party"),
    HANGOUT("Hangout Room")
}

enum class RoomPrivacyOption(val displayName: String, val subtitle: String) {
    PUBLIC("Public", "Visible in Discover feed • Anyone can join"),
    PRIVATE("Private", "Hidden from Discover • Numeric password & approval")
}

enum class RoomStatus {
    ACTIVE,
    DESTROYED
}

enum class VideoSourcePlatform(val displayName: String) {
    YOUTUBE("YouTube"),
    VIMEO("Vimeo"),
    TWITCH("Twitch"),
    DIRECT_STREAM("Direct Video Link")
}

data class VideoSourceMetadata(
    val rawUrl: String,
    val normalizedUrl: String,
    val platform: VideoSourcePlatform,
    val title: String,
    val thumbnailUrl: String? = null
)

data class FutureVideoSourceOption(
    val id: String,
    val name: String,
    val subtitle: String,
    val badgeLabel: String = "Coming Soon"
)

object FutureVideoSourcesCatalog {
    val items: List<FutureVideoSourceOption> = listOf(
        FutureVideoSourceOption("netflix", "Netflix", "Synced cinema playback"),
        FutureVideoSourceOption("prime", "Amazon Prime Video", "Prime Watch Party"),
        FutureVideoSourceOption("crunchyroll", "Crunchyroll", "Anime simulcasts"),
        FutureVideoSourceOption("gallery", "Gallery", "Device video library"),
        FutureVideoSourceOption("google_photos", "Google Photos", "Cloud video albums"),
        FutureVideoSourceOption("google_drive", "Google Drive", "Shared video files")
    )
}

data class RoomPermissionSet(
    val canApproveJoinRequests: Boolean = false,
    val canInviteUsers: Boolean = false,
    val canManageVideo: Boolean = false
) {
    val hasAnyPermission: Boolean
        get() = canApproveJoinRequests || canInviteUsers || canManageVideo
}

data class RoomAdminAssignment(
    val userId: String,
    val displayName: String,
    val username: String,
    val permissions: RoomPermissionSet,
    val assignedByOwnerId: String
)

enum class JoinRequestStatus {
    PENDING,
    APPROVED,
    REJECTED,
    EXPIRED
}

data class PrivateJoinRequest(
    val id: String,
    val roomId: String,
    val roomCode: String,
    val requesterId: String,
    val requesterName: String,
    val requesterUsername: String,
    val status: JoinRequestStatus = JoinRequestStatus.PENDING,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

enum class InvitationStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
    REVOKED,
    EXPIRED
}

data class RoomInvitation(
    val id: String,
    val roomId: String,
    val roomCode: String,
    val roomTitle: String,
    val roomType: RoomType,
    val hostName: String,
    val targetUserId: String,
    val targetUsername: String,
    val invitedByUserId: String,
    val status: InvitationStatus = InvitationStatus.PENDING,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class RoomParticipant(
    val userId: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String? = null,
    val isOwner: Boolean = false,
    val isOnline: Boolean = true
)

/**
 * UI-preview mock voice state for a participant inside an active Hangout room.
 * Speaking ring animations activate ONLY when [isSpeaking] is true and [isMicMuted] is false.
 */
data class RoomParticipantVoiceState(
    val isMicMuted: Boolean = true,
    val isSpeaking: Boolean = false,
    val audioLevel: Float = 0f
)

data class RoomChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val content: String,
    val timestampLabel: String,
    val isSelf: Boolean = false,
    val imageUri: String? = null
)

data class WachyRoom(
    val internalId: String,
    val roomCode: String,
    val title: String,
    val roomType: RoomType,
    val videoSource: VideoSourceMetadata? = null,
    val privacy: RoomPrivacyOption = RoomPrivacyOption.PUBLIC,
    val numericPassword: String? = null,
    val ownerId: String,
    val ownerName: String,
    val ownerUsername: String,
    val ownerAvatarUrl: String? = null,
    val admins: List<RoomAdminAssignment> = emptyList(),
    val participants: List<RoomParticipant> = emptyList(),
    val status: RoomStatus = RoomStatus.ACTIVE,
    val hasFriendInside: Boolean = false,
    val isTrending: Boolean = false,
    val category: String = "All",
    val allowHostOnlyPlayback: Boolean = true,
    val allowVideoQueue: Boolean = true,
    val allowGroupChat: Boolean = true,
    val allowParticipantMic: Boolean = true,
    val isVoiceEnabled: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    fun isOwner(userId: String): Boolean = ownerId == userId

    fun canApproveJoinRequests(userId: String): Boolean =
        isOwner(userId) || admins.any { it.userId == userId && it.permissions.canApproveJoinRequests }

    fun canInviteUsers(userId: String): Boolean =
        isOwner(userId) || admins.any { it.userId == userId && it.permissions.canInviteUsers }

    fun canManageVideo(userId: String): Boolean =
        roomType == RoomType.WATCH_PARTY &&
            (isOwner(userId) || admins.any { it.userId == userId && it.permissions.canManageVideo })

    fun canControlPlayback(userId: String): Boolean =
        roomType == RoomType.WATCH_PARTY &&
            (!allowHostOnlyPlayback || canManageVideo(userId))

    fun canUseMicrophone(userId: String): Boolean =
        roomType == RoomType.HANGOUT &&
            isVoiceEnabled &&
            (isOwner(userId) || allowParticipantMic)

    fun canSendGroupChat(userId: String): Boolean =
        allowGroupChat || isOwner(userId) || admins.any { it.userId == userId }
}

sealed class VideoLinkValidationResult {
    data object Empty : VideoLinkValidationResult()
    data class Valid(val metadata: VideoSourceMetadata) : VideoLinkValidationResult()
    data class Invalid(val errorMessage: String) : VideoLinkValidationResult()
}

object VideoLinkValidator {
    private val DIRECT_MEDIA_EXTENSIONS = listOf(".mp4", ".webm", ".m3u8", ".mov", ".mkv")
    private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{6,15}$")

    fun validate(rawInput: String): VideoLinkValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return VideoLinkValidationResult.Empty
        }

        if (trimmed.contains(" ") || trimmed.contains("\n")) {
            return VideoLinkValidationResult.Invalid("Video link cannot contain spaces.")
        }

        val normalizedUrl = if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else if (trimmed.contains(".")) {
            "https://$trimmed"
        } else {
            return VideoLinkValidationResult.Invalid("Please enter a valid video URL (e.g. https://youtube.com/...).")
        }

        val uri = try {
            URI(normalizedUrl)
        } catch (_: Exception) {
            return VideoLinkValidationResult.Invalid("Invalid URL format. Check the link and try again.")
        }

        val scheme = uri.scheme?.lowercase(Locale.US)
        val host = uri.host?.lowercase(Locale.US)?.removePrefix("www.")?.removePrefix("m.")
        if (scheme !in listOf("http", "https") || host.isNullOrBlank() || !host.contains(".")) {
            return VideoLinkValidationResult.Invalid("Please enter a complete web video link.")
        }

        // 1. YouTube
        if (host == "youtube.com" || host == "youtu.be" || host == "music.youtube.com") {
            val videoId = extractYouTubeId(host, uri)
                ?: return VideoLinkValidationResult.Invalid("Paste a specific YouTube video or live stream link.")
            val shortLabel = videoId.take(8)
            return VideoLinkValidationResult.Valid(
                VideoSourceMetadata(
                    rawUrl = trimmed,
                    normalizedUrl = normalizedUrl,
                    platform = VideoSourcePlatform.YOUTUBE,
                    title = "YouTube Video ($shortLabel)",
                    thumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
                )
            )
        }

        // 2. Vimeo
        if (host == "vimeo.com" || host == "player.vimeo.com") {
            val pathSegments = uri.path?.split("/")?.filter { it.isNotBlank() }.orEmpty()
            val hasNumericId = pathSegments.any { seg -> seg.all { it.isDigit() } && seg.length >= 5 }
            if (!hasNumericId) {
                return VideoLinkValidationResult.Invalid("Paste a valid Vimeo video URL (e.g. vimeo.com/123456).")
            }
            return VideoLinkValidationResult.Valid(
                VideoSourceMetadata(
                    rawUrl = trimmed,
                    normalizedUrl = normalizedUrl,
                    platform = VideoSourcePlatform.VIMEO,
                    title = "Vimeo Stream #${pathSegments.lastOrNull().orEmpty()}",
                    thumbnailUrl = null
                )
            )
        }

        // 3. Twitch
        if (host == "twitch.tv" || host == "clips.twitch.tv") {
            val channel = uri.path?.split("/")?.firstOrNull { it.isNotBlank() }
            if (channel.isNullOrBlank()) {
                return VideoLinkValidationResult.Invalid("Paste a Twitch channel or clip URL.")
            }
            return VideoLinkValidationResult.Valid(
                VideoSourceMetadata(
                    rawUrl = trimmed,
                    normalizedUrl = normalizedUrl,
                    platform = VideoSourcePlatform.TWITCH,
                    title = "Twitch • $channel",
                    thumbnailUrl = null
                )
            )
        }

        // 4. Direct playable video file URL (.mp4, .webm, .m3u8, .mov, .mkv)
        val pathLower = uri.path?.lowercase(Locale.US).orEmpty()
        if (DIRECT_MEDIA_EXTENSIONS.any { pathLower.endsWith(it) }) {
            val fileName = uri.path?.substringAfterLast("/")?.substringBefore("?")?.ifBlank { "Stream" } ?: "Stream"
            return VideoLinkValidationResult.Valid(
                VideoSourceMetadata(
                    rawUrl = trimmed,
                    normalizedUrl = normalizedUrl,
                    platform = VideoSourcePlatform.DIRECT_STREAM,
                    title = fileName,
                    thumbnailUrl = null
                )
            )
        }

        return VideoLinkValidationResult.Invalid(
            "Unsupported link. Paste a YouTube, Vimeo, Twitch, or direct .mp4 / .m3u8 video link."
        )
    }

    private fun extractYouTubeId(host: String, uri: URI): String? {
        val path = uri.path.orEmpty()
        if (host == "youtu.be") {
            val candidate = path.trim('/').substringBefore('/')
            return candidate.takeIf { YOUTUBE_ID_REGEX.matches(it) }
        }
        val query = uri.rawQuery.orEmpty()
        if (query.isNotEmpty()) {
            val vParam = query.split("&")
                .mapNotNull { part ->
                    val kv = part.split("=", limit = 2)
                    if (kv.size == 2 && kv[0] == "v") kv[1] else null
                }
                .firstOrNull()
            if (vParam != null && YOUTUBE_ID_REGEX.matches(vParam)) {
                return vParam
            }
        }
        val segments = path.split("/").filter { it.isNotBlank() }
        if (segments.size >= 2 && segments[0] in listOf("shorts", "live", "embed", "v")) {
            val candidate = segments[1]
            if (YOUTUBE_ID_REGEX.matches(candidate)) return candidate
        }
        return null
    }
}

sealed class NumericPasswordValidationResult {
    data object Valid : NumericPasswordValidationResult()
    data class Invalid(val errorMessage: String) : NumericPasswordValidationResult()
}

object NumericPasswordValidator {
    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 8

    fun validate(password: String): NumericPasswordValidationResult {
        if (password.isEmpty()) {
            return NumericPasswordValidationResult.Invalid("Numeric room password is required for Private rooms.")
        }
        if (!password.all { it.isDigit() }) {
            return NumericPasswordValidationResult.Invalid("Password must contain numbers only (0-9).")
        }
        if (password.length < MIN_LENGTH) {
            return NumericPasswordValidationResult.Invalid("Enter at least $MIN_LENGTH digits.")
        }
        if (password.length > MAX_LENGTH) {
            return NumericPasswordValidationResult.Invalid("Password cannot exceed $MAX_LENGTH digits.")
        }
        return NumericPasswordValidationResult.Valid
    }
}
