package com.wachy.ui.screens.home

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.wachy.data.model.*
import com.wachy.navigation.Screen
import com.wachy.ui.components.WachyBottomNavigationBar
import com.wachy.ui.components.WachyPermissionDialog
import com.wachy.ui.components.WachyWordmark
import com.wachy.ui.components.WordmarkSize
import com.wachy.ui.theme.*
import com.wachy.viewmodel.HomeUiState
import com.wachy.viewmodel.HomeViewModel
import com.wachy.viewmodel.PrivatePasswordSubmitResult
import com.wachy.viewmodel.RoomCodeLookupResult

/**
 * Official Wachy Home Screen
 * - Left branding: Hamburger icon + "WACHY" bold wordmark branding
 * - Right top actions: Home Settings (⚙️), Global Notifications (🔔), Profile Avatar
 * - Search bar: "Search parties, videos, users"
 * - History button: Dedicated entry point directly beside search bar
 * - Category selector: Strictly Invited | Friends | Trending | All (Sticky on scroll)
 * - Category section markers in vertically scrolling feed
 * - Vertically scrollable live party rooms feed with restrained, cinematic visual language
 * - Modular floating translucent bottom navigation: [ Home ] [ Chats ] [ + ] [ Global Chat ] [ Profile ]
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToGlobalChat: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onNavigateToRecents: () -> Unit = {},
    onNavigateToRecentPeople: () -> Unit = {},
    onNavigateToCreateParty: () -> Unit = {},
    onJoinParty: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val frostedGlassBg = if (isDark) Color(0xA616141E) else Color(0x8CFFFFFF)
    val frostedGlassBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.45f)
    val categoryScrollState = rememberScrollState()
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val fallbackStickyHeightPx = remember(density) { with(density) { 48.dp.roundToPx() } }

    var emptyCategoryFilter by remember { mutableStateOf<CategoryFilter?>(null) }
    var programmaticTargetCategory by remember { mutableStateOf<CategoryFilter?>(null) }
    var programmaticScrollJob by remember { mutableStateOf<Job?>(null) }
    var programmaticScrollToken by remember { mutableStateOf<Any?>(null) }
    var lastScrollWasManual by remember { mutableStateOf(true) }

    var confirmJoinRoom by remember { mutableStateOf<WatchPartyCardData?>(null) }
    var selectedRoomForParticipants by remember { mutableStateOf<WatchPartyCardData?>(null) }
    var isJoinByCodeDialogOpen by remember { mutableStateOf(false) }
    var privatePasswordTargetCode by remember { mutableStateOf<String?>(null) }
    var pendingApprovalCode by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val invitedRooms = uiState.invitedPartyRooms
    val friendsRooms = uiState.friendsPartyRooms
    val trendingRooms = uiState.trendingPartyRooms
    val allRooms = uiState.discoverPartyRooms
    val searchCodeLookup = remember(uiState.searchQuery, uiState.rooms, uiState.invitations, uiState.joinRequests) {
        if (uiState.searchQuery.isBlank()) null else viewModel.lookupRoomByCode(uiState.searchQuery)
    }

    // Deterministic LazyColumn item indices for each non-empty category header
    // Indices 0 = top_bar, 1 = search_bar, 2 = category_tabs (stickyHeader)
    val sectionHeaderIndices = remember(invitedRooms, friendsRooms, trendingRooms, allRooms) {
        buildMap<CategoryFilter, Int> {
            var nextIdx = 3
            if (invitedRooms.isNotEmpty()) {
                put(CategoryFilter.INVITED, nextIdx)
                nextIdx += 1 + invitedRooms.size
            }
            if (friendsRooms.isNotEmpty()) {
                put(CategoryFilter.FRIENDS, nextIdx)
                nextIdx += 1 + friendsRooms.size
            }
            if (trendingRooms.isNotEmpty()) {
                put(CategoryFilter.TRENDING, nextIdx)
                nextIdx += 1 + trendingRooms.size
            }
            if (allRooms.isNotEmpty()) {
                put(CategoryFilter.ALL, nextIdx)
            }
        }
    }

    val visibleSectionCategory by remember {
        derivedStateOf {
            val fallbackCategory = sectionHeaderIndices.keys.firstOrNull() ?: CategoryFilter.ALL
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) return@derivedStateOf fallbackCategory

            val stickyItem = visibleItems.firstOrNull { it.key == "category_tabs" }
            val feedTop = stickyItem?.let { it.offset + it.size } ?: layoutInfo.viewportStartOffset
            val feedHeight = (layoutInfo.viewportEndOffset - feedTop).coerceAtLeast(1)
            val thresholdY = feedTop + (feedHeight * 0.25f).toInt()

            var bestCategory: CategoryFilter? = null
            var firstVisibleSection: CategoryFilter? = null
            var allHeaderItemOffset: Int? = null
            var trendingItemVisible = false

            for (item in visibleItems) {
                val keyStr = item.key as? String ?: continue
                val cat = when {
                    keyStr == "sec_invited_hdr" || keyStr.startsWith("inv_") -> CategoryFilter.INVITED
                    keyStr == "sec_friends_hdr" || keyStr.startsWith("fr_") -> CategoryFilter.FRIENDS
                    keyStr == "sec_trending_hdr" || keyStr.startsWith("tr_") -> CategoryFilter.TRENDING
                    keyStr == "sec_all_hdr" || keyStr.startsWith("all_") -> CategoryFilter.ALL
                    else -> null
                } ?: continue

                if (keyStr == "sec_all_hdr") {
                    allHeaderItemOffset = item.offset
                }
                if (cat == CategoryFilter.TRENDING && item.offset + item.size > feedTop) {
                    trendingItemVisible = true
                }
                if (firstVisibleSection == null) {
                    firstVisibleSection = cat
                }
                if (item.offset <= thresholdY) {
                    bestCategory = cat
                }
            }

            if (!listState.canScrollForward &&
                listState.canScrollBackward &&
                allHeaderItemOffset != null &&
                !trendingItemVisible
            ) {
                return@derivedStateOf CategoryFilter.ALL
            }

            bestCategory ?: firstVisibleSection ?: fallbackCategory
        }
    }

    val activeCategory = when {
        uiState.searchQuery.isNotBlank() -> uiState.selectedCategory
        emptyCategoryFilter != null -> emptyCategoryFilter!!
        programmaticTargetCategory != null -> programmaticTargetCategory!!
        lastScrollWasManual -> visibleSectionCategory
        else -> uiState.selectedCategory
    }

    val currentSearchQuery by rememberUpdatedState(uiState.searchQuery)
    val currentEmptyFilter by rememberUpdatedState(emptyCategoryFilter)
    val currentSelectedCategory by rememberUpdatedState(uiState.selectedCategory)

    // Cancel programmatic scroll immediately if user initiates a manual drag
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                if (programmaticScrollJob != null || programmaticTargetCategory != null) {
                    programmaticScrollJob?.cancel()
                    programmaticScrollJob = null
                    programmaticScrollToken = null
                    programmaticTargetCategory = null
                }
                if (currentSearchQuery.isBlank() && currentEmptyFilter == null) {
                    lastScrollWasManual = true
                }
            }
        }
    }

    // Keep ViewModel selectedCategory synchronized during manual scrolls and initial load
    LaunchedEffect(listState) {
        snapshotFlow {
            Triple(listState.isScrollInProgress, programmaticTargetCategory, visibleSectionCategory)
        }.collect { (isScrolling, programmaticTarget, visibleCat) ->
            if (currentSearchQuery.isNotBlank() || currentEmptyFilter != null) return@collect
            if (programmaticTarget != null) return@collect

            if (isScrolling) {
                lastScrollWasManual = true
            }
            if (lastScrollWasManual && currentSelectedCategory != visibleCat) {
                viewModel.onCategorySelected(visibleCat)
            }
        }
    }

    val handleSearchQueryChange: (String) -> Unit = { newQuery ->
        val wasBlank = uiState.searchQuery.isBlank()
        val nowBlank = newQuery.isBlank()
        if (wasBlank && !nowBlank) {
            emptyCategoryFilter = null
            programmaticScrollJob?.cancel()
            programmaticScrollJob = null
            programmaticScrollToken = null
            programmaticTargetCategory = null
            lastScrollWasManual = false
            if (uiState.selectedCategory != CategoryFilter.ALL) {
                viewModel.onCategorySelected(CategoryFilter.ALL)
            }
        } else if (!wasBlank && nowBlank) {
            emptyCategoryFilter = null
            lastScrollWasManual = true
        }
        viewModel.onSearchQueryChanged(newQuery)
    }

    var showExitToast by remember { mutableStateOf(false) }
    var backPressJob by remember { mutableStateOf<Job?>(null) }

    // Priority 1: If any modal/drawer/overlay is open, back press closes that overlay
    val hasOpenOverlay = confirmJoinRoom != null ||
            selectedRoomForParticipants != null ||
            isJoinByCodeDialogOpen ||
            privatePasswordTargetCode != null ||
            pendingApprovalCode != null ||
            uiState.isHamburgerOpen ||
            uiState.isPremiumSheetOpen ||
            uiState.activePermissionRequest != null

    BackHandler(enabled = hasOpenOverlay) {
        when {
            confirmJoinRoom != null -> confirmJoinRoom = null
            selectedRoomForParticipants != null -> selectedRoomForParticipants = null
            isJoinByCodeDialogOpen -> isJoinByCodeDialogOpen = false
            privatePasswordTargetCode != null -> privatePasswordTargetCode = null
            pendingApprovalCode != null -> pendingApprovalCode = null
            uiState.isHamburgerOpen -> viewModel.setHamburgerOpen(false)
            uiState.isPremiumSheetOpen -> viewModel.setPremiumSheetOpen(false)
            uiState.activePermissionRequest != null -> viewModel.dismissPermissionDialog()
        }
    }

    // Priority 2: When at root Home screen with no overlays open, require double back press to exit
    BackHandler(enabled = !hasOpenOverlay) {
        if (showExitToast) {
            backPressJob?.cancel()
            showExitToast = false
            val activity = context as? Activity
            activity?.finish()
        } else {
            showExitToast = true
            backPressJob?.cancel()
            backPressJob = coroutineScope.launch {
                delay(2000L)
                showExitToast = false
            }
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Subtle moving ambient atmospheric background
        HomeAmbientBackground(modifier = Modifier.fillMaxSize())

        // 2. Main Scaffold container (transparent so ambient background shines through)
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 0.dp, bottom = 96.dp)
                ) {
                    // 1. Top Action & Branding Bar (Scrolls away)
                    item(key = "top_bar") {
                        HomeTopBar(
                            onOpenHamburger = { viewModel.setHamburgerOpen(true) },
                            onNavigateToSettings = onNavigateToSettings,
                            onNavigateToNotifications = onNavigateToNotifications,
                            onNavigateToProfile = onNavigateToProfile
                        )
                    }

                    // 2. Search Bar + History Button Row (Scrolls away)
                    item(key = "search_bar") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Search Bar
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = handleSearchQueryChange,
                                placeholder = {
                                    Text(
                                        text = "Search @username, room title, or code...",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { handleSearchQueryChange("") }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = frostedGlassBorder,
                                    focusedContainerColor = frostedGlassBg,
                                    unfocusedContainerColor = frostedGlassBg
                                ),
                                singleLine = true
                            )

                            // Dedicated History Button beside Search
                            Surface(
                                onClick = onNavigateToHistory,
                                shape = RoundedCornerShape(24.dp),
                                color = frostedGlassBg,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    frostedGlassBorder
                                ),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = "Watched History",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "History",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // 3. STICKY Category Selector Header (Strictly: Invited | Friends | Trending | All)
                    stickyHeader(key = "category_tabs") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.Transparent,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .horizontalScroll(categoryScrollState),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryFilter.values().forEach { category ->
                                    val isSelected = activeCategory == category
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            if (uiState.searchQuery.isNotBlank()) {
                                                viewModel.onCategorySelected(category)
                                            } else {
                                                val targetIndex = sectionHeaderIndices[category]
                                                if (targetIndex == null) {
                                                    programmaticScrollJob?.cancel()
                                                    programmaticScrollJob = null
                                                    programmaticScrollToken = null
                                                    programmaticTargetCategory = null
                                                    emptyCategoryFilter = category
                                                    lastScrollWasManual = false
                                                    viewModel.onCategorySelected(category)
                                                    coroutineScope.launch {
                                                        listState.scrollToItem(0)
                                                    }
                                                } else {
                                                    val wasEmptyMode = emptyCategoryFilter != null
                                                    emptyCategoryFilter = null
                                                    lastScrollWasManual = false
                                                    programmaticTargetCategory = category
                                                    viewModel.onCategorySelected(category)
                                                    val prevJob = programmaticScrollJob
                                                    val token = Any()
                                                    programmaticScrollToken = token
                                                    programmaticScrollJob = coroutineScope.launch {
                                                        try {
                                                            prevJob?.cancelAndJoin()
                                                            if (wasEmptyMode) {
                                                                withFrameNanos { }
                                                            }
                                                            val stickyHeightPx = listState.layoutInfo.visibleItemsInfo
                                                                .firstOrNull { it.key == "category_tabs" }?.size
                                                                ?: fallbackStickyHeightPx
                                                            listState.animateScrollToItem(
                                                                index = targetIndex,
                                                                scrollOffset = -stickyHeightPx
                                                            )
                                                        } finally {
                                                            if (programmaticScrollToken === token) {
                                                                programmaticTargetCategory = null
                                                                programmaticScrollJob = null
                                                                programmaticScrollToken = null
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = category.displayName,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 13.sp
                                            )
                                        },
                                        shape = RoundedCornerShape(22.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = Color.White,
                                            containerColor = frostedGlassBg,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelected,
                                            borderColor = if (isSelected) MaterialTheme.colorScheme.primary else frostedGlassBorder,
                                            borderWidth = 1.dp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 4. Live Party Rooms Feed with Category Section Markers
                    if (uiState.searchQuery.isBlank() && emptyCategoryFilter == null) {
                        if (uiState.currentUserPendingRequests.isNotEmpty()) {
                            item(key = "pending_requests_banner") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    uiState.currentUserPendingRequests.forEach { req ->
                                        PendingApprovalStatusCard(roomCode = req.roomCode)
                                    }
                                }
                            }
                        }

                        if (invitedRooms.isEmpty() && friendsRooms.isEmpty() && trendingRooms.isEmpty() && allRooms.isEmpty()) {
                            item(key = "empty_feed_placeholder") {
                                EmptyPartyRoomsPlaceholder(
                                    searchQuery = "",
                                    onClearSearch = { handleSearchQueryChange("") },
                                    onCreateParty = onNavigateToCreateParty
                                )
                            }
                        } else {
                            if (invitedRooms.isNotEmpty()) {
                                item(key = "sec_invited_hdr") {
                                    CategorySectionMarker(
                                        title = "Invited",
                                        count = invitedRooms.size,
                                        description = "Parties you've been invited to"
                                    )
                                }
                                items(invitedRooms, key = { "inv_${it.id}" }) { room ->
                                    WatchPartyFeedCard(
                                        room = room,
                                        onThumbnailClick = { confirmJoinRoom = room },
                                        onHostClick = onNavigateToProfile,
                                        onCopyRoomCode = {
                                            clipboardManager.setText(AnnotatedString(room.roomCode))
                                            viewModel.triggerToast("Room code copied: ${room.roomCode}")
                                        },
                                        onViewerCountClick = { selectedRoomForParticipants = room }
                                    )
                                }
                            }

                            if (friendsRooms.isNotEmpty()) {
                                item(key = "sec_friends_hdr") {
                                    CategorySectionMarker(
                                        title = "Friends",
                                        count = friendsRooms.size,
                                        description = "Parties your friends are watching"
                                    )
                                }
                                items(friendsRooms, key = { "fr_${it.id}" }) { room ->
                                    WatchPartyFeedCard(
                                        room = room,
                                        onThumbnailClick = { confirmJoinRoom = room },
                                        onHostClick = onNavigateToProfile,
                                        onCopyRoomCode = {
                                            clipboardManager.setText(AnnotatedString(room.roomCode))
                                            viewModel.triggerToast("Room code copied: ${room.roomCode}")
                                        },
                                        onViewerCountClick = { selectedRoomForParticipants = room }
                                    )
                                }
                            }

                            if (trendingRooms.isNotEmpty()) {
                                item(key = "sec_trending_hdr") {
                                    CategorySectionMarker(
                                        title = "Trending",
                                        count = trendingRooms.size,
                                        description = "Trending watch parties"
                                    )
                                }
                                items(trendingRooms, key = { "tr_${it.id}" }) { room ->
                                    WatchPartyFeedCard(
                                        room = room,
                                        onThumbnailClick = { confirmJoinRoom = room },
                                        onHostClick = onNavigateToProfile,
                                        onCopyRoomCode = {
                                            clipboardManager.setText(AnnotatedString(room.roomCode))
                                            viewModel.triggerToast("Room code copied: ${room.roomCode}")
                                        },
                                        onViewerCountClick = { selectedRoomForParticipants = room }
                                    )
                                }
                            }

                            if (allRooms.isNotEmpty()) {
                                item(key = "sec_all_hdr") {
                                    CategorySectionMarker(
                                        title = "All Watch Parties",
                                        count = allRooms.size,
                                        description = "All discoverable watch parties"
                                    )
                                }
                                items(allRooms, key = { "all_${it.id}" }) { room ->
                                    WatchPartyFeedCard(
                                        room = room,
                                        onThumbnailClick = { confirmJoinRoom = room },
                                        onHostClick = onNavigateToProfile,
                                        onCopyRoomCode = {
                                            clipboardManager.setText(AnnotatedString(room.roomCode))
                                            viewModel.triggerToast("Room code copied: ${room.roomCode}")
                                        },
                                        onViewerCountClick = { selectedRoomForParticipants = room }
                                    )
                                }
                            }
                        }
                    } else if (emptyCategoryFilter != null) {
                        item(key = "sec_empty_cat_hdr") {
                            CategorySectionMarker(
                                title = emptyCategoryFilter!!.displayName,
                                count = 0,
                                description = emptyCategoryFilter!!.headingDescription
                            )
                        }
                        item(key = "empty_category_placeholder") {
                            EmptyPartyRoomsPlaceholder(
                                searchQuery = "",
                                onClearSearch = { handleSearchQueryChange("") },
                                onCreateParty = onNavigateToCreateParty
                            )
                        }
                    } else {
                        if (searchCodeLookup is RoomCodeLookupResult.RequiresPassword) {
                            item(key = "private_code_lookup_hit") {
                                PrivateRoomCodeMatchCard(
                                    roomCode = searchCodeLookup.roomCode,
                                    onRequestJoinClick = { privatePasswordTargetCode = searchCodeLookup.roomCode }
                                )
                            }
                        } else if (searchCodeLookup is RoomCodeLookupResult.AlreadyPending) {
                            item(key = "private_code_pending_hit") {
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                    PendingApprovalStatusCard(roomCode = searchCodeLookup.roomCode)
                                }
                            }
                        } else if (searchCodeLookup is RoomCodeLookupResult.Unavailable) {
                            item(key = "code_unavailable_hit") {
                                Text(
                                    text = searchCodeLookup.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (uiState.filteredPartyRooms.isEmpty()) {
                            if (searchCodeLookup !is RoomCodeLookupResult.RequiresPassword &&
                                searchCodeLookup !is RoomCodeLookupResult.AlreadyPending &&
                                searchCodeLookup !is RoomCodeLookupResult.Unavailable
                            ) {
                                item(key = "empty_search_placeholder") {
                                    EmptyPartyRoomsPlaceholder(
                                        searchQuery = uiState.searchQuery,
                                        onClearSearch = { handleSearchQueryChange("") },
                                        onCreateParty = onNavigateToCreateParty
                                    )
                                }
                            }
                        } else {
                            item(key = "sec_filtered_hdr") {
                                CategorySectionMarker(
                                    title = "Search Results",
                                    count = uiState.filteredPartyRooms.size,
                                    description = "Matching \"${uiState.searchQuery}\""
                                )
                            }
                            items(uiState.filteredPartyRooms, key = { "search_${it.id}" }) { room ->
                                WatchPartyFeedCard(
                                    room = room,
                                    onThumbnailClick = { confirmJoinRoom = room },
                                    onHostClick = onNavigateToProfile,
                                    onCopyRoomCode = {
                                        clipboardManager.setText(AnnotatedString(room.roomCode))
                                        viewModel.triggerToast("Room code copied: ${room.roomCode}")
                                    },
                                    onViewerCountClick = { selectedRoomForParticipants = room }
                                )
                            }
                        }
                    }
                }

                // Double-Tap Back to Exit High-Contrast Floating Pill Badge
                AnimatedVisibility(
                    visible = showExitToast,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 88.dp)
                        .zIndex(100f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isDark) Color(0xFF1E1C28) else Color(0xFF181820),
                        contentColor = Color.White,
                        shadowElevation = 8.dp,
                        tonalElevation = 6.dp,
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF333045) else Color(0xFF2C2C3A))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Press back again to exit",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }

                // Floating Glass Bottom Navigation Bar hovering directly over content
                WachyBottomNavigationBar(
                    currentRoute = Screen.Home.route,
                    onNavigateToRoute = { route ->
                        when (route) {
                            Screen.Home.route -> { /* Already on Home */ }
                            Screen.Chat.route -> onNavigateToChat()
                            Screen.GlobalChat.route -> onNavigateToGlobalChat()
                            Screen.RecentPeople.route -> onNavigateToRecentPeople()
                            Screen.Profile.route -> onNavigateToProfile()
                            Screen.Recents.route -> onNavigateToRecents()
                        }
                    },
                    onCreateParty = onNavigateToCreateParty,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Join Room Confirmation Dialog (When clicking Card body/thumbnail)
