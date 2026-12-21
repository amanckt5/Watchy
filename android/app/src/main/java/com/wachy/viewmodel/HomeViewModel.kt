package com.wachy.viewmodel

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import com.wachy.R
import com.wachy.data.manager.RoomCodeManager
import com.wachy.data.model.*
import com.wachy.ui.theme.WachyAccentPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PreviewPeerOption(
    val userId: String,
    val displayName: String,
    val username: String
)

sealed class RoomCodeLookupResult {
    data class NotFound(val queryCode: String) : RoomCodeLookupResult()
    data class Unavailable(val reason: String) : RoomCodeLookupResult()
    data class PublicOrAuthorized(val room: WachyRoom) : RoomCodeLookupResult()
    data class AlreadyPending(val roomCode: String, val request: PrivateJoinRequest) : RoomCodeLookupResult()
    data class RequiresPassword(val roomCode: String, val hostDisplayName: String) : RoomCodeLookupResult()
}

sealed class PrivatePasswordSubmitResult {
    data class Error(val message: String) : PrivatePasswordSubmitResult()
    data class AlreadyPending(val request: PrivateJoinRequest) : PrivatePasswordSubmitResult()
    data class RequestSubmitted(val request: PrivateJoinRequest) : PrivatePasswordSubmitResult()
}

data class HomeUiState(
    val currentUserId: String = "current_user",
    val currentUserDisplayName: String = "You",
    val currentUserUsername: String = "alex_wachy",
    val searchQuery: String = "",
    val selectedCategory: CategoryFilter = CategoryFilter.ALL,
    val rooms: List<WachyRoom> = emptyList(),
    val joinRequests: List<PrivateJoinRequest> = emptyList(),
    val invitations: List<RoomInvitation> = emptyList(),
    val partyRooms: List<WatchPartyCardData> = emptyList(),
    val watchedHistory: List<WatchedHistoryItem> = emptyList(),
    val activeFriends: List<FriendActivityItem> = emptyList(),
    val recentPeople: List<RecentPersonInteraction> = emptyList(),
    val activeRoomId: String? = null,
    val roomChatMessagesByRoomId: Map<String, List<RoomChatMessage>> = emptyMap(),
    val ownerNotifications: List<String> = emptyList(),

    // UI Panels / Sheets
    val isHamburgerOpen: Boolean = false,
    val isPremiumSheetOpen: Boolean = false,
    val isCreatePartySheetOpen: Boolean = false,
    val activePermissionRequest: WachyPermissionType? = null,

    // Application Settings (Home & Main Wachy Settings)
    val stopInvitations: Boolean = false,
    val invitationsAllowed: Boolean = true,
    val lastSeenVisible: Boolean = true,
    val friendRequestAlertMode: FriendRequestAlertMode = FriendRequestAlertMode.POPUP,
    val nsfwContentEnabled: Boolean = false,
    val isNsfwNoticeOpen: Boolean = false,
    val pipEnabled: Boolean = true,
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val isLanguagePickerOpen: Boolean = false,
    val accentPreset: WachyAccentPreset = WachyAccentPreset.DEFAULT,
    val isAccentPickerOpen: Boolean = false,
    val grantedPermissions: Set<WachyPermissionType> = setOf(WachyPermissionType.NOTIFICATIONS),
    val showOnlineStatus: Boolean = true,

    // Banner / Status
    val isConvertingRoomType: Boolean = false,
    val toastMessage: String? = null
) {
    /**
     * Strict visibility rules:
     * - Invited section: ONLY active rooms where the current user has a PENDING invitation OR an APPROVED private request.
     * - Friends / Trending / All (Discover): ONLY active PUBLIC rooms (PRIVATE rooms NEVER appear here).
     */
    val invitedPartyRooms: List<WatchPartyCardData>
        get() = partyRooms.filter { room ->
            (room.isInvited || room.isApprovedPrivate) && matchesSearch(room)
        }

    val friendsPartyRooms: List<WatchPartyCardData>
        get() = partyRooms.filter { room ->
            room.privacy != RoomPrivacy.PRIVATE && room.hasFriendInside && !room.isInvited && matchesSearch(room)
        }

    val trendingPartyRooms: List<WatchPartyCardData>
        get() = partyRooms.filter { room ->
            room.privacy != RoomPrivacy.PRIVATE && (room.isTrending || room.currentParticipants >= 20) && matchesSearch(room)
        }

    val discoverPartyRooms: List<WatchPartyCardData>
        get() = partyRooms.filter { room ->
            room.privacy != RoomPrivacy.PRIVATE && matchesSearch(room)
        }

    val filteredPartyRooms: List<WatchPartyCardData>
        get() = when (selectedCategory) {
            CategoryFilter.ALL -> discoverPartyRooms
            CategoryFilter.INVITED -> invitedPartyRooms
            CategoryFilter.FRIENDS -> friendsPartyRooms
            CategoryFilter.TRENDING -> trendingPartyRooms
        }

    val currentUserPendingRequests: List<PrivateJoinRequest>
        get() {
            val activeRoomIds = rooms.filter { it.status == RoomStatus.ACTIVE }.map { it.internalId }.toSet()
            return joinRequests.filter {
                it.requesterId == currentUserId &&
                    it.status == JoinRequestStatus.PENDING &&
                    it.roomId in activeRoomIds
            }
        }

    fun getRoomById(roomId: String): WachyRoom? =
        rooms.firstOrNull { it.internalId == roomId && it.status == RoomStatus.ACTIVE }

    private fun matchesSearch(room: WatchPartyCardData): Boolean {
        val trimmed = searchQuery.trim()
        if (trimmed.isBlank()) return true

        if (trimmed.startsWith("@")) {
            val userTerm = trimmed.substring(1).trim().lowercase()
            if (userTerm.isBlank()) return true
            val hostNameLower = room.hostName.lowercase()
            val hostUsernameLower = room.hostName.lowercase().replace(" ", "_")
            return hostNameLower.contains(userTerm) ||
                hostUsernameLower.contains(userTerm) ||
                "@$hostNameLower".contains(trimmed.lowercase()) ||
                "@$hostUsernameLower".contains(trimmed.lowercase())
        }

        val q = trimmed.lowercase()
        val cleanCodeQuery = q.removePrefix("wachy-").removePrefix("wachy").trim()

        val hostNameLower = room.hostName.lowercase()
        val hostUsernameLower = room.hostName.lowercase().replace(" ", "_")
        val titleLower = room.title.lowercase()
        val videoTitleLower = room.videoTitle.lowercase()
        val categoryLower = room.category.lowercase()
        val sourceLower = room.source.lowercase()
        val roomCodeLower = room.roomCode.lowercase()
        val fullRoomCodeLower = "wachy-$roomCodeLower"
        val mediaSubLower = room.mediaSubtitle?.lowercase() ?: ""

        return hostNameLower.contains(q) ||
            hostUsernameLower.contains(q) ||
            titleLower.contains(q) ||
            videoTitleLower.contains(q) ||
            categoryLower.contains(q) ||
            sourceLower.contains(q) ||
            roomCodeLower.contains(q) ||
            (cleanCodeQuery.isNotEmpty() && roomCodeLower.contains(cleanCodeQuery)) ||
            fullRoomCodeLower.contains(q) ||
            mediaSubLower.contains(q)
    }
}

