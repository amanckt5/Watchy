package com.wachy.ui.screens.chat

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.util.function.Consumer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.data.model.*
import com.wachy.navigation.Screen
import com.wachy.permission.MediaPickerHelper
import com.wachy.ui.components.WachyBottomNavigationBar
import com.wachy.ui.components.WachySubtleToastHost
import com.wachy.ui.screens.room.ChatImagePreviewDialog
import com.wachy.ui.screens.room.ChatLocalImageThumbnail
import com.wachy.ui.theme.*
import com.wachy.util.LocalMediaUtils
import com.wachy.viewmodel.DmViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class PendingDeleteTarget(
    val conversationId: String,
    val participantName: String
)

private data class PendingBlockTarget(
    val userId: String,
    val displayName: String,
    val username: String,
    val navigateBackOnConfirm: Boolean = false
)

/**
 * Circular avatar with an ultra-subtle #72B58A outer border ONLY when the user
 * is online and allows online status visibility.
 * No dot, no glow, no shadow, no animation.
 */
@Composable
fun DmAvatar(
    name: String,
    size: Dp = 48.dp,
    showOnlineRing: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "W"
    val baseModifier = Modifier
        .size(size)
        .clip(CircleShape)
        .then(
            if (showOnlineRing) {
                Modifier.border(1.25.dp, WachyPresenceOnlineRing, CircleShape)
            } else {
                Modifier
            }
        )
        .then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )

    Box(
        modifier = baseModifier
            .padding(if (showOnlineRing) 2.dp else 0.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontSize = if (size >= 56.dp) 22.sp else 17.sp
        )
    }
}

/**
 * Strictly two outgoing message statuses:
 * - SENT: single neutral grey tick
 * - READ: double blue (#2563EB) ticks
 * Never shown for incoming messages.
 */