confirmJoinRoom?.let { room ->
    AlertDialog(
        onDismissRequest = { confirmJoinRoom = null },
        title = {
            Text(
                text = "Join Watch Party?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Do you want to join \"${room.videoTitle}\" hosted by ${room.hostName}?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Current Watchers Preview Container
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${room.currentParticipants} viewers currently in room",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val roomToJoin = room
                    confirmJoinRoom = null
                    onJoinParty(roomToJoin.id)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (room.invitationId != null) "Join Room" else "Join",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (room.invitationId != null) {
                TextButton(
                    onClick = {
                        val invId = room.invitationId
                        confirmJoinRoom = null
                        viewModel.declineInvitation(invId)
                    }
                ) {
                    Text(text = "Decline", color = WachyError)
                }
            } else {
                TextButton(
                    onClick = { confirmJoinRoom = null }
                ) {
                    Text(text = "Cancel")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp)
    )
}

// Room Participants Bottom Sheet (When clicking Viewer Count badge)
selectedRoomForParticipants?.let { room ->
    RoomParticipantsBottomSheet(
        room = room,
        onDismiss = { selectedRoomForParticipants = null },
        onParticipantClick = {
            selectedRoomForParticipants = null
            onNavigateToProfile()
        }
    )
}

// Hamburger Menu Drawer / Bottom Sheet
if (uiState.isHamburgerOpen) {
    HamburgerMenuBottomSheet(
        onDismiss = { viewModel.setHamburgerOpen(false) },
        onNavigateHome = { viewModel.setHamburgerOpen(false) },
        onJoinByCode = {
            viewModel.setHamburgerOpen(false)
            isJoinByCodeDialogOpen = true
        },
        onNavigateGlobalChat = {
            viewModel.setHamburgerOpen(false)
            onNavigateToGlobalChat()
        },
        onNavigateNotifications = {
            viewModel.setHamburgerOpen(false)
            onNavigateToNotifications()
        },
        onNavigateSettings = {
            viewModel.setHamburgerOpen(false)
            onNavigateToSettings()
        },
        onNavigateProfile = {
            viewModel.setHamburgerOpen(false)
            onNavigateToProfile()
        },
        onOpenPremium = {
            viewModel.setHamburgerOpen(false)
            viewModel.setPremiumSheetOpen(true)
        }
    )
}

// Premium Feature Modal / Sheet (UI Only)
if (uiState.isPremiumSheetOpen) {
    PremiumPreviewDialog(
        onDismiss = { viewModel.setPremiumSheetOpen(false) }
    )
}

// Join by Room Code Dialog
if (isJoinByCodeDialogOpen) {
    JoinRoomByCodeDialog(
        onDismiss = { isJoinByCodeDialogOpen = false },
        onLookupCode = { code ->
            when (val res = viewModel.lookupRoomByCode(code)) {
                is RoomCodeLookupResult.PublicOrAuthorized -> {
                    isJoinByCodeDialogOpen = false
                    onJoinParty(res.room.internalId)
                    null
                }
                is RoomCodeLookupResult.RequiresPassword -> {
                    isJoinByCodeDialogOpen = false
                    privatePasswordTargetCode = res.roomCode
                    null
                }
                is RoomCodeLookupResult.AlreadyPending -> {
                    isJoinByCodeDialogOpen = false
                    pendingApprovalCode = res.roomCode
                    null
                }
                is RoomCodeLookupResult.Unavailable -> res.reason
                is RoomCodeLookupResult.NotFound -> "No active room found for code '${res.queryCode}'."
            }
        }
    )
}

// Private Room Numeric Password Dialog (never auto-enters; submits join request)
privatePasswordTargetCode?.let { targetCode ->
    PrivateRoomPasswordDialog(
        roomCode = targetCode,
        onDismiss = { privatePasswordTargetCode = null },
        onSubmitPassword = { password ->
            when (val res = viewModel.submitPrivateRoomPassword(targetCode, password)) {
                is PrivatePasswordSubmitResult.Error -> res.message
                is PrivatePasswordSubmitResult.AlreadyPending -> {
                    privatePasswordTargetCode = null
                    pendingApprovalCode = targetCode
                    null
                }
                is PrivatePasswordSubmitResult.RequestSubmitted -> {
                    privatePasswordTargetCode = null
                    pendingApprovalCode = targetCode
                    null
                }
            }
        }
    )
}

// Pending Approval Dialog (after correct password or duplicate check)
pendingApprovalCode?.let { code ->
    AlertDialog(
        onDismissRequest = { pendingApprovalCode = null },
        title = { Text("Pending Approval", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "Your join request for private room $code has been sent. You will be able to enter once the room owner or an authorized admin approves your request."
            )
        },
        confirmButton = {
            Button(
                onClick = { pendingApprovalCode = null },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        }
    )
}

// Contextual Permission Request Dialogs
uiState.activePermissionRequest?.let { permissionType ->
    WachyPermissionDialog(
        permissionType = permissionType,
        onGrant = { viewModel.grantCurrentPermission() },
        onDismiss = { viewModel.dismissPermissionDialog() }
    )
}
    }
}

/**
 * Top Bar:
 * LEFT: Hamburger icon + "WACHY" bold branding
 * RIGHT: Home Settings icon (⚙️), Global Notification bell (🔔), User profile avatar
 */
@Composable
fun HomeTopBar(
    onOpenHamburger: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    Surface(
        color = Color.Transparent,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // LEFT: Hamburger + "WACHY" typography branding
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onOpenHamburger,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Main Menu",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }

                WachyWordmark(
                    size = WordmarkSize.Medium
                )
            }

            // RIGHT: 1. Home Settings (⚙️), 2. Global Notification (🔔), 3. Profile avatar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Home Settings icon
                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Home Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // 2. Global Notification bell
                IconButton(
                    onClick = onNavigateToNotifications,
                    modifier = Modifier.size(36.dp)
                ) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = WachyLiveBadge,
                                modifier = Modifier.size(7.dp)
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 3. User Profile Avatar
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .clickable { onNavigateToProfile() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Profile",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Watch Party Feed Card:
 * - Compact, sleek, thumbnail-focused card
 * - Upper-Left (on thumbnail): Video Title (clean, single-line readable typography)
 * - Upper-Right (on thumbnail): Current Viewers (👥 count) - Opens participant list
 * - Lower-Left (on thumbnail): Host Avatar + Host Display Name (Navigates to Host Profile), Room Privacy, Source Provider
 * - Lower-Right (on thumbnail): Room Code (Copies code to clipboard)
 * - Tap Card Thumbnail/Background: Triggers Join confirmation
 */
@Composable
fun WatchPartyFeedCard(
    room: WatchPartyCardData,
    onThumbnailClick: () -> Unit,
    onHostClick: () -> Unit,
    onCopyRoomCode: () -> Unit,
    onViewerCountClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onThumbnailClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. VIDEO THUMBNAIL (Fills the entire background surface of the card)
            if (room.thumbnailResId != null) {
                Image(
                    painter = painterResource(id = room.thumbnailResId),
                    contentDescription = room.videoTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF1E1E2E),
                                    Color(0xFF11111B)
                                )
                            )
                        )
                )
            }

            // 2. ULTRA-SUBTLE GRADIENT SCRIM OVERLAY (Minimal text readability support without blocking thumbnail)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.40f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f)
                            )
                        )
                    )
            )

            // 3. OVERLAID CONTENT
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // UPPER ROW: Video Title (Left) & Current Viewer Count (Right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Upper-Left: Video Title with subtle translucent glass backing
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.30f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = room.videoTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Upper-Right: Viewer Count (👥 count only) - Dedicated Click Target
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.30f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onViewerCountClick)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = "Current Viewers",
                                tint = Color(0xFFE2E8F0),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${room.currentParticipants}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // LOWER ROW: Host Info, Privacy, Source & Room Code
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Lower-Left: Host info & metadata chips
                    Column(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Host Avatar (Interactive Touch Target - Navigates to Host Profile)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                .clickable(onClick = onHostClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = room.hostName.take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        }

                        // Privacy & Source Chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Privacy Chip (Icon-Only Badge: Public, Friends Only, Private)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.30f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                            ) {
                                Box(
                                    modifier = Modifier.padding(5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (room.privacy) {
                                            RoomPrivacy.PUBLIC -> Icons.Default.Public
                                            RoomPrivacy.FRIENDS_ONLY -> Icons.Default.People
                                            RoomPrivacy.PRIVATE, RoomPrivacy.INVITE_ONLY -> Icons.Default.Lock
                                        },
                                        contentDescription = room.privacy.displayName,
                                        modifier = Modifier.size(19.dp),
                                        tint = Color(0xFFE2E8F0)
                                    )
                                }
                            }

                            // Official Colored Platform Logo Badge (Icon-Only)
                            PlatformLogoBadge(source = room.source)
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Lower-Right: Room Code (Dedicated Click Target - Copies Code to Clipboard)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.35f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCopyRoomCode)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Room Code",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = room.roomCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Data item for Room Participant representation
 */
