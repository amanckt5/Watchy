package com.watchy.viewmodel

import androidx.lifecycle.ViewModel
import com.watchy.R
import com.watchy.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class HomeUiState(
    val searchQuery: String = "",
    val selectedCategory: CategoryFilter = CategoryFilter.ALL,
    val partyRooms: List<WatchPartyCardData> = emptyList(),
    val watchedHistory: List<WatchedHistoryItem> = emptyList(),
    val activeFriends: List<FriendActivityItem> = emptyList(),
    
    // UI Panels / Sheets
    val isHamburgerOpen: Boolean = false,
    val isPremiumSheetOpen: Boolean = false,
    val isCreatePartySheetOpen: Boolean = false,
    val activePermissionRequest: WatchyPermissionType? = null,
    
    // Application Settings (Home & Main Watchy Settings)
    val stopInvitations: Boolean = false,
    val nsfwContentEnabled: Boolean = false,
    val isNsfwNoticeOpen: Boolean = false,
    val pipEnabled: Boolean = true,
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val isLanguagePickerOpen: Boolean = false,
    val grantedPermissions: Set<WatchyPermissionType> = setOf(WatchyPermissionType.NOTIFICATIONS),
    
    // Banner / Status
    val toastMessage: String? = null
) {
    val invitedPartyRooms: List<WatchPartyCardData>
        get() = partyRooms.filter { room ->
            room.isInvited && matchesSearch(room)
        }

    val friendsPartyRooms: List<WatchPartyCardData>
        get() = partyRooms.filter { room ->
            room.hasFriendInside && !room.isInvited && matchesSearch(room)
        }

    val trendingPartyRooms: List<WatchPartyCardData>
        get() = partyRooms.filter { room ->
            (room.isTrending || room.currentParticipants >= 20) && matchesSearch(room)
        }

    val filteredPartyRooms: List<WatchPartyCardData>
        get() {
            return when (selectedCategory) {
                CategoryFilter.ALL -> partyRooms.filter { matchesSearch(it) }
                CategoryFilter.INVITED -> invitedPartyRooms
                CategoryFilter.FRIENDS -> friendsPartyRooms
                CategoryFilter.TRENDING -> trendingPartyRooms
            }
        }

    private fun matchesSearch(room: WatchPartyCardData): Boolean {
        if (searchQuery.isBlank()) return true
        return room.title.contains(searchQuery, ignoreCase = true) ||
                room.videoTitle.contains(searchQuery, ignoreCase = true) ||
                room.hostName.contains(searchQuery, ignoreCase = true) ||
                room.category.contains(searchQuery, ignoreCase = true)
    }
}

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            partyRooms = createInitialPartyRooms(),
            watchedHistory = createInitialWatchedHistory(),
            activeFriends = createInitialActiveFriends()
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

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

    fun requestPermission(type: WatchyPermissionType) {
        if (!_uiState.value.grantedPermissions.contains(type)) {
            _uiState.update { it.copy(activePermissionRequest = type) }
        }
    }

    fun dismissPermissionDialog() {
        _uiState.update { it.copy(activePermissionRequest = null) }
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

    // Main Watchy Settings operations
    fun toggleStopInvitations() {
        _uiState.update { state ->
            val next = !state.stopInvitations
            state.copy(
                stopInvitations = next,
                toastMessage = if (next) "Party invitations stopped" else "Party invitations allowed"
            )
        }
    }

    fun toggleNsfwContent() {
        val current = _uiState.value.nsfwContentEnabled
        if (!current) {
            // Opening NSFW requires acknowledgement dialog (modular age-gate preparation)
            _uiState.update { it.copy(isNsfwNoticeOpen = true) }
        } else {
            _uiState.update { it.copy(nsfwContentEnabled = false, toastMessage = "Mature / NSFW content hidden") }
        }
    }

    fun confirmNsfwContent() {
        _uiState.update {
            it.copy(
                nsfwContentEnabled = true,
                isNsfwNoticeOpen = false,
                toastMessage = "Mature content filter disabled"
            )
        }
    }

    fun dismissNsfwNotice() {
        _uiState.update { it.copy(isNsfwNoticeOpen = false) }
    }

    fun togglePip() {
        _uiState.update { state ->
            val next = !state.pipEnabled
            state.copy(
                pipEnabled = next,
                toastMessage = if (next) "Picture-in-Picture enabled" else "Picture-in-Picture disabled"
            )
        }
    }

    fun setLanguagePickerOpen(isOpen: Boolean) {
        _uiState.update { it.copy(isLanguagePickerOpen = isOpen) }
    }

    fun selectLanguage(language: AppLanguage) {
        _uiState.update {
            it.copy(
                selectedLanguage = language,
                isLanguagePickerOpen = false,
                toastMessage = "Language set to ${language.nativeName}"
            )
        }
    }

    fun triggerToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun createInitialPartyRooms(): List<WatchPartyCardData> {
        return listOf(
            WatchPartyCardData(
                id = "room_interstellar",
                roomCode = "849201",
                title = "Interstellar 4K Party",
                videoTitle = "Interstellar (2014) • 4K HDR",
                hostName = "Aryan",
                isHostOnline = true,
                isHostVip = false,
                currentParticipants = 13,
                maxParticipants = 50,
                privacy = RoomPrivacy.PUBLIC,
                source = "YouTube",
                category = "Trending",
                isLive = true,
                thumbnailResId = R.drawable.thumb_interstellar,
                isInvited = false,
                hasFriendInside = true,
                isTrending = true
            ),
            WatchPartyCardData(
                id = "room_stranger_things",
                roomCode = "519342",
                title = "Stranger Things S4",
                videoTitle = "Stranger Things 4 • Chapter 8",
                hostName = "Sneha",
                isHostOnline = true,
                isHostVip = false,
                currentParticipants = 18,
                maxParticipants = 50,
                privacy = RoomPrivacy.FRIENDS_ONLY,
                source = "Netflix",
                category = "Friends",
                isLive = true,
                thumbnailResId = R.drawable.thumb_stranger_things,
                isInvited = true,
                hasFriendInside = true,
                isTrending = false
            ),
            WatchPartyCardData(
                id = "room_cyberpunk",
                roomCode = "392018",
                title = "Cyberpunk Edgerunners",
                videoTitle = "Cyberpunk: Edgerunners Ep 4",
                hostName = "Kenji",
                isHostOnline = true,
                isHostVip = false,
                currentParticipants = 32,
                maxParticipants = 50,
                privacy = RoomPrivacy.PUBLIC,
                source = "Netflix",
                category = "Trending",
                isLive = true,
                thumbnailResId = R.drawable.thumb_cyberpunk,
                isInvited = false,
                hasFriendInside = true,
                isTrending = true
            ),
            WatchPartyCardData(
                id = "room_lofi",
                roomCode = "772910",
                title = "Late Night Study & Chill",
                videoTitle = "Lofi Girl - beats to relax/study to",
                hostName = "Elena",
                isHostOnline = true,
                isHostVip = false,
                currentParticipants = 5,
                maxParticipants = 50,
                privacy = RoomPrivacy.PRIVATE,
                source = "YouTube",
                category = "Invited",
                isLive = true,
                thumbnailResId = R.drawable.thumb_lofi,
                isInvited = true,
                hasFriendInside = true,
                isTrending = false
            ),
            WatchPartyCardData(
                id = "room_dune",
                roomCode = "901234",
                title = "Dune: Part Two Watch Along",
                videoTitle = "Dune: Part Two • IMAX 4K",
                hostName = "Maya Chen",
                isHostOnline = true,
                isHostVip = false,
                currentParticipants = 27,
                maxParticipants = 50,
                privacy = RoomPrivacy.FRIENDS_ONLY,
                source = "Web",
                category = "Friends",
                isLive = true,
                thumbnailResId = R.drawable.thumb_dune,
                isInvited = false,
                hasFriendInside = true,
                isTrending = true
            )
        )
    }

    private fun createInitialWatchedHistory(): List<WatchedHistoryItem> {
        return listOf(
            WatchedHistoryItem(
                id = "hist_1",
                title = "Oppenheimer",
                subtitle = "Watched 1h 42m",
                lastWatchedTime = "Yesterday",
                progressPercent = 0.72f,
                hostName = "Alex"
            ),
            WatchedHistoryItem(
                id = "hist_2",
                title = "Arcane: League of Legends",
                subtitle = "Season 1 Ep 6",
                lastWatchedTime = "3 days ago",
                progressPercent = 0.95f,
                hostName = "Sam"
            ),
            WatchedHistoryItem(
                id = "hist_3",
                title = "Blade Runner 2049",
                subtitle = "Watched 45m",
                lastWatchedTime = "Last week",
                progressPercent = 0.35f,
                hostName = "Jordan"
            )
        )
    }

    private fun createInitialActiveFriends(): List<FriendActivityItem> {
        return listOf(
            FriendActivityItem("f1", "Aryan", "@aryan_k", isOnline = true, currentPartyTitle = "Interstellar"),
            FriendActivityItem("f2", "Sneha", "@sneha_r", isOnline = true, currentPartyTitle = "Stranger Things S4"),
            FriendActivityItem("f3", "Kenji", "@kenji_s", isOnline = true, currentPartyTitle = "Cyberpunk: Edgerunners"),
            FriendActivityItem("f4", "Maya", "@maya_chen", isOnline = true, currentPartyTitle = "Dune: Part Two"),
            FriendActivityItem("f5", "David", "@david_w", isOnline = false, currentPartyTitle = null)
        )
    }
}