class HomeViewModel(
    private val prefs: SharedPreferences? = null,
    val roomCodeManager: RoomCodeManager = RoomCodeManager()
) : ViewModel() {

    companion object {
        private const val KEY_SHOW_ONLINE_STATUS = "show_online_status"
        private const val KEY_LAST_SEEN_VISIBLE = "last_seen_visible"
        private const val KEY_INVITATIONS_ALLOWED = "invitations_allowed"
        private const val KEY_FRIEND_REQUEST_ALERT_MODE = "friend_request_alert_mode"
        private const val KEY_NSFW_ENABLED = "nsfw_enabled"
        private const val KEY_PIP_ENABLED = "pip_enabled"
        private const val KEY_APP_ACCENT_COLOR = WachyAccentPreset.PREFS_KEY
        private const val MAX_ROOM_CHAT_MESSAGES = 100
        private const val MAX_ROOM_PARTICIPANTS = 50
        private const val MAX_OWNER_NOTIFICATIONS = 50
    }

    val peerDirectory: List<PreviewPeerOption> = listOf(
        PreviewPeerOption("user_aryan", "Aryan", "aryan_k"),
        PreviewPeerOption("user_sneha", "Sneha", "sneha_r"),
        PreviewPeerOption("user_kenji", "Kenji", "kenji_s"),
        PreviewPeerOption("user_elena", "Elena", "elena_r"),
        PreviewPeerOption("user_maya", "Maya Chen", "maya_chen"),
        PreviewPeerOption("user_david", "David", "david_w")
    )

    private var roomIdCounter = 100
    private var requestCounter = 10
    private var inviteCounter = 10
    private val conversionLock = Any()

    private val _uiState = MutableStateFlow(buildInitialUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private fun buildInitialUiState(): HomeUiState {
        val currentUserId = "current_user"
        val initialRooms = createInitialWachyRooms()
        val initialInvites = createInitialInvitations()
        val initialCards = projectFeedCards(
            rooms = initialRooms,
            invitations = initialInvites,
            joinRequests = emptyList(),
            currentUserId = currentUserId
        )
        val appLocales = try {
            androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
        } catch (e: Exception) {
            androidx.core.os.LocaleListCompat.getEmptyLocaleList()
        }
        val langTag = appLocales.get(0)?.language ?: "en"
        val initialLang = AppLanguage.values().firstOrNull { it.code == langTag } ?: AppLanguage.ENGLISH

        val isInvitationsAllowed = prefs?.getBoolean(KEY_INVITATIONS_ALLOWED, true) ?: true

        return HomeUiState(
            currentUserId = currentUserId,
            rooms = initialRooms,
            invitations = initialInvites,
            partyRooms = initialCards,
            watchedHistory = createInitialWatchedHistory(),
            activeFriends = createInitialActiveFriends(),
            recentPeople = createInitialRecentPeople(),
            roomChatMessagesByRoomId = createInitialRoomChats(initialRooms),
            accentPreset = WachyAccentPreset.fromId(
                prefs?.getString(KEY_APP_ACCENT_COLOR, WachyAccentPreset.DEFAULT.id)
            ),
            showOnlineStatus = prefs?.getBoolean(KEY_SHOW_ONLINE_STATUS, true) ?: true,
            lastSeenVisible = prefs?.getBoolean(KEY_LAST_SEEN_VISIBLE, true) ?: true,
            invitationsAllowed = isInvitationsAllowed,
            stopInvitations = !isInvitationsAllowed,
            friendRequestAlertMode = try {
                FriendRequestAlertMode.valueOf(prefs?.getString(KEY_FRIEND_REQUEST_ALERT_MODE, "POPUP") ?: "POPUP")
            } catch (e: Exception) {
                FriendRequestAlertMode.POPUP
            },
            nsfwContentEnabled = prefs?.getBoolean(KEY_NSFW_ENABLED, false) ?: false,
            pipEnabled = prefs?.getBoolean(KEY_PIP_ENABLED, true) ?: true,
            selectedLanguage = initialLang
        )
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onCategorySelected(category: CategoryFilter) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setHamburgerOpen(isOpen: Boolean) {
        _uiState.update { it.copy(isHamburgerOpen = isOpen) }
    }

    fun setPremiumSheetOpen(isOpen: Boolean) {
        _uiState.update { it.copy(isPremiumSheetOpen = isOpen) }
    }

    fun setCreatePartySheetOpen(isOpen: Boolean) {
        _uiState.update { it.copy(isCreatePartySheetOpen = isOpen) }
    }

    fun requestPermission(type: WachyPermissionType) {
        if (!_uiState.value.grantedPermissions.contains(type)) {
            _uiState.update { it.copy(activePermissionRequest = type) }
        }
    }

    fun dismissPermissionDialog() {
        val current = _uiState.value.activePermissionRequest
        _uiState.update { state ->
            state.copy(
                activePermissionRequest = null,
                toastMessage = if (current == WachyPermissionType.MICROPHONE) {
                    "Microphone permission is required to speak in party rooms."
                } else state.toastMessage
            )
        }
    }

    fun grantCurrentPermission() {
        val current = _uiState.value.activePermissionRequest
        if (current != null) {
            _uiState.update { state ->
                state.copy(
                    grantedPermissions = state.grantedPermissions + current,
                    activePermissionRequest = null,
                    toastMessage = "${current.name.replace('_', ' ')} permission enabled"
                )
            }
        }
    }

    // Main Wachy Settings operations
    fun toggleStopInvitations() {
        _uiState.update { state ->
            val next = !state.stopInvitations
            val allowed = !next
            prefs?.edit()?.putBoolean(KEY_INVITATIONS_ALLOWED, allowed)?.apply()
            state.copy(
                stopInvitations = next,
                invitationsAllowed = allowed,
                toastMessage = if (next) "Party invitations stopped" else "Party invitations allowed"
            )
        }
    }

    fun dismissNsfwNotice() {
        _uiState.update { it.copy(isNsfwNoticeOpen = false) }
    }

    fun togglePip() {
        _uiState.update { state ->
            val next = !state.pipEnabled
            prefs?.edit()?.putBoolean(KEY_PIP_ENABLED, next)?.apply()
            state.copy(
                pipEnabled = next,
                toastMessage = if (next) "Picture-in-Picture enabled" else "Picture-in-Picture disabled"
            )
        }
    }

    fun toggleShowOnlineStatus() {
        _uiState.update { state ->
            val next = !state.showOnlineStatus
            prefs?.edit()?.putBoolean(KEY_SHOW_ONLINE_STATUS, next)?.apply()
            state.copy(
                showOnlineStatus = next,
                toastMessage = if (next) "Online status visible to others" else "Online status hidden from others"
            )
        }
    }

    fun toggleLastSeen() {
        _uiState.update { state ->
            val next = !state.lastSeenVisible
            prefs?.edit()?.putBoolean(KEY_LAST_SEEN_VISIBLE, next)?.apply()
            state.copy(
                lastSeenVisible = next,
                toastMessage = if (next) "Last seen visible to others" else "Last seen hidden from others"
            )
        }
    }

    fun setInvitationsAllowed(allowed: Boolean) {
        prefs?.edit()?.putBoolean(KEY_INVITATIONS_ALLOWED, allowed)?.apply()
        _uiState.update { state ->
            state.copy(
                invitationsAllowed = allowed,
                stopInvitations = !allowed,
                toastMessage = if (allowed) "Watch party invitations allowed" else "Watch party invitations restricted"
            )
        }
    }

    fun setFriendRequestAlertMode(mode: FriendRequestAlertMode) {
        prefs?.edit()?.putString(KEY_FRIEND_REQUEST_ALERT_MODE, mode.name)?.apply()
        _uiState.update { state ->
            state.copy(
                friendRequestAlertMode = mode,
                toastMessage = "Friend request alerts set to ${mode.name.lowercase().replaceFirstChar { it.uppercase() }}"
            )
        }
    }

    fun toggleNsfwContent() {
        _uiState.update { state ->
            val next = !state.nsfwContentEnabled
            if (next && !state.isNsfwNoticeOpen) {
                state.copy(isNsfwNoticeOpen = true)
            } else {
                prefs?.edit()?.putBoolean(KEY_NSFW_ENABLED, next)?.apply()
                state.copy(
                    nsfwContentEnabled = next,
                    toastMessage = if (next) "Mature / NSFW content allowed (18+)" else "Mature / NSFW content filtered"
                )
            }
        }
    }

    fun confirmNsfwContent() {
        prefs?.edit()?.putBoolean(KEY_NSFW_ENABLED, true)?.apply()
        _uiState.update {
            it.copy(
                nsfwContentEnabled = true,
                isNsfwNoticeOpen = false,
                toastMessage = "Mature / NSFW content allowed (18+)"
            )
        }
    }

    fun setLanguagePickerOpen(isOpen: Boolean) {
        _uiState.update { it.copy(isLanguagePickerOpen = isOpen) }
    }

    fun selectLanguage(language: AppLanguage) {
        try {
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                androidx.core.os.LocaleListCompat.forLanguageTags(language.code)
            )
        } catch (e: Exception) {
            // Ignored if delegate not active
        }
        _uiState.update {
            it.copy(
                selectedLanguage = language,
                isLanguagePickerOpen = false,
                toastMessage = "Language set to ${language.nativeName}"
            )
        }
    }

    fun setAccentPickerOpen(isOpen: Boolean) {
        _uiState.update { it.copy(isAccentPickerOpen = isOpen) }
    }

    fun selectAccent(preset: WachyAccentPreset) {
        prefs?.edit()?.putString(KEY_APP_ACCENT_COLOR, preset.id)?.apply()
        _uiState.update {
            it.copy(
                accentPreset = preset,
                toastMessage = if (preset == WachyAccentPreset.DEFAULT) {
                    "App accent reset to Default"
                } else {
                    "App accent set to ${preset.displayName}"
                }
            )
        }
    }

    fun triggerToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    // -------------------------------------------------------------------------
    // Room Creation, Lifecycle, Privacy, Code Lookup & In-Room Management
    // -------------------------------------------------------------------------

    fun createRoom(
        videoUrlInput: String,
        privacy: RoomPrivacyOption,
        numericPassword: String,
        customTitle: String = "",
        selectedRoomType: RoomType = RoomType.WATCH_PARTY
    ): Result<WachyRoom> {
        val state = _uiState.value
        val videoMeta = if (selectedRoomType == RoomType.WATCH_PARTY) {
            when (val videoValidation = VideoLinkValidator.validate(videoUrlInput)) {
                is VideoLinkValidationResult.Valid -> videoValidation.metadata
                is VideoLinkValidationResult.Empty -> {
                    return Result.failure(
                        IllegalArgumentException("Paste a playable video link to create a Watch Party, or switch to Hangout Room.")
                    )
                }
                is VideoLinkValidationResult.Invalid -> {
                    return Result.failure(IllegalArgumentException(videoValidation.errorMessage))
                }
            }
        } else {
            null
        }

        if (privacy == RoomPrivacyOption.PRIVATE) {
            val pwResult = NumericPasswordValidator.validate(numericPassword)
            if (pwResult is NumericPasswordValidationResult.Invalid) {
                return Result.failure(IllegalArgumentException(pwResult.errorMessage))
            }
        }

        val roomType = selectedRoomType

        val activeCodes = state.rooms
            .filter { it.status == RoomStatus.ACTIVE }
            .map { it.roomCode }
            .toSet()

        val allocatedCode = roomCodeManager.allocateCode(activeCodes)
        roomIdCounter += 1
        val internalId = "room_internal_$roomIdCounter"

        val resolvedTitle = customTitle.trim().ifBlank {
            videoMeta?.title ?: "${state.currentUserDisplayName}'s Hangout"
        }

        val newRoom = WachyRoom(
            internalId = internalId,
            roomCode = allocatedCode,
            title = resolvedTitle,
            roomType = roomType,
            videoSource = videoMeta,
            privacy = privacy,
            numericPassword = if (privacy == RoomPrivacyOption.PRIVATE) numericPassword else null,
            ownerId = state.currentUserId,
            ownerName = state.currentUserDisplayName,
            ownerUsername = state.currentUserUsername,
            participants = listOf(
                RoomParticipant(
                    userId = state.currentUserId,
                    displayName = state.currentUserDisplayName,
                    username = state.currentUserUsername,
                    isOwner = true,
                    isOnline = true
                )
            ),
            status = RoomStatus.ACTIVE,
            hasFriendInside = false,
            isTrending = false,
            category = if (roomType == RoomType.HANGOUT) "Hangout" else "All"
        )

        val initialGreeting = RoomChatMessage(
            id = "rc_${System.currentTimeMillis()}",
            senderId = "system",
            senderName = "Wachy",
            content = if (roomType == RoomType.WATCH_PARTY) {
                "Watch Party ready (${newRoom.roomCode}). Enjoy watching together!"
            } else {
                "Hangout Room ready (${newRoom.roomCode}). Mic starts muted."
            },
            timestampLabel = currentTimeLabel()
        )

        _uiState.update { current ->
            val updatedRooms = listOf(newRoom) + current.rooms
            current.copy(
                rooms = updatedRooms,
                activeRoomId = newRoom.internalId,
                partyRooms = projectFeedCards(
                    rooms = updatedRooms,
                    invitations = current.invitations,
                    joinRequests = current.joinRequests,
                    currentUserId = current.currentUserId
                ),
                roomChatMessagesByRoomId = current.roomChatMessagesByRoomId + (newRoom.internalId to listOf(initialGreeting)),
                toastMessage = "Created ${roomType.displayName} • Code ${newRoom.roomCode}"
            )
        }
        return Result.success(newRoom)
    }

    fun lookupRoomByCode(rawCode: String): RoomCodeLookupResult {
        val state = _uiState.value
        val normalized = roomCodeManager.normalizeCode(rawCode)
        if (normalized.isBlank()) {
            return RoomCodeLookupResult.NotFound(rawCode)
        }

        val matchingRoom = state.rooms.firstOrNull {
            roomCodeManager.normalizeCode(it.roomCode) == normalized
        }

        if (matchingRoom == null) {
            return if (roomCodeManager.isCodeInCooldown(normalized)) {
                RoomCodeLookupResult.Unavailable("This room has ended and its code is cooling down.")
            } else {
                RoomCodeLookupResult.NotFound(normalized)
            }
        }

        if (matchingRoom.status != RoomStatus.ACTIVE) {
            return RoomCodeLookupResult.Unavailable("This room is no longer active.")
        }

        if (matchingRoom.privacy == RoomPrivacyOption.PUBLIC) {
            return RoomCodeLookupResult.PublicOrAuthorized(matchingRoom)
        }

        // Private room authorization checks
        val userId = state.currentUserId
        val isOwnerOrMember = matchingRoom.ownerId == userId ||
            matchingRoom.participants.any { it.userId == userId }
        val hasInvite = state.invitations.any {
            it.roomId == matchingRoom.internalId &&
                it.targetUserId == userId &&
                it.status == InvitationStatus.PENDING
        }
        val isApproved = state.joinRequests.any {
            it.roomId == matchingRoom.internalId &&
                it.requesterId == userId &&
                it.status == JoinRequestStatus.APPROVED
        }

        if (isOwnerOrMember || hasInvite || isApproved) {
            return RoomCodeLookupResult.PublicOrAuthorized(matchingRoom)
        }

        val existingPending = state.joinRequests.firstOrNull {
            it.roomId == matchingRoom.internalId &&
                it.requesterId == userId &&
                it.status == JoinRequestStatus.PENDING
        }
        if (existingPending != null) {
            return RoomCodeLookupResult.AlreadyPending(matchingRoom.roomCode, existingPending)
        }

        // Do NOT expose private room details such as title, video, or member list
        return RoomCodeLookupResult.RequiresPassword(
            roomCode = matchingRoom.roomCode,
            hostDisplayName = matchingRoom.ownerName
        )
    }

    fun submitPrivateRoomPassword(rawCode: String, passwordInput: String): PrivatePasswordSubmitResult {
        val state = _uiState.value
        val pwValidation = NumericPasswordValidator.validate(passwordInput)
        if (pwValidation is NumericPasswordValidationResult.Invalid) {
            return PrivatePasswordSubmitResult.Error(pwValidation.errorMessage)
        }

        val normalized = roomCodeManager.normalizeCode(rawCode)
        val room = state.rooms.firstOrNull {
            it.status == RoomStatus.ACTIVE && roomCodeManager.normalizeCode(it.roomCode) == normalized
        } ?: return PrivatePasswordSubmitResult.Error("Room is unavailable or has ended.")

        if (room.numericPassword != passwordInput) {
            return PrivatePasswordSubmitResult.Error("Incorrect room password. Please try again.")
        }

        val existingPending = state.joinRequests.firstOrNull {
            it.roomId == room.internalId &&
                it.requesterId == state.currentUserId &&
                it.status == JoinRequestStatus.PENDING
        }
        if (existingPending != null) {
            return PrivatePasswordSubmitResult.AlreadyPending(existingPending)
        }

        requestCounter += 1
        val newRequest = PrivateJoinRequest(
            id = "req_$requestCounter",
            roomId = room.internalId,
            roomCode = room.roomCode,
            requesterId = state.currentUserId,
            requesterName = state.currentUserDisplayName,
            requesterUsername = state.currentUserUsername,
            status = JoinRequestStatus.PENDING
        )

        _uiState.update { current ->
            val updatedRequests = current.joinRequests + newRequest
            current.copy(
                joinRequests = updatedRequests,
                ownerNotifications = (listOf(
                    "Join request from @${state.currentUserUsername} for ${room.roomCode}"
                ) + current.ownerNotifications).take(MAX_OWNER_NOTIFICATIONS),
                toastMessage = "Password verified. Join request sent to room owner."
            )
        }
        return PrivatePasswordSubmitResult.RequestSubmitted(newRequest)
    }

    fun approveJoinRequest(requestId: String, actorUserId: String = _uiState.value.currentUserId) {
        val state = _uiState.value
        val req = state.joinRequests.firstOrNull { it.id == requestId && it.status == JoinRequestStatus.PENDING } ?: return
        val room = state.getRoomById(req.roomId) ?: return
        if (!room.canApproveJoinRequests(actorUserId)) {
            triggerToast("You do not have permission to approve requests.")
            return
        }

        _uiState.update { current ->
            val updatedRequests = current.joinRequests.map {
                if (it.id == requestId) it.copy(status = JoinRequestStatus.APPROVED, updatedAtMs = System.currentTimeMillis())
                else it
            }
            val alreadyParticipant = room.participants.any { it.userId == req.requesterId }
            val updatedRooms = current.rooms.map { r ->
                if (r.internalId != room.internalId) r
                else if (r.participants.any { it.userId == req.requesterId } || r.participants.size >= MAX_ROOM_PARTICIPANTS) r
                else r.copy(
                    participants = r.participants + RoomParticipant(
                        userId = req.requesterId,
                        displayName = req.requesterName,
                        username = req.requesterUsername,
                        isOwner = false,
                        isOnline = true
                    )
                )
            }
            val updatedChatMap = if (!alreadyParticipant) {
                appendSystemMessage(
                    existingMap = current.roomChatMessagesByRoomId,
                    roomId = room.internalId,
                    content = "${req.requesterName} joined the room"
                )
            } else current.roomChatMessagesByRoomId
            current.copy(
                rooms = updatedRooms,
                joinRequests = updatedRequests,
                roomChatMessagesByRoomId = updatedChatMap,
                partyRooms = projectFeedCards(
                    rooms = updatedRooms,
                    invitations = current.invitations,
                    joinRequests = updatedRequests,
                    currentUserId = current.currentUserId
                ),
                toastMessage = "Approved ${req.requesterName} for room ${room.roomCode}"
            )
        }
    }

    fun rejectJoinRequest(requestId: String, actorUserId: String = _uiState.value.currentUserId) {
        val state = _uiState.value
        val req = state.joinRequests.firstOrNull { it.id == requestId && it.status == JoinRequestStatus.PENDING } ?: return
        val room = state.getRoomById(req.roomId) ?: return
        if (!room.canApproveJoinRequests(actorUserId)) {
            triggerToast("You do not have permission to reject requests.")
            return
        }

        _uiState.update { current ->
            val updatedRequests = current.joinRequests.map {
                if (it.id == requestId) it.copy(status = JoinRequestStatus.REJECTED, updatedAtMs = System.currentTimeMillis())
                else it
            }
            current.copy(
                joinRequests = updatedRequests,
                toastMessage = "Rejected join request from ${req.requesterName}"
            )
        }
    }

    fun simulateIncomingJoinRequestForRoom(roomId: String) {
        val state = _uiState.value
        val room = state.getRoomById(roomId) ?: return
        val peer = peerDirectory.firstOrNull { p ->
            room.participants.none { it.userId == p.userId } &&
                state.joinRequests.none { it.roomId == roomId && it.requesterId == p.userId && it.status == JoinRequestStatus.PENDING }
        } ?: peerDirectory.first()

        val alreadyPending = state.joinRequests.any {
            it.roomId == roomId && it.requesterId == peer.userId && it.status == JoinRequestStatus.PENDING
        }
        if (alreadyPending) {
            triggerToast("${peer.displayName} already has a pending request.")
            return
        }

        requestCounter += 1
        val newReq = PrivateJoinRequest(
            id = "req_$requestCounter",
            roomId = room.internalId,
            roomCode = room.roomCode,
            requesterId = peer.userId,
            requesterName = peer.displayName,
            requesterUsername = peer.username,
            status = JoinRequestStatus.PENDING
        )
        _uiState.update { current ->
            current.copy(
                joinRequests = listOf(newReq) + current.joinRequests,
                toastMessage = "${peer.displayName} (@${peer.username}) requested to join ${room.roomCode}"
            )
        }
    }

    fun sendRoomInvitation(
        roomId: String,
        targetPeer: PreviewPeerOption,
        actorUserId: String = _uiState.value.currentUserId
    ) {
        val state = _uiState.value
        val room = state.getRoomById(roomId) ?: return
        if (!room.canInviteUsers(actorUserId)) {
            triggerToast("You do not have permission to invite users.")
            return
        }
        val alreadyPending = state.invitations.any {
            it.roomId == roomId && it.targetUserId == targetPeer.userId && it.status == InvitationStatus.PENDING
        }
        if (alreadyPending) {
            triggerToast("${targetPeer.displayName} is already invited.")
            return
        }

        inviteCounter += 1
        val invitation = RoomInvitation(
            id = "inv_$inviteCounter",
            roomId = room.internalId,
            roomCode = room.roomCode,
            roomTitle = room.title,
            roomType = room.roomType,
            hostName = room.ownerName,
            targetUserId = targetPeer.userId,
            targetUsername = targetPeer.username,
            invitedByUserId = actorUserId,
            status = InvitationStatus.PENDING
        )

        _uiState.update { current ->
            val updatedInvites = listOf(invitation) + current.invitations
            current.copy(
                invitations = updatedInvites,
                partyRooms = projectFeedCards(
                    rooms = current.rooms,
                    invitations = updatedInvites,
                    joinRequests = current.joinRequests,
                    currentUserId = current.currentUserId
                ),
                toastMessage = "Invited @${targetPeer.username} to ${room.roomCode}"
            )
        }
    }

    fun revokeRoomInvitation(invitationId: String, actorUserId: String = _uiState.value.currentUserId) {
        val state = _uiState.value
        val invite = state.invitations.firstOrNull { it.id == invitationId && it.status == InvitationStatus.PENDING } ?: return
        val room = state.getRoomById(invite.roomId) ?: return
        if (!room.canInviteUsers(actorUserId)) {
            triggerToast("You do not have permission to revoke invitations.")
            return
        }
        _uiState.update { current ->
            val updatedInvites = current.invitations.map {
                if (it.id == invitationId) it.copy(status = InvitationStatus.REVOKED) else it
            }
            current.copy(
                invitations = updatedInvites,
                partyRooms = projectFeedCards(
                    rooms = current.rooms,
                    invitations = updatedInvites,
                    joinRequests = current.joinRequests,
                    currentUserId = current.currentUserId
                ),
                toastMessage = "Revoked invitation for @${invite.targetUsername}"
            )
        }
    }

    fun acceptInvitationAndEnter(invitationId: String): WachyRoom? {
        val state = _uiState.value
        val invite = state.invitations.firstOrNull {
            it.id == invitationId && it.status == InvitationStatus.PENDING
        } ?: return null
        val room = state.getRoomById(invite.roomId) ?: return null

        _uiState.update { current ->
            val updatedInvites = current.invitations.map {
                if (it.id == invitationId) it.copy(status = InvitationStatus.ACCEPTED) else it
            }
            val alreadyIn = room.participants.any { it.userId == current.currentUserId }
            val updatedRooms = addCurrentUserParticipant(current.rooms, room.internalId, current)
            val updatedChatMap = if (!alreadyIn) {
                appendSystemMessage(
                    existingMap = current.roomChatMessagesByRoomId,
                    roomId = room.internalId,
                    content = "${current.currentUserDisplayName} joined the room"
                )
            } else current.roomChatMessagesByRoomId
            current.copy(
                rooms = updatedRooms,
                invitations = updatedInvites,
                activeRoomId = room.internalId,
                roomChatMessagesByRoomId = updatedChatMap,
                partyRooms = projectFeedCards(
                    rooms = updatedRooms,
                    invitations = updatedInvites,
                    joinRequests = current.joinRequests,
                    currentUserId = current.currentUserId
                ),
                toastMessage = "Joined ${room.title}"
            )
        }
        return _uiState.value.getRoomById(room.internalId)
    }

    fun declineInvitation(invitationId: String) {
        _uiState.update { current ->
            val updatedInvites = current.invitations.map {
                if (it.id == invitationId && it.status == InvitationStatus.PENDING) {
                    it.copy(status = InvitationStatus.DECLINED)
                } else it
            }
            current.copy(
                invitations = updatedInvites,
                partyRooms = projectFeedCards(
                    rooms = current.rooms,
                    invitations = updatedInvites,
                    joinRequests = current.joinRequests,
                    currentUserId = current.currentUserId
                ),
                toastMessage = "Invitation declined"
            )
        }
    }

    fun enterRoomById(roomId: String): WachyRoom? {
        val state = _uiState.value
        val room = state.getRoomById(roomId) ?: return null

        // If user entered via a pending invitation card, consume invitation cleanly
        val pendingInvite = state.invitations.firstOrNull {
            it.roomId == room.internalId &&
                it.targetUserId == state.currentUserId &&
                it.status == InvitationStatus.PENDING
        }
        if (pendingInvite != null) {
            return acceptInvitationAndEnter(pendingInvite.id)
        }

        _uiState.update { current ->
            val alreadyIn = room.participants.any { it.userId == current.currentUserId }
            val updatedRooms = addCurrentUserParticipant(current.rooms, room.internalId, current)
            val updatedChatMap = if (!alreadyIn) {
                appendSystemMessage(
                    existingMap = current.roomChatMessagesByRoomId,
                    roomId = room.internalId,
                    content = "${current.currentUserDisplayName} joined the room"
                )
            } else current.roomChatMessagesByRoomId
            current.copy(
                rooms = updatedRooms,
                activeRoomId = room.internalId,
                roomChatMessagesByRoomId = updatedChatMap,
                partyRooms = projectFeedCards(
                    rooms = updatedRooms,
                    invitations = current.invitations,
                    joinRequests = current.joinRequests,
                    currentUserId = current.currentUserId
                ),
                toastMessage = if (room.roomType == RoomType.HANGOUT) {
                    "Entered ${room.title} (Mic Muted)"
                } else {
                    "Entered ${room.title}"
                }
            )
        }
        return _uiState.value.getRoomById(roomId)
    }

    /**
     * Updates the video link inside an active Watch Party room.
     * Hangout rooms NEVER allow adding or playing videos directly; owner must convert via Room Settings.
     */
    fun updateWatchPartyVideoSource(
        roomId: String,
        rawVideoUrl: String,
        actorUserId: String = _uiState.value.currentUserId
    ): Result<WachyRoom> {
        val state = _uiState.value
        val room = state.getRoomById(roomId)
            ?: return Result.failure(IllegalStateException("Room is no longer active."))
        if (room.roomType != RoomType.WATCH_PARTY) {
            return Result.failure(
                IllegalStateException("Videos cannot be played inside a Hangout Room. Owner can switch room type in Settings.")
            )
        }
        if (!room.canManageVideo(actorUserId)) {
            return Result.failure(IllegalStateException("Only the owner or an authorized admin can change the video."))
        }
        val validation = VideoLinkValidator.validate(rawVideoUrl)
        if (validation !is VideoLinkValidationResult.Valid) {
            val msg = (validation as? VideoLinkValidationResult.Invalid)?.errorMessage
                ?: "Paste a supported video link."
            return Result.failure(IllegalArgumentException(msg))
        }

        val updatedRoom = room.copy(videoSource = validation.metadata)
        _uiState.update { current ->
            val updatedRooms = current.rooms.map { if (it.internalId == roomId) updatedRoom else it }
            current.copy(
                rooms = updatedRooms,
                partyRooms = projectFeedCards(
                    rooms = updatedRooms,
                    invitations = current.invitations,
                    joinRequests = current.joinRequests,
                    currentUserId = current.currentUserId
                ),
                roomChatMessagesByRoomId = appendSystemMessage(
                    existingMap = current.roomChatMessagesByRoomId,
                    roomId = roomId,
                    content = "Video updated to ${validation.metadata.title} (${validation.metadata.platform.displayName})"
                ),
                toastMessage = "Video updated (${updatedRoom.roomCode})"
            )
        }
        return Result.success(updatedRoom)
    }

    /**
     * Owner-only, atomic, race-guarded room type conversion between Hangout and Watch Party.
     * Preserves internalId, roomCode, title, participants, privacy, password, admins/permissions, and chat history.
     */
    fun convertRoomType(
        roomId: String,
        targetRoomType: RoomType,
        rawVideoUrl: String = "",
        actorUserId: String = _uiState.value.currentUserId
    ): Result<WachyRoom> {
        synchronized(conversionLock) {
            val state = _uiState.value
            if (state.isConvertingRoomType) {
                return Result.failure(IllegalStateException("Room conversion already in progress."))
            }
            val room = state.getRoomById(roomId)
                ?: return Result.failure(IllegalStateException("Room is no longer active."))
            if (!room.isOwner(actorUserId)) {
                return Result.failure(IllegalStateException("Only the room owner can change the room type."))
            }
            if (room.roomType == targetRoomType) {
                return Result.success(room)
            }

            _uiState.update { it.copy(isConvertingRoomType = true) }
            return try {
                val updatedRoom = when (targetRoomType) {
                    RoomType.WATCH_PARTY -> {
                        val candidateUrl = rawVideoUrl.trim().ifEmpty { room.videoSource?.rawUrl.orEmpty() }
                        when (val validation = VideoLinkValidator.validate(candidateUrl)) {
                            is VideoLinkValidationResult.Valid -> {
                                room.copy(
                                    roomType = RoomType.WATCH_PARTY,
                                    videoSource = validation.metadata,
                                    category = if (room.category == "Hangout") "Watch Party" else room.category
                                )
                            }
                            is VideoLinkValidationResult.Empty -> {
                                _uiState.update { it.copy(isConvertingRoomType = false) }
                                return Result.failure(
                                    IllegalArgumentException("A valid video source is required before switching to a Watch Party.")
                                )
                            }
                            is VideoLinkValidationResult.Invalid -> {
                                _uiState.update { it.copy(isConvertingRoomType = false) }
                                return Result.failure(IllegalArgumentException(validation.errorMessage))
                            }
                        }
                    }
                    RoomType.HANGOUT -> {
                        // Release video source cleanly while preserving room session, members, privacy, and chat
                        room.copy(
                            roomType = RoomType.HANGOUT,
                            videoSource = null,
                            category = if (room.category == "Watch Party") "Hangout" else room.category
                        )
                    }
                }

                val notice = if (targetRoomType == RoomType.WATCH_PARTY) {
                    "Room changed to Watch Party: ${updatedRoom.videoSource?.title ?: "Video"} · Mic disabled"
                } else {
                    "Room changed to Hangout Room · Video stopped & mic enabled"
                }

                _uiState.update { current ->
                    val updatedRooms = current.rooms.map { if (it.internalId == roomId) updatedRoom else it }
                    current.copy(
                        rooms = updatedRooms,
                        isConvertingRoomType = false,
                        partyRooms = projectFeedCards(
                            rooms = updatedRooms,
                            invitations = current.invitations,
                            joinRequests = current.joinRequests,
                            currentUserId = current.currentUserId
                        ),
                        roomChatMessagesByRoomId = appendSystemMessage(
                            existingMap = current.roomChatMessagesByRoomId,
                            roomId = roomId,
                            content = notice
                        ),
                        toastMessage = if (targetRoomType == RoomType.WATCH_PARTY) {
                            "Switched to Watch Party (${updatedRoom.roomCode})"
                        } else {
                            "Switched to Hangout Room (${updatedRoom.roomCode})"
                        }
                    )
                }
                Result.success(updatedRoom)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isConvertingRoomType = false) }
                Result.failure(t)
            }
        }
    }

    fun updateRoomPrivacy(
        roomId: String,
        privacy: RoomPrivacyOption,
        numericPassword: String = "",
        actorUserId: String = _uiState.value.currentUserId
    ): Result<WachyRoom> {
        val room = _uiState.value.getRoomById(roomId)
            ?: return Result.failure(IllegalStateException("Room is no longer active."))
        if (!room.isOwner(actorUserId)) {
            return Result.failure(IllegalStateException("Only the room owner can change room privacy."))
        }
        if (privacy == RoomPrivacyOption.PRIVATE) {
            val pwResult = NumericPasswordValidator.validate(numericPassword)
            if (pwResult is NumericPasswordValidationResult.Invalid) {
                return Result.failure(IllegalArgumentException(pwResult.errorMessage))
            }
        }
        val updatedRoom = room.copy(
            privacy = privacy,
            numericPassword = if (privacy == RoomPrivacyOption.PRIVATE) numericPassword else null
        )
        _uiState.update { current ->
            val updatedRooms = current.rooms.map { if (it.internalId == roomId) updatedRoom else it }
            current.copy(
                rooms = updatedRooms,
                partyRooms = projectFeedCards(
                    rooms = updatedRooms,
                    invitations = current.invitations,
                    joinRequests = current.joinRequests,
                    currentUserId = current.currentUserId
                ),
                toastMessage = "Room privacy set to ${privacy.displayName}"
            )
        }
        return Result.success(updatedRoom)
    }

    fun updateWatchPartySettings(
        roomId: String,
        allowHostOnlyPlayback: Boolean? = null,
        allowVideoQueue: Boolean? = null,
        actorUserId: String = _uiState.value.currentUserId
    ) {
        val room = _uiState.value.getRoomById(roomId) ?: return
        if (!room.isOwner(actorUserId) || room.roomType != RoomType.WATCH_PARTY) return
        _uiState.update { current ->
            val updatedRooms = current.rooms.map { r ->
                if (r.internalId != roomId) r
                else r.copy(
                    allowHostOnlyPlayback = allowHostOnlyPlayback ?: r.allowHostOnlyPlayback,
                    allowVideoQueue = allowVideoQueue ?: r.allowVideoQueue
                )
            }
            current.copy(rooms = updatedRooms)
        }
    }

    fun updateHangoutSettings(
        roomId: String,
        allowParticipantMic: Boolean? = null,
        isVoiceEnabled: Boolean? = null,
        actorUserId: String = _uiState.value.currentUserId
    ) {
        val room = _uiState.value.getRoomById(roomId) ?: return
        if (!room.isOwner(actorUserId) || room.roomType != RoomType.HANGOUT) return
        _uiState.update { current ->
            val updatedRooms = current.rooms.map { r ->
                if (r.internalId != roomId) r
                else r.copy(
                    allowParticipantMic = allowParticipantMic ?: r.allowParticipantMic,
                    isVoiceEnabled = isVoiceEnabled ?: r.isVoiceEnabled
                )
            }
            current.copy(rooms = updatedRooms)
        }
    }

    fun updateGroupChatSetting(
        roomId: String,
        allowGroupChat: Boolean,
        actorUserId: String = _uiState.value.currentUserId
    ) {
        val room = _uiState.value.getRoomById(roomId) ?: return
        if (!room.isOwner(actorUserId)) return
        _uiState.update { current ->
            val updatedRooms = current.rooms.map { r ->
                if (r.internalId != roomId) r else r.copy(allowGroupChat = allowGroupChat)
            }
            current.copy(
                rooms = updatedRooms,
                toastMessage = if (allowGroupChat) "Everyone can chat in room" else "Group chat limited to Host & Admins"
            )
        }
    }

    fun assignAdminPermissions(
        roomId: String,
        targetPeer: PreviewPeerOption,
        permissions: RoomPermissionSet,
        actorUserId: String = _uiState.value.currentUserId
    ) {
        val room = _uiState.value.getRoomById(roomId) ?: return
        if (!room.isOwner(actorUserId)) {
            triggerToast("Only the room owner can manage admin permissions.")
            return
        }
        if (targetPeer.userId == room.ownerId) return

        _uiState.update { current ->
            val updatedRooms = current.rooms.map { r ->
                if (r.internalId != roomId) r
                else {
                    val filtered = r.admins.filterNot { it.userId == targetPeer.userId }
                    val nextAdmins = if (permissions.hasAnyPermission) {
                        filtered + RoomAdminAssignment(
                            userId = targetPeer.userId,
                            displayName = targetPeer.displayName,
                            username = targetPeer.username,
                            permissions = permissions,
                            assignedByOwnerId = actorUserId
                        )
                    } else filtered
                    r.copy(admins = nextAdmins)
                }
            }
            current.copy(
                rooms = updatedRooms,
                toastMessage = if (permissions.hasAnyPermission) {
                    "Updated admin permissions for ${targetPeer.displayName}"
                } else {
                    "Removed admin role for ${targetPeer.displayName}"
                }
            )
        }
    }

    fun sendRoomChatMessage(roomId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val state = _uiState.value
        val room = state.getRoomById(roomId)
        if (room != null && !room.canSendGroupChat(state.currentUserId)) {
            triggerToast("Group chat is currently restricted to Host & Admins.")
            return
        }
        val newMsg = RoomChatMessage(
            id = "rc_${System.currentTimeMillis()}_${trimmed.hashCode()}",
            senderId = state.currentUserId,
            senderName = state.currentUserDisplayName,
            content = trimmed,
            timestampLabel = currentTimeLabel(),
            isSelf = true
        )
        appendRoomChatMessage(roomId, room, newMsg)
    }

    fun sendRoomChatImageMessage(roomId: String, imageUri: String, caption: String = "") {
        val trimmedCaption = caption.trim()
        if (imageUri.isBlank()) return
        val state = _uiState.value
        val room = state.getRoomById(roomId)
        if (room != null && !room.canSendGroupChat(state.currentUserId)) {
            triggerToast("Group chat is currently restricted to Host & Admins.")
            return
        }
        val newMsg = RoomChatMessage(
            id = "rc_img_${System.currentTimeMillis()}_${imageUri.hashCode()}",
            senderId = state.currentUserId,
            senderName = state.currentUserDisplayName,
            content = trimmedCaption,
            timestampLabel = currentTimeLabel(),
            isSelf = true,
            imageUri = imageUri
        )
        appendRoomChatMessage(roomId, room, newMsg)
    }

    private fun appendRoomChatMessage(roomId: String, room: WachyRoom?, newMsg: RoomChatMessage) {
        _uiState.update { current ->
            val existing = current.roomChatMessagesByRoomId[roomId].orEmpty()
            val activePeer = room?.participants?.firstOrNull {
                it.userId != current.currentUserId && it.userId != "system"
            }
            val updatedRecentPeople = if (room != null && activePeer != null) {
                RecentPeopleHistoryHelper.upsert(
                    existing = current.recentPeople,
                    incoming = RecentPersonInteraction(
                        userId = activePeer.userId,
                        displayName = activePeer.displayName,
                        username = activePeer.username,
                        lastInteractionText = "Chatted in ${room.title}",
                        lastRoomCode = room.roomCode,
                        lastInteractedAtMs = System.currentTimeMillis()
                    ),
                    currentUserId = current.currentUserId
                )
            } else {
                current.recentPeople
            }
            current.copy(
                roomChatMessagesByRoomId = current.roomChatMessagesByRoomId + (
                    roomId to (existing + newMsg).takeLast(MAX_ROOM_CHAT_MESSAGES)
                ),
                recentPeople = updatedRecentPeople
            )
        }
    }

    /**
     * Records an explicit random-room interaction (chat, wave, etc.).
     * Merely entering a room never calls this method.
     */
    fun recordRandomRoomInteraction(
        roomId: String,
        participant: RoomParticipant,
        actionLabel: String
    ) {
        val state = _uiState.value
        val room = state.getRoomById(roomId) ?: return
        val interaction = RecentPersonInteraction(
            userId = participant.userId,
            displayName = participant.displayName,
            username = participant.username,
            lastInteractionText = actionLabel,
            lastRoomCode = room.roomCode,
            lastInteractedAtMs = System.currentTimeMillis()
        )
        _uiState.update { current ->
            current.copy(
                recentPeople = RecentPeopleHistoryHelper.upsert(
                    existing = current.recentPeople,
                    incoming = interaction,
                    currentUserId = current.currentUserId
                )
            )
        }
    }

    fun getRecentPersonById(userId: String): RecentPersonInteraction? {
        return _uiState.value.recentPeople.firstOrNull { it.userId == userId }
    }

    fun removeRecentPerson(userId: String) {
        _uiState.update { current ->
            val target = current.recentPeople.firstOrNull { it.userId == userId } ?: return@update current
            current.copy(
                recentPeople = current.recentPeople.filterNot { it.userId == userId },
                toastMessage = "Removed ${target.displayName} from Recent People"
            )
        }
    }

    fun clearRecentPeople() {
        _uiState.update {
            it.copy(
                recentPeople = emptyList(),
                toastMessage = "Cleared recent people history"
            )
        }
    }

    fun leaveActiveRoom() {
        _uiState.update { current ->
            // Ownership NEVER auto-transfers when owner leaves; room remains active under ownerId.
            current.copy(
                activeRoomId = null,
                toastMessage = "Left room"
            )
        }
    }

    fun destroyRoom(roomId: String, actorUserId: String = _uiState.value.currentUserId): Boolean {
        val state = _uiState.value
        val room = state.getRoomById(roomId) ?: return false
        if (!room.isOwner(actorUserId)) {
            triggerToast("Only the room owner can destroy this room.")
            return false
        }

        roomCodeManager.releaseCodeOnDestroy(room.roomCode)

        _uiState.update { current ->
            val updatedRooms = current.rooms.map {
                if (it.internalId == roomId) it.copy(status = RoomStatus.DESTROYED) else it
            }
            val updatedInvites = current.invitations.map {
                if (it.roomId == roomId && it.status == InvitationStatus.PENDING) {
                    it.copy(status = InvitationStatus.EXPIRED)
                } else it
            }
            val updatedRequests = current.joinRequests.map {
                if (it.roomId == roomId && it.status == JoinRequestStatus.PENDING) {
                    it.copy(status = JoinRequestStatus.EXPIRED, updatedAtMs = System.currentTimeMillis())
                } else it
            }
            current.copy(
                rooms = updatedRooms,
                invitations = updatedInvites,
                joinRequests = updatedRequests,
                activeRoomId = if (current.activeRoomId == roomId) null else current.activeRoomId,
                partyRooms = projectFeedCards(
                    rooms = updatedRooms,
                    invitations = updatedInvites,
                    joinRequests = updatedRequests,
                    currentUserId = current.currentUserId
                ),
                toastMessage = "Room ${room.roomCode} destroyed • Code moved to cooldown"
            )
        }
        return true
    }

    private fun addCurrentUserParticipant(
        rooms: List<WachyRoom>,
        roomId: String,
        state: HomeUiState
    ): List<WachyRoom> {
        return rooms.map { r ->
            if (r.internalId != roomId) r
            else if (r.participants.any { it.userId == state.currentUserId } || r.participants.size >= MAX_ROOM_PARTICIPANTS) r
            else r.copy(
                participants = r.participants + RoomParticipant(
                    userId = state.currentUserId,
                    displayName = state.currentUserDisplayName,
                    username = state.currentUserUsername,
                    isOwner = r.ownerId == state.currentUserId,
                    isOnline = true
                )
            )
        }
    }

    /**
     * Re-projects the active Home feed cards without wiping existing rooms or state.
     * In production, this hook will fetch the latest live room list from the backend.
     */
    fun refreshHomeFeed() {
        _uiState.update { current ->
            current.copy(
                partyRooms = projectFeedCards(
                    rooms = current.rooms,
                    invitations = current.invitations,
                    joinRequests = current.joinRequests,
                    currentUserId = current.currentUserId
                )
            )
        }
    }

    private fun projectFeedCards(
        rooms: List<WachyRoom>,
        invitations: List<RoomInvitation>,
        joinRequests: List<PrivateJoinRequest>,
        currentUserId: String
    ): List<WatchPartyCardData> {
        return rooms.filter { it.status == RoomStatus.ACTIVE }.mapNotNull { room ->
            val pendingInvite = invitations.firstOrNull {
                it.roomId == room.internalId &&
                    it.targetUserId == currentUserId &&
                    it.status == InvitationStatus.PENDING
            }
            val isApprovedPrivate = joinRequests.any {
                it.roomId == room.internalId &&
                    it.requesterId == currentUserId &&
                    it.status == JoinRequestStatus.APPROVED
            }
            val isOwnerOrMember = room.ownerId == currentUserId ||
                room.participants.any { it.userId == currentUserId }

            // Strict Private Visibility Enforcement:
            // Private rooms MUST NOT appear in Discover feeds for unauthorized users.
            if (room.privacy == RoomPrivacyOption.PRIVATE &&
                pendingInvite == null &&
                !isApprovedPrivate &&
                !isOwnerOrMember
            ) {
                return@mapNotNull null
            }

            val cardPrivacy = when (room.privacy) {
                RoomPrivacyOption.PUBLIC -> RoomPrivacy.PUBLIC
                RoomPrivacyOption.PRIVATE -> RoomPrivacy.PRIVATE
            }

            WatchPartyCardData(
                id = room.internalId,
                roomCode = room.roomCode,
                title = room.title,
                videoTitle = room.videoSource?.title ?: "${room.title} (Hangout)",
                hostName = room.ownerName,
                isHostOnline = true,
                currentParticipants = room.participants.size.coerceAtLeast(1),
                maxParticipants = 50,
                privacy = cardPrivacy,
                roomType = room.roomType,
                source = room.videoSource?.platform?.displayName ?: "Hangout",
                category = room.category,
                isLive = true,
                thumbnailResId = thumbnailForRoom(room.internalId),
                isInvited = pendingInvite != null || isApprovedPrivate,
                hasFriendInside = room.hasFriendInside,
                isTrending = room.isTrending,
                invitationId = pendingInvite?.id,
                isApprovedPrivate = isApprovedPrivate
            )
        }
    }

    private fun thumbnailForRoom(roomId: String): Int? = when (roomId) {
        "room_interstellar" -> R.drawable.thumb_interstellar
        "room_stranger_things" -> R.drawable.thumb_stranger_things
        "room_cyberpunk" -> R.drawable.thumb_cyberpunk
        "room_lofi" -> R.drawable.thumb_lofi
        "room_dune" -> R.drawable.thumb_dune
        else -> null
    }

    private fun appendSystemMessage(
        existingMap: Map<String, List<RoomChatMessage>>,
        roomId: String,
        content: String
    ): Map<String, List<RoomChatMessage>> {
        val currentList = existingMap[roomId].orEmpty()
        val note = RoomChatMessage(
            id = "rc_${System.currentTimeMillis()}_${content.hashCode()}",
            senderId = "system",
            senderName = "Wachy",
            content = content,
            timestampLabel = currentTimeLabel()
        )
        return existingMap + (roomId to (currentList + note).takeLast(MAX_ROOM_CHAT_MESSAGES))
    }

    private fun createInitialRoomChats(rooms: List<WachyRoom>): Map<String, List<RoomChatMessage>> {
        return rooms.associate { room ->
            val owner = room.ownerName
            val peer = room.participants.firstOrNull { !it.isOwner }
            val messages = buildList {
                if (peer != null) {
                    add(
                        RoomChatMessage(
                            id = "init_join_${room.internalId}_${peer.userId}",
                            senderId = "system",
                            senderName = "Wachy",
                            content = "${peer.displayName} joined the room",
                            timestampLabel = "2m ago"
                        )
                    )
                }
                add(
                    RoomChatMessage(
                        id = "init_msg_${room.internalId}_1",
                        senderId = room.ownerId,
                        senderName = owner,
                        content = if (room.roomType == RoomType.WATCH_PARTY) {
                            "Grab snacks, starting right now!"
                        } else {
                            "Welcome in! Hop on voice or drop a message."
                        },
                        timestampLabel = "1m ago",
                        isSelf = false
                    )
                )
                if (peer != null) {
                    add(
                        RoomChatMessage(
                            id = "init_msg_${room.internalId}_2",
                            senderId = peer.userId,
                            senderName = peer.displayName,
                            content = if (room.roomType == RoomType.WATCH_PARTY) {
                                "Audio and video sync look super crisp."
                            } else {
                                "Hey everyone, just got here!"
                            },
                            timestampLabel = "Just now",
                            isSelf = false
                        )
                    )
                }
            }
            room.internalId to messages
        }
    }

    private fun currentTimeLabel(): String {
        return SimpleDateFormat("h:mm a", Locale.US).format(Date())
    }

    private fun createInitialWachyRooms(): List<WachyRoom> {
        return listOf(
            WachyRoom(
                internalId = "room_interstellar",
                roomCode = "W0001",
                title = "Interstellar 4K Party",
                roomType = RoomType.WATCH_PARTY,
                videoSource = VideoSourceMetadata(
                    rawUrl = "https://www.youtube.com/watch?v=zSWdZVtXT7E",
                    normalizedUrl = "https://www.youtube.com/watch?v=zSWdZVtXT7E",
                    platform = VideoSourcePlatform.YOUTUBE,
                    title = "Interstellar (2014) • 4K HDR"
                ),
                privacy = RoomPrivacyOption.PUBLIC,
                ownerId = "user_aryan",
                ownerName = "Aryan",
                ownerUsername = "aryan_k",
                participants = List(13) { idx ->
                    RoomParticipant("p_int_$idx", if (idx == 0) "Aryan" else "Viewer $idx", "user_$idx", isOwner = idx == 0)
                },
                hasFriendInside = true,
                isTrending = true,
                category = "Trending"
            ),
            WachyRoom(
                internalId = "room_cyberpunk",
                roomCode = "W0004",
                title = "Cyberpunk Hangout Lounge",
                roomType = RoomType.HANGOUT,
                videoSource = null,
                privacy = RoomPrivacyOption.PUBLIC,
                ownerId = "user_kenji",
                ownerName = "Kenji",
                ownerUsername = "kenji_s",
                participants = List(22) { idx ->
                    RoomParticipant("p_cyb_$idx", if (idx == 0) "Kenji" else "Member $idx", "member_$idx", isOwner = idx == 0)
                },
                hasFriendInside = true,
                isTrending = true,
                category = "Hangout"
            ),
            WachyRoom(
                internalId = "room_dune",
                roomCode = "W0008",
                title = "Dune: Part Two Watch Along",
                roomType = RoomType.WATCH_PARTY,
                videoSource = VideoSourceMetadata(
                    rawUrl = "https://www.twitch.tv/wachy_cinema",
                    normalizedUrl = "https://www.twitch.tv/wachy_cinema",
                    platform = VideoSourcePlatform.TWITCH,
                    title = "Dune: Part Two • IMAX 4K"
                ),
                privacy = RoomPrivacyOption.PUBLIC,
                ownerId = "user_maya",
                ownerName = "Maya Chen",
                ownerUsername = "maya_chen",
                participants = List(27) { idx ->
                    RoomParticipant("p_dune_$idx", if (idx == 0) "Maya Chen" else "Guest $idx", "guest_$idx", isOwner = idx == 0)
                },
                hasFriendInside = true,
                isTrending = true,
                category = "Friends"
            ),
            // Invited Private Room (only visible in Invited, NEVER in Discover)
            WachyRoom(
                internalId = "room_lofi",
                roomCode = "W0010",
                title = "Late Night Study & Chill",
                roomType = RoomType.WATCH_PARTY,
                videoSource = VideoSourceMetadata(
                    rawUrl = "https://www.youtube.com/watch?v=jfKfPfyJRdk",
                    normalizedUrl = "https://www.youtube.com/watch?v=jfKfPfyJRdk",
                    platform = VideoSourcePlatform.YOUTUBE,
                    title = "Lofi Girl - beats to relax/study to"
                ),
                privacy = RoomPrivacyOption.PRIVATE,
                numericPassword = "2468",
                ownerId = "user_elena",
                ownerName = "Elena",
                ownerUsername = "elena_r",
                participants = listOf(
                    RoomParticipant("user_elena", "Elena", "elena_r", isOwner = true),
                    RoomParticipant("user_sneha", "Sneha", "sneha_r", isOwner = false)
                ),
                hasFriendInside = true,
                isTrending = false,
                category = "Invited"
            ),
            // Unlisted Private Room for Code Lookup + Password + Approval (W0014, password 1234)
            WachyRoom(
                internalId = "room_private_demo",
                roomCode = "W0014",
                title = "Directors Cut Screening",
                roomType = RoomType.WATCH_PARTY,
                videoSource = VideoSourceMetadata(
                    rawUrl = "https://vimeo.com/76979871",
                    normalizedUrl = "https://vimeo.com/76979871",
                    platform = VideoSourcePlatform.VIMEO,
                    title = "Indie Short Film Premiere"
                ),
                privacy = RoomPrivacyOption.PRIVATE,
                numericPassword = "1234",
                ownerId = "user_david",
                ownerName = "David",
                ownerUsername = "david_w",
                admins = listOf(
                    RoomAdminAssignment(
                        userId = "user_sneha",
                        displayName = "Sneha",
                        username = "sneha_r",
                        permissions = RoomPermissionSet(canApproveJoinRequests = true),
                        assignedByOwnerId = "user_david"
                    )
                ),
                participants = listOf(
                    RoomParticipant("user_david", "David", "david_w", isOwner = true),
                    RoomParticipant("user_sneha", "Sneha", "sneha_r", isOwner = false)
                ),
                hasFriendInside = false,
                isTrending = false,
                category = "Private"
            )
        )
    }

    private fun createInitialInvitations(): List<RoomInvitation> {
        return listOf(
            RoomInvitation(
                id = "inv_initial_lofi",
                roomId = "room_lofi",
                roomCode = "W0010",
                roomTitle = "Late Night Study & Chill",
                roomType = RoomType.WATCH_PARTY,
                hostName = "Elena",
                targetUserId = "current_user",
                targetUsername = "alex_wachy",
                invitedByUserId = "user_elena",
                status = InvitationStatus.PENDING
            )
        )
    }

    private fun createInitialWatchedHistory(): List<WatchedHistoryItem> {
        return listOf(
            WatchedHistoryItem("hist_1", "Oppenheimer", "Watched 1h 42m", "Yesterday", 0.72f, "Alex"),
            WatchedHistoryItem("hist_2", "Arcane: League of Legends", "Season 1 Ep 6", "3 days ago", 0.95f, "Sam"),
            WatchedHistoryItem("hist_3", "Blade Runner 2049", "Watched 45m", "Last week", 0.35f, "Jordan")
        )
    }

    private fun createInitialActiveFriends(): List<FriendActivityItem> {
        return listOf(
            FriendActivityItem("f1", "Aryan", "@aryan_k", isOnline = true, currentPartyTitle = "Interstellar"),
            FriendActivityItem("f2", "Sneha", "@sneha_r", isOnline = true, currentPartyTitle = "Late Night Study"),
            FriendActivityItem("f3", "Kenji", "@kenji_s", isOnline = true, currentPartyTitle = "Cyberpunk Hangout"),
            FriendActivityItem("f4", "Maya", "@maya_chen", isOnline = true, currentPartyTitle = "Dune: Part Two"),
            FriendActivityItem("f5", "David", "@david_w", isOnline = false, currentPartyTitle = null)
        )
    }

    private fun createInitialRecentPeople(
        nowMs: Long = System.currentTimeMillis()
    ): List<RecentPersonInteraction> {
        return listOf(
            RecentPersonInteraction(
                userId = "u_kai",
                displayName = "Kai Tanaka",
                username = "kai_cinema",
                bio = "Sci-fi and IMAX enthusiast.",
                lastInteractionText = "Waved in Interstellar 4K Party",
                lastRoomCode = "W0001",
                lastInteractedAtMs = nowMs - 6L * 60_000L
            ),
            RecentPersonInteraction(
                userId = "rp_mira",
                displayName = "Mira Patel",
                username = "mira_cinema",
                bio = "Sci-fi marathon regular and sound design fan.",
                lastInteractionText = "Chatted in Interstellar 4K IMAX Party",
                lastRoomCode = "W0001",
                lastInteractedAtMs = nowMs - 12L * 60_000L
            ),
            RecentPersonInteraction(
                userId = "u_elena",
                displayName = "Elena Rostova",
                username = "elena_films",
                bio = "Sci-fi enthusiast & weekend cinema host.",
                lastInteractionText = "Chatted in Late Night Study & Chill",
                lastRoomCode = "W0010",
                lastInteractedAtMs = nowMs - 28L * 60_000L
            ),
            RecentPersonInteraction(
                userId = "rp_noah",
                displayName = "Noah Brooks",
                username = "noah_frames",
                bio = "Always down for late-night indie screenings.",
                lastInteractionText = "Waved in Cyberpunk Hangout Lounge",
                lastRoomCode = "W0004",
                lastInteractedAtMs = nowMs - 48L * 60_000L
            ),
            RecentPersonInteraction(
                userId = "rp_chloe",
                displayName = "Chloe Tanaka",
                username = "chloe_t",
                bio = "Anime OST collector & weekend watch party host.",
                lastInteractionText = "Reacted in Anime Night Lounge",
                lastRoomCode = "W0006",
                lastInteractedAtMs = nowMs - 3L * 3_600_000L
            ),
            RecentPersonInteraction(
                userId = "rp_liam",
                displayName = "Liam Ortega",
                username = "liam_o99",
                bio = "Live sports & documentary buff.",
                lastInteractionText = "Chatted in Dune: Part Two Watch Along",
                lastRoomCode = "W0008",
                lastInteractedAtMs = nowMs - 7L * 3_600_000L
            ),
            RecentPersonInteraction(
                userId = "rp_hana",
                displayName = "Hana Kim",
                username = "hana_reel",
                bio = "Film festival follower & director commentary nerd.",
                lastInteractionText = "Waved in Late Night Cinema Club",
                lastRoomCode = "W0003",
                lastInteractedAtMs = nowMs - 26L * 3_600_000L
            )
        )
    }
}