@Composable
fun PlatformLogoBadge(
    source: String,
    modifier: Modifier = Modifier
) {
    val srcLower = source.lowercase()
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = 0.35f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                srcLower.contains("youtube") -> {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        drawRoundRect(
                            color = Color(0xFFFF0000),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        val path = Path().apply {
                            moveTo(size.width * 0.38f, size.height * 0.28f)
                            lineTo(size.width * 0.72f, size.height * 0.50f)
                            lineTo(size.width * 0.38f, size.height * 0.72f)
                            close()
                        }
                        drawPath(path, Color.White)
                    }
                }
                srcLower.contains("netflix") -> {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        drawRoundRect(
                            color = Color(0xFF141414),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        val redColor = Color(0xFFE50914)
                        val darkRed = Color(0xFFB81D24)

                        drawRect(
                            color = redColor,
                            topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.22f, size.height * 0.18f),
                            size = androidx.compose.ui.geometry.Size(size.width * 0.16f, size.height * 0.64f)
                        )
                        drawRect(
                            color = darkRed,
                            topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.62f, size.height * 0.18f),
                            size = androidx.compose.ui.geometry.Size(size.width * 0.16f, size.height * 0.64f)
                        )
                        val diagPath = Path().apply {
                            moveTo(size.width * 0.22f, size.height * 0.18f)
                            lineTo(size.width * 0.38f, size.height * 0.18f)
                            lineTo(size.width * 0.78f, size.height * 0.82f)
                            lineTo(size.width * 0.62f, size.height * 0.82f)
                            close()
                        }
                        drawPath(diagPath, redColor)
                    }
                }
                srcLower.contains("prime") || srcLower.contains("amazon") -> {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        drawRoundRect(
                            color = Color(0xFF00A8E1),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        val path = Path().apply {
                            moveTo(size.width * 0.38f, size.height * 0.28f)
                            lineTo(size.width * 0.72f, size.height * 0.50f)
                            lineTo(size.width * 0.38f, size.height * 0.72f)
                            close()
                        }
                        drawPath(path, Color.White)
                    }
                }
                srcLower.contains("disney") -> {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        drawRoundRect(
                            color = Color(0xFF113CCF),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        val dPath = Path().apply {
                            moveTo(size.width * 0.22f, size.height * 0.22f)
                            lineTo(size.width * 0.50f, size.height * 0.22f)
                            quadraticTo(
                                size.width * 0.78f, size.height * 0.50f,
                                size.width * 0.50f, size.height * 0.78f
                            )
                            lineTo(size.width * 0.22f, size.height * 0.78f)
                            close()
                        }
                        drawPath(dPath, Color.White)
                        val innerPath = Path().apply {
                            moveTo(size.width * 0.36f, size.height * 0.36f)
                            lineTo(size.width * 0.48f, size.height * 0.36f)
                            quadraticTo(
                                size.width * 0.64f, size.height * 0.50f,
                                size.width * 0.48f, size.height * 0.64f
                            )
                            lineTo(size.width * 0.36f, size.height * 0.64f)
                            close()
                        }
                        drawPath(innerPath, Color(0xFF113CCF))
                    }
                }
                srcLower.contains("twitch") -> {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        drawRoundRect(
                            color = Color(0xFF9146FF),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        val path = Path().apply {
                            moveTo(size.width * 0.20f, size.height * 0.18f)
                            lineTo(size.width * 0.80f, size.height * 0.18f)
                            lineTo(size.width * 0.80f, size.height * 0.62f)
                            lineTo(size.width * 0.58f, size.height * 0.62f)
                            lineTo(size.width * 0.42f, size.height * 0.78f)
                            lineTo(size.width * 0.42f, size.height * 0.62f)
                            lineTo(size.width * 0.20f, size.height * 0.62f)
                            close()
                        }
                        drawPath(path, Color.White)
                    }
                }
                else -> {
                    val accentColor = MaterialTheme.colorScheme.primary
                    Canvas(modifier = Modifier.size(22.dp)) {
                        drawRoundRect(
                            color = accentColor,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        val path = Path().apply {
                            moveTo(size.width * 0.38f, size.height * 0.28f)
                            lineTo(size.width * 0.72f, size.height * 0.50f)
                            lineTo(size.width * 0.38f, size.height * 0.72f)
                            close()
                        }
                        drawPath(path, Color.White)
                    }
                }
            }
        }
    }
}