@Composable
fun DmStatusTicks(
    status: DmMessageStatus?,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp
) {
    when (status) {
        DmMessageStatus.SENT -> Icon(
            imageVector = Icons.Default.Done,
            contentDescription = "Sent",
            tint = WachyMessageSentGrey,
            modifier = modifier.size(size)
        )
        DmMessageStatus.READ -> Icon(
            imageVector = Icons.Default.DoneAll,
            contentDescription = "Read",
            tint = WachyMessageReadBlue,
            modifier = modifier.size(size)
        )
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DmListScreen(
    dmViewModel: DmViewModel,
    onOpenConversation: (String) -> Unit,
    onOpenRequests: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onCreateParty: () -> Unit,
    showBottomNavBar: Boolean = true
) {
    val uiState by dmViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDeleteTarget by remember { mutableStateOf<PendingDeleteTarget?>(null) }
    var pendingBlockTarget by remember { mutableStateOf<PendingBlockTarget?>(null) }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
            dmViewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Chats",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Direct Messages",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    // Single unified Requests button in upper-right corner
                    TextButton(
                        onClick = onOpenRequests,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonAdd,
                            contentDescription = "Requests",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Requests",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.pendingRequestsCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                    .clip(CircleShape)
                                    .background(WachyMessageReadBlue)
                                    .padding(horizontal = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (uiState.pendingRequestsCount > 99) "99+" else uiState.pendingRequestsCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Search Conversations
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { dmViewModel.onSearchQueryChanged(it) },
                    placeholder = {
                        Text(
                            text = "Search chats or @username...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { dmViewModel.onSearchQueryChanged("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(50.dp)
                )

                val conversations = uiState.visibleConversations
                if (conversations.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 96.dp, start = 32.dp, end = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (uiState.searchQuery.isNotBlank()) Icons.Default.Search else Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (uiState.searchQuery.isNotBlank()) {
                                    "No chats matching \"${uiState.searchQuery}\""
                                } else {
                                    "No direct messages yet"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.searchQuery.isNotBlank()) {
                                    "Try a different name, @username, or keyword."
                                } else {
                                    "Accept a connection request to start messaging."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = navBarBottomInset + 104.dp)
                    ) {
                        items(conversations, key = { it.id }, contentType = { "dm_row" }) { conversation ->
                            DmConversationRow(
                                conversation = conversation,
                                onRowClick = {
                                    dmViewModel.openConversation(conversation.id)
                                    onOpenConversation(conversation.id)
                                },
                                onProfileClick = {
                                    dmViewModel.openProfile(
                                        DmContactProfile(
                                            userId = conversation.participantId,
                                            displayName = conversation.participantName,
                                            username = conversation.participantUsername,
                                            bio = conversation.participantBio,
                                            isFriend = conversation.isFriend,
                                            isOnline = conversation.isOnline,
                                            allowsOnlineStatus = conversation.participantAllowsOnlineStatus,
                                            canDirectMessage = true
                                        )
                                    )
                                },
                                onToggleMute = { dmViewModel.toggleMuteConversation(conversation.id) },
                                onRequestDelete = {
                                    pendingDeleteTarget = PendingDeleteTarget(
                                        conversationId = conversation.id,
                                        participantName = conversation.participantName
                                    )
                                }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                                modifier = Modifier.padding(start = 76.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }

            if (showBottomNavBar) {
                // Unchanged Floating Translucent Bottom Navigation Bar
                WachyBottomNavigationBar(
                    currentRoute = Screen.Chat.route,
                    onNavigateToRoute = onNavigateToRoute,
                    onCreateParty = onCreateParty,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
    WachySubtleToastHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.TopCenter)
    )
    }

    uiState.selectedProfile?.let { profile ->
        DmContactProfileDialog(
            profile = profile,
            onDismiss = { dmViewModel.dismissProfile() },
            onMessage = {
                val convId = dmViewModel.startOrOpenConversationWithFriend(profile)
                dmViewModel.dismissProfile()
                if (convId.isNotEmpty()) {
                    dmViewModel.openConversation(convId)
                    onOpenConversation(convId)
                }
            },
            onRequestBlock = {
                pendingBlockTarget = PendingBlockTarget(
                    userId = profile.userId,
                    displayName = profile.displayName,
                    username = profile.username
                )
            }
        )
    }

    pendingDeleteTarget?.let { target ->
        DeleteConversationDialog(
            target = target,
            onDismiss = { pendingDeleteTarget = null },
            onConfirmDelete = { convId, mode ->
                dmViewModel.deleteConversation(convId, mode)
                pendingDeleteTarget = null
            }
        )
    }

    pendingBlockTarget?.let { target ->
        BlockUserConfirmDialog(
            target = target,
            onDismiss = { pendingBlockTarget = null },
            onConfirmBlock = {
                dmViewModel.blockUser(target.userId, target.username)
                pendingBlockTarget = null
            }
        )
    }
}

@Composable
private fun DmConversationRow(
    conversation: DmConversation,
    onRowClick: () -> Unit,
    onProfileClick: () -> Unit,
    onToggleMute: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Profile picture (isolated clickable for profile view; subtle #72B58A ring when permitted)
        DmAvatar(
            name = conversation.participantName,
            size = 48.dp,
            showOnlineRing = conversation.shouldShowOnlineRing,
            onClick = onProfileClick
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Name + Latest Message Preview
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = conversation.participantName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (conversation.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onProfileClick)
                )
                if (conversation.isMuted) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = "Muted",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Status ticks strictly for outgoing messages
                if (conversation.isLatestOutgoing) {
                    DmStatusTicks(status = conversation.latestMessageStatus)
                }
                if (conversation.latestMessageType == DmMessageType.IMAGE) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                } else if (conversation.latestMessageType == DmMessageType.VIDEO) {
                    Icon(
                        imageVector = Icons.Outlined.Videocam,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                } else if (conversation.latestMessageType == DmMessageType.ATTACHMENT) {
                    Icon(
                        imageVector = Icons.Outlined.AttachFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                } else if (conversation.latestMessageType == DmMessageType.SCREENSHOT_EVENT) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                } else if (conversation.latestMessageType == DmMessageType.SCREEN_RECORDING_EVENT) {
                    Icon(
                        imageVector = Icons.Outlined.FiberManualRecord,
                        contentDescription = null,
                        tint = WachyError.copy(alpha = 0.8f),
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = conversation.formattedPreview,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (conversation.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (conversation.unreadCount > 0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Timestamp + Unread Badge + Overflow Menu
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = conversation.latestMessageTimeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (conversation.unreadCount > 0) {
                    WachyMessageReadBlue
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (conversation.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (conversation.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                            .clip(CircleShape)
                            .background(WachyMessageReadBlue)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Conversation actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (conversation.isMuted) "Unmute notifications" else "Mute notifications") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (conversation.isMuted) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleMute()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete chat", color = WachyError) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = WachyError
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRequestDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DmThreadScreen(
    conversationId: String,
    dmViewModel: DmViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by dmViewModel.uiState.collectAsState()
    val conversation = uiState.conversations.find { it.id == conversationId }
    val messages = uiState.messagesByConversation[conversationId] ?: emptyList()

    var inputText by remember { mutableStateOf("") }
    var topMenuExpanded by remember { mutableStateOf(false) }
    var attachmentMenuExpanded by remember { mutableStateOf(false) }
    var pendingDeleteTarget by remember { mutableStateOf<PendingDeleteTarget?>(null) }
    var pendingBlockTarget by remember { mutableStateOf<PendingBlockTarget?>(null) }
    var selectedMessageForActions by remember(conversationId) { mutableStateOf<DmMessage?>(null) }
    var previewImageUri by remember(conversationId) { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val dmImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            coroutineScope.launch {
                val cachedUri = LocalMediaUtils.copyPickedImageToCache(context, pickedUri)
                if (cachedUri != null) {
                    val label = LocalMediaUtils.resolveDisplayName(context, pickedUri, "Photo")
                    dmViewModel.sendMessage(
                        conversationId = conversationId,
                        text = "",
                        type = DmMessageType.IMAGE,
                        attachmentLabel = label,
                        mediaUri = cachedUri
                    )
                } else {
                    snackbarHostState.showSnackbar("Unable to load selected photo.")
                }
            }
        }
    }

    val dmVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            val fileName = LocalMediaUtils.resolveDisplayName(context, pickedUri, "Video")
            dmViewModel.sendMessage(
                conversationId = conversationId,
                text = fileName,
                type = DmMessageType.VIDEO,
                attachmentLabel = fileName,
                mediaUri = pickedUri.toString()
            )
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Video attached locally (upload needs backend)")
            }
        }
    }

    val dmFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { pickedUri ->
        if (pickedUri != null) {
            val fileName = LocalMediaUtils.resolveDisplayName(context, pickedUri, "Attachment")
            dmViewModel.sendMessage(
                conversationId = conversationId,
                text = fileName,
                type = DmMessageType.ATTACHMENT,
                attachmentLabel = fileName,
                mediaUri = pickedUri.toString()
            )
            coroutineScope.launch {
                snackbarHostState.showSnackbar("File attached locally (upload needs backend)")
            }
        }
    }

    LaunchedEffect(conversationId) {
        dmViewModel.openConversation(conversationId)
    }

    // Official OS-level screenshot (API 34+) and screen recording (API 35+) detection.
    // Scoped STRICTLY to 1-to-1 DM threads (never Group/Global Chat or Rooms).
    // Does NOT block capture — only records a non-deletable privacy event locally.
    val hostActivity = remember(context) { context.findDmActivity() }
    DisposableEffect(conversationId, hostActivity) {
        val activity = hostActivity
        if (activity == null) {
            return@DisposableEffect onDispose {}
        }

        val executor = ContextCompat.getMainExecutor(activity)
        var screenshotCallback: Activity.ScreenCaptureCallback? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val cb = Activity.ScreenCaptureCallback {
                dmViewModel.recordScreenCaptureEvent(conversationId, DmMessageType.SCREENSHOT_EVENT)
            }
            screenshotCallback = cb
            try {
                activity.registerScreenCaptureCallback(executor, cb)
            } catch (_: SecurityException) {
                screenshotCallback = null
            }
        }

        var recordingCallback: Consumer<Int>? = null
        var wasRecordingVisible = false
        if (Build.VERSION.SDK_INT >= 35) {
            val cb = Consumer<Int> { state ->
                val isVisibleNow = state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE
                if (isVisibleNow && !wasRecordingVisible) {
                    dmViewModel.recordScreenCaptureEvent(conversationId, DmMessageType.SCREEN_RECORDING_EVENT)
                }
                wasRecordingVisible = isVisibleNow
            }
            recordingCallback = cb
            try {
                val initialState = activity.windowManager.addScreenRecordingCallback(executor, cb)
                wasRecordingVisible = initialState == WindowManager.SCREEN_RECORDING_STATE_VISIBLE
                if (wasRecordingVisible) {
                    dmViewModel.recordScreenCaptureEvent(conversationId, DmMessageType.SCREEN_RECORDING_EVENT)
                }
            } catch (_: SecurityException) {
                recordingCallback = null
            }
        }

        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                screenshotCallback?.let { cb ->
                    try {
                        activity.unregisterScreenCaptureCallback(cb)
                    } catch (_: Exception) {
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= 35) {
                recordingCallback?.let { cb ->
                    try {
                        activity.windowManager.removeScreenRecordingCallback(cb)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            dmViewModel.clearToast()
        }
    }

    if (conversation == null) {
        LaunchedEffect(Unit) { onNavigateBack() }
        return
    }

    val openContactProfile = {
        dmViewModel.openProfile(
            DmContactProfile(
                userId = conversation.participantId,
                displayName = conversation.participantName,
                username = conversation.participantUsername,
                bio = conversation.participantBio,
                isFriend = conversation.isFriend,
                isOnline = conversation.isOnline,
                allowsOnlineStatus = conversation.participantAllowsOnlineStatus,
                canDirectMessage = true
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = openContactProfile)
                            .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        DmAvatar(
                            name = conversation.participantName,
                            size = 38.dp,
                            showOnlineRing = conversation.shouldShowOnlineRing
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = conversation.participantName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "@${conversation.participantUsername}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                if (conversation.isMuted) {
                                    Icon(
                                        imageVector = Icons.Outlined.NotificationsOff,
                                        contentDescription = "Muted",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { topMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        DropdownMenu(
                            expanded = topMenuExpanded,
                            onDismissRequest = { topMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("View profile") },
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                onClick = {
                                    topMenuExpanded = false
                                    openContactProfile()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (conversation.isMuted) "Unmute notifications" else "Mute notifications") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (conversation.isMuted) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    topMenuExpanded = false
                                    dmViewModel.toggleMuteConversation(conversation.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Block @${conversation.participantUsername}", color = WachyError) },
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = WachyError) },
                                onClick = {
                                    topMenuExpanded = false
                                    pendingBlockTarget = PendingBlockTarget(
                                        userId = conversation.participantId,
                                        displayName = conversation.participantName,
                                        username = conversation.participantUsername,
                                        navigateBackOnConfirm = true
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete chat", color = WachyError) },
                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = WachyError) },
                                onClick = {
                                    topMenuExpanded = false
                                    pendingDeleteTarget = PendingDeleteTarget(
                                        conversationId = conversation.id,
                                        participantName = conversation.participantName
                                    )
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box {
                        IconButton(onClick = { attachmentMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Outlined.AddCircleOutline,
                                contentDescription = "Send attachment",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = attachmentMenuExpanded,
                            onDismissRequest = { attachmentMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Photo from gallery") },
                                leadingIcon = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null) },
                                onClick = {
                                    attachmentMenuExpanded = false
                                    dmImagePickerLauncher.launch(MediaPickerHelper.createImageOnlyRequest())
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Video from gallery") },
                                leadingIcon = { Icon(Icons.Outlined.Videocam, contentDescription = null) },
                                onClick = {
                                    attachmentMenuExpanded = false
                                    dmVideoPickerLauncher.launch(MediaPickerHelper.createVideoOnlyRequest())
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("File / Audio") },
                                leadingIcon = { Icon(Icons.Outlined.AttachFile, contentDescription = null) },
                                onClick = {
                                    attachmentMenuExpanded = false
                                    dmFilePickerLauncher.launch(arrayOf("*/*"))
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = "Message ${conversation.participantName}...",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank()) {
                                    dmViewModel.sendMessage(conversation.id, inputText)
                                    inputText = ""
                                }
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    val canSend = inputText.isNotBlank()
                    FilledIconButton(
                        onClick = {
                            if (canSend) {
                                dmViewModel.sendMessage(conversation.id, inputText)
                                inputText = ""
                            }
                        },
                        enabled = canSend,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Start a private conversation with ${conversation.participantName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    DmMessageBubble(
                        message = msg,
                        onImageClick = { previewImageUri = it },
                        onLongPress = { selectedMessageForActions = msg }
                    )
                }
            }
        }
    }
    WachySubtleToastHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.TopCenter)
    )
    }

    uiState.selectedProfile?.let { profile ->
        DmContactProfileDialog(
            profile = profile,
            onDismiss = { dmViewModel.dismissProfile() },
            onMessage = { dmViewModel.dismissProfile() },
            onRequestBlock = {
                pendingBlockTarget = PendingBlockTarget(
                    userId = profile.userId,
                    displayName = profile.displayName,
                    username = profile.username,
                    navigateBackOnConfirm = true
                )
            }
        )
    }

    pendingDeleteTarget?.let { target ->
        DeleteConversationDialog(
            target = target,
            onDismiss = { pendingDeleteTarget = null },
            onConfirmDelete = { convId, mode ->
                dmViewModel.deleteConversation(convId, mode)
                pendingDeleteTarget = null
                onNavigateBack()
            }
        )
    }

    selectedMessageForActions?.let { targetMsg ->
        DmMessageActionsDialog(
            message = targetMsg,
            participantName = conversation.participantName,
            onDismiss = { selectedMessageForActions = null },
            onCopyText = {
                clipboardManager.setText(AnnotatedString(targetMsg.content))
                selectedMessageForActions = null
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Copied")
                }
            },
            onDeleteForMe = {
                dmViewModel.deleteMessage(
                    conversationId = conversation.id,
                    messageId = targetMsg.id,
                    mode = DmDeleteMode.CURRENT_USER_ONLY
                )
                selectedMessageForActions = null
            },
            onUnsendForBoth = {
                dmViewModel.deleteMessage(
                    conversationId = conversation.id,
                    messageId = targetMsg.id,
                    mode = DmDeleteMode.BOTH_SIDES
                )
                selectedMessageForActions = null
            }
        )
    }

    previewImageUri?.let { uriStr ->
        ChatImagePreviewDialog(
            uriString = uriStr,
            onDismiss = { previewImageUri = null }
        )
    }

    pendingBlockTarget?.let { target ->
        BlockUserConfirmDialog(
            target = target,
            onDismiss = { pendingBlockTarget = null },
            onConfirmBlock = {
                dmViewModel.blockUser(target.userId, target.username)
                pendingBlockTarget = null
                if (target.navigateBackOnConfirm) {
                    onNavigateBack()
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DmMessageBubble(
    message: DmMessage,
    onImageClick: (String) -> Unit = {},
    onLongPress: () -> Unit = {}
) {
    // Permanent, non-deletable privacy event pill (no long-press delete/unsend menu)
    if (message.isProtectedSystemEvent) {
        val isRecording = message.type == DmMessageType.SCREEN_RECORDING_EVENT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Outlined.FiberManualRecord else Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = if (isRecording) WachyError else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${message.content} · ${message.timestampLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isOutgoing) Alignment.End else Alignment.Start
    ) {
        val bubbleShape = if (message.isOutgoing) {
            RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
        } else {
            RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
        }
        val bubbleColor = if (message.isOutgoing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
        val textColor = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.onSurface

        Surface(
            shape = bubbleShape,
            color = bubbleColor,
            modifier = Modifier
                .widthIn(max = 285.dp)
                .clip(bubbleShape)
                .combinedClickable(
                    onClick = {
                        if (message.type == DmMessageType.IMAGE && !message.mediaUri.isNullOrBlank()) {
                            onImageClick(message.mediaUri)
                        }
                    },
                    onLongClick = onLongPress
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.type == DmMessageType.IMAGE && !message.mediaUri.isNullOrBlank()) {
                    ChatLocalImageThumbnail(
                        uriString = message.mediaUri,
                        onClick = { onImageClick(message.mediaUri) },
                        onLongClick = onLongPress
                    )
                    if (!message.attachmentLabel.isNullOrBlank() && message.attachmentLabel != "Photo") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = message.attachmentLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (message.type != DmMessageType.TEXT) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = when (message.type) {
                                DmMessageType.IMAGE -> Icons.Outlined.PhotoCamera
                                DmMessageType.VIDEO -> Icons.Outlined.Videocam
                                DmMessageType.ATTACHMENT -> Icons.Outlined.AttachFile
                                DmMessageType.TEXT -> Icons.Outlined.Chat
                                DmMessageType.SCREENSHOT_EVENT -> Icons.Outlined.PhotoCamera
                                DmMessageType.SCREEN_RECORDING_EVENT -> Icons.Outlined.FiberManualRecord
                            },
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = formatDmPreview(message.type, message.content, message.attachmentLabel),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = textColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = message.timestampLabel,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
            if (message.isOutgoing) {
                DmStatusTicks(status = message.status, size = 13.dp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DmRequestsScreen(
    dmViewModel: DmViewModel,
    onNavigateBack: () -> Unit,
    onOpenConversation: (String) -> Unit
) {
    val uiState by dmViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingBlockTarget by remember { mutableStateOf<PendingBlockTarget?>(null) }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
            dmViewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Connection Requests",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.connectionRequests.size} pending",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Text(
                text = "Accepting a request makes you friends and unlocks direct messaging.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (uiState.connectionRequests.isEmpty()) {
                RequestsEmptyState(
                    title = "No pending requests",
                    subtitle = "Incoming connection requests will appear here."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.connectionRequests, key = { it.id }) { req ->
                        ConnectionRequestCard(
                            request = req,
                            onProfileClick = {
                                dmViewModel.openProfile(
                                    DmContactProfile(
                                        userId = req.senderId,
                                        displayName = req.displayName,
                                        username = req.username,
                                        bio = req.bio,
                                        isFriend = uiState.friendIds.contains(req.senderId),
                                        isOnline = req.isOnline,
                                        allowsOnlineStatus = req.allowsOnlineStatus,
                                        canDirectMessage = uiState.friendIds.contains(req.senderId)
                                    )
                                )
                            },
                            onAccept = { dmViewModel.acceptConnectionRequest(req.id) },
                            onDecline = { dmViewModel.declineConnectionRequest(req.id) },
                            onRequestBlock = {
                                pendingBlockTarget = PendingBlockTarget(
                                    userId = req.senderId,
                                    displayName = req.displayName,
                                    username = req.username
                                )
                            }
                        )
                    }
                }
            }
        }
    }
    WachySubtleToastHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.TopCenter)
    )
    }

    uiState.selectedProfile?.let { profile ->
        DmContactProfileDialog(
            profile = profile,
            onDismiss = { dmViewModel.dismissProfile() },
            onMessage = {
                val convId = dmViewModel.startOrOpenConversationWithFriend(profile)
                dmViewModel.dismissProfile()
                if (convId.isNotEmpty()) {
                    onOpenConversation(convId)
                }
            },
            onRequestBlock = {
                pendingBlockTarget = PendingBlockTarget(
                    userId = profile.userId,
                    displayName = profile.displayName,
                    username = profile.username
                )
            }
        )
    }

    pendingBlockTarget?.let { target ->
        BlockUserConfirmDialog(
            target = target,
            onDismiss = { pendingBlockTarget = null },
            onConfirmBlock = {
                dmViewModel.blockUser(target.userId, target.username)
                pendingBlockTarget = null
            }
        )
    }
}

@Composable
private fun ConnectionRequestCard(
    request: ConnectionRequest,
    onProfileClick: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onRequestBlock: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                DmAvatar(
                    name = request.displayName,
                    size = 44.dp,
                    showOnlineRing = request.shouldShowOnlineRing,
                    onClick = onProfileClick
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable(onClick = onProfileClick)
                    )
                    Text(
                        text = "@${request.username} · ${request.requestedAtLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!request.introMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "\"${request.introMessage}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAccept,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Accept", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onDecline,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Decline", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onRequestBlock,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, WachyError.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Block", fontSize = 12.sp, color = WachyError)
                }
            }
        }
    }
}

@Composable
private fun RequestsEmptyState(
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.MarkEmailRead,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DmContactProfileDialog(
    profile: DmContactProfile,
    onDismiss: () -> Unit,
    onMessage: () -> Unit,
    onRequestBlock: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                DmAvatar(
                    name = profile.displayName,
                    size = 64.dp,
                    showOnlineRing = profile.shouldShowOnlineRing
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "@${profile.username}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = profile.bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Connection",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (profile.isFriend) "Friends" else "Not connected",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            if (profile.canDirectMessage || profile.isFriend) {
                Button(
                    onClick = onMessage,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Message")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onRequestBlock) {
                Text("Block", color = WachyError)
            }
        }
    )
}

@Composable
private fun DeleteConversationDialog(
    target: PendingDeleteTarget,
    onDismiss: () -> Unit,
    onConfirmDelete: (String, DmDeleteMode) -> Unit
) {
    var deleteForBothSides by remember(target.conversationId) { mutableStateOf(false) }
    var isCountingDown by remember(target.conversationId) { mutableStateOf(false) }
    var countdownSeconds by remember(target.conversationId) { mutableIntStateOf(3) }
    var hasExecuted by remember(target.conversationId) { mutableStateOf(false) }

    LaunchedEffect(isCountingDown, target.conversationId) {
        if (isCountingDown) {
            for (sec in 3 downTo 1) {
                countdownSeconds = sec
                delay(1000L)
            }
            if (!hasExecuted) {
                hasExecuted = true
                val mode = if (deleteForBothSides) {
                    DmDeleteMode.BOTH_SIDES
                } else {
                    DmDeleteMode.CURRENT_USER_ONLY
                }
                onConfirmDelete(target.conversationId, mode)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Delete conversation?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !isCountingDown) {
                            deleteForBothSides = !deleteForBothSides
                        }
                        .padding(vertical = 2.dp)
                ) {
                    Checkbox(
                        checked = deleteForBothSides,
                        onCheckedChange = { checked ->
                            if (!isCountingDown) deleteForBothSides = checked
                        },
                        enabled = !isCountingDown
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Also delete for both sides",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (deleteForBothSides) {
                            "Both sides: Deletes this conversation and its message history for both you and ${target.participantName}."
                        } else {
                            "Your side only: Removes this conversation from your DM list. ${target.participantName}'s copy remains unaffected."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                if (isCountingDown) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WachyError.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, WachyError.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (deleteForBothSides) {
                                    "Selected: Delete for both sides"
                                } else {
                                    "Selected: Delete from your side only"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = WachyError
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Deleting in ${countdownSeconds}s... Tap Cancel to stop.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = WachyError
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isCountingDown) {
                        isCountingDown = true
                    }
                },
                enabled = !isCountingDown,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WachyError,
                    disabledContainerColor = WachyError.copy(alpha = 0.5f)
                )
            ) {
                Text(
                    text = if (isCountingDown) "Deleting (${countdownSeconds}s)" else "Delete",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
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
private fun DmMessageActionsDialog(
    message: DmMessage,
    participantName: String,
    onDismiss: () -> Unit,
    onCopyText: () -> Unit,
    onDeleteForMe: () -> Unit,
    onUnsendForBoth: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (message.isOutgoing) "Your message" else "Message from $participantName",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = formatDmPreview(message.type, message.content, message.attachmentLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                if (message.type == DmMessageType.TEXT && message.content.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onCopyText)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Copy text",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onDeleteForMe)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Delete for me",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Removes only from your chat",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onUnsendForBoth)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        tint = WachyError,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Unsend for both sides",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = WachyError
                        )
                        Text(
                            text = if (message.isOutgoing) {
                                "Removes for you and $participantName"
                            } else {
                                "Removes their message for both phones"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun BlockUserConfirmDialog(
    target: PendingBlockTarget,
    onDismiss: () -> Unit,
    onConfirmBlock: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Block ${target.displayName}?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = "Blocking @${target.username} removes your friendship, stops all direct messages, and prevents them from joining or interacting in your watch parties.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmBlock,
                colors = ButtonDefaults.buttonColors(containerColor = WachyError)
            ) {
                Text("Block", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private tailrec fun Context.findDmActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findDmActivity()
    else -> null
}