data class RoomParticipantItem(
    val id: String,
    val displayName: String,
    val username: String,
    val userCode: String,
    val isHost: Boolean = false,
    val isOnline: Boolean = true
)

/**
 * Helper to generate mock participants for room viewer list
 */
private fun getMockParticipantsForRoom(room: WatchPartyCardData): List<RoomParticipantItem> {
    val host = RoomParticipantItem(
        id = "host_${room.id}",
        displayName = room.hostName,
        username = "@${room.hostName.lowercase().replace(" ", "_")}",
        userCode = "ID: #${room.roomCode.take(4)}01",
        isHost = true,
        isOnline = room.isHostOnline
    )

    val additionalMembers = listOf(
        RoomParticipantItem(
            id = "user_kenji_${room.id}",
            displayName = "Kenji Sato",
            username = "@kenji_s",
            userCode = "ID: #92011",
            isHost = false,
            isOnline = true
        ),
        RoomParticipantItem(
            id = "user_elena_${room.id}",
            displayName = "Elena Rostova",
            username = "@elena_chill",
            userCode = "ID: #44892",
            isHost = false,
            isOnline = true
        ),
        RoomParticipantItem(
            id = "user_marcus_${room.id}",
            displayName = "Marcus Vance",
            username = "@marcus_v",
            userCode = "ID: #77319",
            isHost = false,
            isOnline = false
        ),
        RoomParticipantItem(
            id = "user_chloe_${room.id}",
            displayName = "Chloe Bennett",
            username = "@chloe_b",
            userCode = "ID: #55120",
            isHost = false,
            isOnline = true
        )
    )

    return listOf(host) + additionalMembers.take(room.currentParticipants.coerceAtLeast(1) - 1)
}

/**
 * Room Participants Bottom Sheet (Opens on clicking viewer count)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomParticipantsBottomSheet(
    room: WatchPartyCardData,
    onDismiss: () -> Unit,
    onParticipantClick: (String) -> Unit
) {
    val participants = remember(room.id) {
        getMockParticipantsForRoom(room)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header: Title + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Room Viewers (${room.currentParticipants})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = room.videoTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Participant List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(participants, key = { it.id }) { participant ->
                    ParticipantRowItem(
                        participant = participant,
                        onClick = {
                            onDismiss()
                            onParticipantClick(participant.id)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Single Participant Row Item
 */
@Composable
fun ParticipantRowItem(
    participant: RoomParticipantItem,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Avatar with online badge
                Box(
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (participant.isHost) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                else MaterialTheme.colorScheme.primaryContainer
                            )
                            .border(
                                1.5.dp,
                                if (participant.isHost) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = participant.displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (participant.isHost) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    if (participant.isOnline) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(WachyOnline)
                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .align(Alignment.BottomEnd)
                        )
                    }
                }

                // Name + Handle/User ID
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = participant.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (participant.isHost) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "HOST",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = "${participant.username} • ${participant.userCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Arrow to profile
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "View Profile",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Empty Party Rooms state
 */
@Composable
fun EmptyPartyRoomsPlaceholder(
    searchQuery: String,
    onClearSearch: () -> Unit,
    onCreateParty: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (searchQuery.isNotBlank()) Icons.Default.Search else Icons.Outlined.Tv,
            contentDescription = "No rooms",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (searchQuery.isNotBlank()) "No rooms or users found matching '$searchQuery'" else "No watch parties active right now",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (searchQuery.isNotBlank()) "Try searching for a different @username, room title, or party code." else "Be the first to host a party and invite your friends!",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (searchQuery.isNotBlank()) {
            Button(
                onClick = onClearSearch,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Clear search")
            }
        } else {
            Button(
                onClick = onCreateParty,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Start a Watch Party")
            }
        }
    }
}

/**
 * Hamburger Drawer / Bottom Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HamburgerMenuBottomSheet(
    onDismiss: () -> Unit,
    onNavigateHome: () -> Unit,
    onJoinByCode: () -> Unit,
    onNavigateGlobalChat: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateProfile: () -> Unit,
    onOpenPremium: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WachyWordmark(
                    size = WordmarkSize.Medium
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Navigation Items
            DrawerMenuItem(icon = Icons.Default.Home, title = "Home Hub", onClick = onNavigateHome)
            DrawerMenuItem(icon = Icons.Default.Pin, title = "Enter Room Code", subtitle = "Join a public or private room", onClick = onJoinByCode)
            DrawerMenuItem(icon = Icons.Default.Forum, title = "Global Chat Lounge", onClick = onNavigateGlobalChat)
            DrawerMenuItem(icon = Icons.Default.Notifications, title = "Notification Center", onClick = onNavigateNotifications)
            DrawerMenuItem(icon = Icons.Default.Person, title = "User Profile", onClick = onNavigateProfile)
            DrawerMenuItem(icon = Icons.Default.Star, title = "Wachy Premium", subtitle = "Ad-free experience", onClick = onOpenPremium)
            DrawerMenuItem(icon = Icons.Default.Settings, title = "Wachy Settings", onClick = onNavigateSettings)
        }
    }
}

@Composable
fun DrawerMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Go",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Future Premium Preview Dialog (UI Only, No payments)
 */
@Composable
fun PremiumPreviewDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Premium",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Wachy Premium",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Enjoy an ad-free watch party experience with high-fidelity audio sync and custom party badges.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Got It")
                }
            }
        }
    }
}

/**
 * Subtle moving ambient background for Wachy Home Screen:
 * - Light Mode:
 *   - Soft cream / off-white base (Color(0xFFFBFBFE))
 *   - Extremely subtle pastel ambient areas with soft lavender/purple (Color(0xFFEFEAFF))
 *   - Very subtle pastel blue (Color(0xFFE2EAFF)) and gentle warm peach (Color(0xFFFFF0EA))
 *   - Seamless radial gradient blending with zero visible edges or blobs
 * - Dark Mode:
 *   - Deep dark base (Color(0xFF0E0E12))
 *   - Very subtle deep indigo/violet atmospheric glow (Color(0xFF231A42) / Color(0xFF151B33))
 * - Performance:
 *   - Very slow, gentle drift (24s cycle) animating shader offsets on GPU
 *   - Zero expensive blur shaders or heavy rendering loops
 */
@Composable
fun HomeAmbientBackground(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme()
) {
    val infiniteTransition = rememberInfiniteTransition(label = "home_ambient_drift")
    val driftProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_drift_val"
    )

    val baseBg = if (isDark) Color(0xFF0E0E12) else Color(0xFFFBFBFE)

    Canvas(modifier = modifier.fillMaxSize()) {
        // 1. Solid base background
        drawRect(color = baseBg)

        val width = size.width
        val height = size.height

        if (isDark) {
            // Dark Mode Ambient Shaders
            // Subtle violet / indigo glow upper left
            val center1 = Offset(
                x = width * (0.20f + 0.12f * driftProgress),
                y = height * (0.15f + 0.08f * (1f - driftProgress))
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF231A42).copy(alpha = 0.55f),
                        Color(0xFF18132C).copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = center1,
                    radius = width * 0.95f
                )
            )

            // Subtle dark sapphire glow mid right
            val center2 = Offset(
                x = width * (0.82f - 0.10f * driftProgress),
                y = height * (0.60f + 0.10f * driftProgress)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF151B33).copy(alpha = 0.45f),
                        Color(0xFF0E1322).copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = center2,
                    radius = width * 1.05f
                )
            )

            // Subtle warm dark plum glow lower left
            val center3 = Offset(
                x = width * (0.35f + 0.15f * driftProgress),
                y = height * (0.85f - 0.08f * driftProgress)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF22142E).copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = center3,
                    radius = width * 0.85f
                )
            )
        } else {
            // Light Mode Ambient Shaders
            // Very soft lavender / purple ambient upper left
            val center1 = Offset(
                x = width * (0.22f + 0.14f * driftProgress),
                y = height * (0.18f + 0.10f * (1f - driftProgress))
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFEFEAFF).copy(alpha = 0.65f),
                        Color(0xFFF5F2FF).copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = center1,
                    radius = width * 0.90f
                )
            )

            // Very subtle pastel blue ambient mid right
            val center2 = Offset(
                x = width * (0.80f - 0.12f * driftProgress),
                y = height * (0.58f + 0.12f * driftProgress)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE2EAFF).copy(alpha = 0.50f),
                        Color(0xFFEFF4FF).copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = center2,
                    radius = width * 1.05f
                )
            )

            // Extremely subtle soft warm peach / cream ambient lower center
            val center3 = Offset(
                x = width * (0.40f + 0.12f * driftProgress),
                y = height * (0.82f - 0.10f * driftProgress)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF0EA).copy(alpha = 0.40f),
                        Color(0xFFFFF7F4).copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = center3,
                    radius = width * 0.85f
                )
            )
        }
    }
}

@Composable
private fun CategorySectionMarker(
    title: String,
    count: Int,
    description: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(WachyOnline)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Text(
            text = "$count Live",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun PrivateRoomCodeMatchCard(
    roomCode: String,
    onRequestJoinClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Private Room",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Private Room • $roomCode",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Password & owner approval required",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onRequestJoinClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Unlock", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PendingApprovalStatusCard(roomCode: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.HourglassTop,
                contentDescription = "Pending Approval",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pending Approval • Room $roomCode",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Waiting for owner or authorized admin approval",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun JoinRoomByCodeDialog(
    onDismiss: () -> Unit,
    onLookupCode: (String) -> String?
) {
    var codeInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter Room Code", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter a room code such as W0014 to look up a public or private room.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it.uppercase()
                        errorMessage = null
                    },
                    placeholder = { Text("e.g. W0014") },
                    singleLine = true,
                    isError = errorMessage != null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = WachyError,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = onLookupCode(codeInput)
                    if (err != null) errorMessage = err
                },
                enabled = codeInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Continue", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PrivateRoomPasswordDialog(
    roomCode: String,
    onDismiss: () -> Unit,
    onSubmitPassword: (String) -> String?
) {
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Private Room $roomCode", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter the numeric room password to submit a join request.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { raw ->
                        passwordInput = raw.filter { it.isDigit() }.take(NumericPasswordValidator.MAX_LENGTH)
                        errorMessage = null
                    },
                    label = { Text("Numeric Password") },
                    placeholder = { Text("Numbers only") },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = errorMessage != null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = WachyError,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = onSubmitPassword(passwordInput)
                    if (err != null) errorMessage = err
                },
                enabled = passwordInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Request to Join", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

