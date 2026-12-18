package com.wachy.ui.screens.room

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.wachy.data.model.*
import com.wachy.ui.theme.WachyError
import com.wachy.ui.theme.WachyPrimary
import com.wachy.ui.theme.WachySuccess
import com.wachy.viewmodel.HomeViewModel
import com.wachy.viewmodel.PreviewPeerOption
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchRoomScreen(
    partyId: String,
    homeViewModel: HomeViewModel,
    onOpenChat: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val uiState by homeViewModel.uiState.collectAsState()
    val room = uiState.getRoomById(partyId)
    val roomMessages = uiState.roomChatMessagesByRoomId[partyId].orEmpty()

    // Silent Join: Mic is ALWAYS muted on room entry.
    // Do NOT trigger microphone permission prompts on entry or lifecycle transitions.
    var isMicMuted by remember(partyId) { mutableStateOf(true) }
    var isRoomAudioMuted by remember(partyId) { mutableStateOf(false) }

    // Always-on low-latency voice activity & cinema playback states
    var voiceTick by remember(partyId) { mutableIntStateOf(0) }
    var isMockPlaying by remember(partyId) { mutableStateOf(true) }
    var mockProgressFraction by remember(partyId) { mutableFloatStateOf(0.18f) }
    var isVideoFullscreen by remember(partyId) { mutableStateOf(false) }
    var isNoDisturbance by remember(partyId) { mutableStateOf(false) }
    var isChatPanelOpen by remember(partyId) { mutableStateOf(true) }

    var chatDraft by remember { mutableStateOf("") }
    var isVideoSourceDialogOpen by remember { mutableStateOf(false) }
    var isManageRoomSheetOpen by remember { mutableStateOf(false) }
    var isParticipantsSheetOpen by remember { mutableStateOf(false) }
    var isRoomInfoSheetOpen by remember { mutableStateOf(false) }
    var isLeaveConfirmOpen by remember { mutableStateOf(false) }
    var isDestroyConfirmOpen by remember { mutableStateOf(false) }

    val activity = remember(context) { context.findActivity() }
    LaunchedEffect(isVideoFullscreen) {
        val window = activity?.window
        if (activity != null && window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isVideoFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(activity) {
        onDispose {
            val window = activity?.window
            if (activity != null && window != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            voiceTick = 0
            isMicMuted = false
            Toast.makeText(context, "Microphone unmuted - Voice active", Toast.LENGTH_SHORT).show()
        } else {
            isMicMuted = true
            Toast.makeText(
                context,
                "Microphone permission is required to speak in party rooms.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val handleToggleMic = {
        if (isMicMuted) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (hasPermission) {
                voiceTick = 0
                isMicMuted = false
                Toast.makeText(context, "Microphone unmuted - Voice active", Toast.LENGTH_SHORT).show()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            isMicMuted = true
            Toast.makeText(context, "Microphone muted", Toast.LENGTH_SHORT).show()
        }
    }

    // Fast lifecycle-scoped voice activity ticker (always enabled, low latency)
    LaunchedEffect(partyId) {
        while (true) {
            delay(420L)
            voiceTick = (voiceTick + 1) % 1000
        }
    }

    // Bounded lifecycle-scoped mock playback progress ticker (UI preview only; no real streaming)
    LaunchedEffect(partyId, room?.roomType, isMockPlaying) {
        if (room?.roomType != RoomType.WATCH_PARTY || !isMockPlaying) return@LaunchedEffect
        while (true) {
            delay(1000L)
            mockProgressFraction = if (mockProgressFraction >= 0.995f) 0f else mockProgressFraction + 0.002f
        }
    }

    // Exit fullscreen first on Back, otherwise show intentional Leave confirmation
    BackHandler(enabled = isVideoFullscreen || room != null) {
        if (isVideoFullscreen) {
            isVideoFullscreen = false
        } else {
            isLeaveConfirmOpen = true
        }
    }

    if (room == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Room Ended", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MeetingRoom,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "This room has ended or is no longer active.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onNavigateBack,
                    colors = ButtonDefaults.buttonColors(containerColor = WachyPrimary)
                ) {
                    Text("Back to Home")
                }
            }
        }
        return
    }

    val currentUserId = uiState.currentUserId
    val isOwner = room.isOwner(currentUserId)
    val canManageRoom = isOwner ||
        room.canApproveJoinRequests(currentUserId) ||
        room.canInviteUsers(currentUserId)
    val canManageVideo = room.canManageVideo(currentUserId)
    val pendingRequestsForRoom = uiState.joinRequests.filter {
        it.roomId == room.internalId && it.status == JoinRequestStatus.PENDING
    }

    // Derive independent per-participant voice activity (always enabled, responsive):
    // - Current user starts speaking immediately when !isMicMuted (voiceTick = 0 on unmute)
    // - Silent unmuted peers or muted peers show NO ring animation
    val voiceStatesByUserId = remember(
        room.participants,
        currentUserId,
        isMicMuted,
        voiceTick
    ) {
        val otherPeers = room.participants.filter { it.userId != currentUserId }
        val phraseTick = voiceTick / 3
        buildMap {
            room.participants.forEach { member ->
                if (member.userId == currentUserId) {
                    val selfSpeaking = !isMicMuted && (voiceTick % 4 != 3)
                    put(
                        member.userId,
                        RoomParticipantVoiceState(
                            isMicMuted = isMicMuted,
                            isSpeaking = selfSpeaking,
                            audioLevel = if (selfSpeaking) 0.78f else 0f
                        )
                    )
                } else {
                    val peerIdx = otherPeers.indexOfFirst { it.userId == member.userId }.coerceAtLeast(0)
                    val isPeerMuted = peerIdx % 4 == 3
                    val activeSpeakerSlotA = if (otherPeers.isNotEmpty()) phraseTick % otherPeers.size else -1
                    val activeSpeakerSlotB = if (otherPeers.size > 2) (phraseTick + 2) % otherPeers.size else -1
                    val isPeerSpeaking = !isPeerMuted &&
                        (peerIdx == activeSpeakerSlotA || peerIdx == activeSpeakerSlotB)

                    val level = if (isPeerSpeaking) {
                        if (peerIdx == activeSpeakerSlotA) 0.86f else 0.6f
                    } else {
                        0f
                    }

                    put(
                        member.userId,
                        RoomParticipantVoiceState(
                            isMicMuted = isPeerMuted,
                            isSpeaking = isPeerSpeaking,
                            audioLevel = level
                        )
                    )
                }
            }
        }
    }

    val handleWaveParticipant: (RoomParticipant) -> Unit = { member ->
        homeViewModel.recordRandomRoomInteraction(
            roomId = room.internalId,
            participant = member,
            actionLabel = "Waved in ${room.title}"
        )
        Toast.makeText(context, "Waved to ${member.displayName}", Toast.LENGTH_SHORT).show()
    }

    val handleCopyRoomCode = {
        clipboardManager.setText(AnnotatedString(room.roomCode))
        Toast.makeText(context, "Copied code ${room.roomCode}", Toast.LENGTH_SHORT).show()
    }

    val isHangout = room.roomType == RoomType.HANGOUT || room.videoSource == null
    val effectiveFullscreen = !isHangout && isVideoFullscreen

    LaunchedEffect(isHangout) {
        if (isHangout && isVideoFullscreen) {
            isVideoFullscreen = false
        }
    }

    val handleSendRoomChat = {
        if (chatDraft.isNotBlank()) {
            homeViewModel.sendRoomChatMessage(room.internalId, chatDraft)
            chatDraft = ""
            if (!isHangout && !isChatPanelOpen && !effectiveFullscreen) {
                isChatPanelOpen = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (effectiveFullscreen) androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.background)
    ) {
        if (!effectiveFullscreen) {
            WachyRoomTopHeader(
                room = room,
                canManageRoom = canManageRoom,
                pendingRequestsCount = pendingRequestsForRoom.size,
                onCopyCode = handleCopyRoomCode,
                onOpenManageRoom = { isManageRoomSheetOpen = true },
                onOpenRoomInfo = { isRoomInfoSheetOpen = true },
                onOpenParticipantsSheet = { isParticipantsSheetOpen = true },
                onRequestLeave = { isLeaveConfirmOpen = true }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (isHangout) {
                HangoutRoomContent(
                    room = room,
                    chatMessages = roomMessages,
                    canManageVideo = canManageVideo,
                    onSelectVideoSource = { isVideoSourceDialogOpen = true },
                    onOpenParticipantsSheet = { isParticipantsSheetOpen = true }
                )
            } else {
                WatchPartyRoomContent(
                    room = room,
                    currentUserId = currentUserId,
                    voiceStatesByUserId = voiceStatesByUserId,
                    isRoomAudioMuted = isRoomAudioMuted,
                    isMockPlaying = isMockPlaying,
                    mockProgressFraction = mockProgressFraction,
                    isVideoFullscreen = effectiveFullscreen,
                    isNoDisturbance = isNoDisturbance,
                    isChatPanelOpen = isChatPanelOpen,
                    chatMessages = roomMessages,
                    chatDraft = chatDraft,
                    onChatDraftChange = { chatDraft = it },
                    onSendChat = handleSendRoomChat,
                    canManageVideo = canManageVideo,
                    onToggleMockPlayPause = { isMockPlaying = !isMockPlaying },
                    onSeekMockProgress = { mockProgressFraction = it.coerceIn(0f, 1f) },
                    onToggleRoomAudio = {
                        isRoomAudioMuted = !isRoomAudioMuted
                        Toast.makeText(
                            context,
                            if (isRoomAudioMuted) "Room audio muted" else "Room audio active",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onSetVideoFullscreen = { isVideoFullscreen = it },
                    onToggleNoDisturbance = { isNoDisturbance = !isNoDisturbance },
                    onToggleChatPanel = { isChatPanelOpen = !isChatPanelOpen },
                    onChangeVideoSource = { isVideoSourceDialogOpen = true },
                    onWaveParticipant = handleWaveParticipant,
                    onOpenParticipantsSheet = { isParticipantsSheetOpen = true }
                )
            }
        }

        if (!effectiveFullscreen) {
            WachyRoomBottomBar(
                chatDraft = chatDraft,
                onChatDraftChange = { chatDraft = it },
                onSendChat = handleSendRoomChat,
                showComposer = isHangout || isChatPanelOpen,
                isMicMuted = isMicMuted,
                isRoomAudioMuted = isRoomAudioMuted,
                isChatVisible = isHangout || isChatPanelOpen,
                onToggleMic = handleToggleMic,
                onToggleRoomAudio = {
                    isRoomAudioMuted = !isRoomAudioMuted
                    Toast.makeText(
                        context,
                        if (isRoomAudioMuted) "Room audio muted" else "Room audio active",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onToggleChat = {
                    if (!isHangout) {
                        isChatPanelOpen = !isChatPanelOpen
                    } else {
                        Toast.makeText(context, "Room chat is active above", Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenRoomInfo = { isRoomInfoSheetOpen = true },
                onRequestLeave = { isLeaveConfirmOpen = true }
            )
        }
    }

    // Participants Drawer / Sheet (with Wave -> Recent People tracking)
    if (isParticipantsSheetOpen) {
        RoomParticipantsBottomSheet(
            room = room,
            currentUserId = currentUserId,
            voiceStatesByUserId = voiceStatesByUserId,
            isRoomAudioMuted = isRoomAudioMuted,
            onWaveParticipant = handleWaveParticipant,
            onDismiss = { isParticipantsSheetOpen = false }
        )
    }

    // Read-Only Room Info Sheet (for all participants)
    if (isRoomInfoSheetOpen) {
        RoomInfoBottomSheet(
            room = room,
            onCopyCode = handleCopyRoomCode,
            onDismiss = { isRoomInfoSheetOpen = false }
        )
    }

    // Intentional Leave Room Confirmation
    if (isLeaveConfirmOpen) {
        LeaveRoomConfirmDialog(
            roomTitle = room.title,
            isOwner = isOwner,
            onConfirmLeave = {
                isLeaveConfirmOpen = false
                homeViewModel.leaveActiveRoom()
                onNavigateBack()
            },
            onDismiss = { isLeaveConfirmOpen = false }
        )
    }

    // Select / Replace Video Source Dialog (Transition Hangout -> Watch Party in-place)
    if (isVideoSourceDialogOpen) {
        SelectVideoSourceDialog(
            initialUrl = room.videoSource?.rawUrl ?: "",
            onDismiss = { isVideoSourceDialogOpen = false },
            onConfirmVideo = { url ->
                val res = homeViewModel.transitionHangoutToWatchParty(room.internalId, url)
                res.onSuccess {
                    isVideoSourceDialogOpen = false
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Invalid link", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Manage Room Sheet (Strict Permission Gating: Owner / Join-Approver / Inviter only)
    if (isManageRoomSheetOpen && canManageRoom) {
        ManageRoomBottomSheet(
            room = room,
            currentUserId = currentUserId,
            joinRequests = pendingRequestsForRoom,
            invitations = uiState.invitations.filter {
                it.roomId == room.internalId && it.status == InvitationStatus.PENDING
            },
            peers = homeViewModel.peerDirectory,
            onDismiss = { isManageRoomSheetOpen = false },
            onApproveRequest = { homeViewModel.approveJoinRequest(it) },
            onRejectRequest = { homeViewModel.rejectJoinRequest(it) },
            onSimulateRequest = { homeViewModel.simulateIncomingJoinRequestForRoom(room.internalId) },
            onSendInvite = { peer -> homeViewModel.sendRoomInvitation(room.internalId, peer) },
            onRevokeInvite = { invId -> homeViewModel.revokeRoomInvitation(invId) },
            onUpdateAdminPermissions = { peer, perms ->
                homeViewModel.assignAdminPermissions(room.internalId, peer, perms)
            },
            onRequestDestroyRoom = {
                isManageRoomSheetOpen = false
                isDestroyConfirmOpen = true
            }
        )
    }

    if (isDestroyConfirmOpen && isOwner) {
        AlertDialog(
            onDismissRequest = { isDestroyConfirmOpen = false },
            title = { Text("Destroy Room ${room.roomCode}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Closing this room ends the session for all participants, expires pending invitations and join requests, and places room code ${room.roomCode} into cooldown."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDestroyConfirmOpen = false
                        if (homeViewModel.destroyRoom(room.internalId)) {
                            onNavigateBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WachyError)
                ) {
                    Text("Destroy Room", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isDestroyConfirmOpen = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SelectVideoSourceDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirmVideo: (String) -> Unit
) {
    var linkText by remember { mutableStateOf(initialUrl) }
    val validation = remember(linkText) { VideoLinkValidator.validate(linkText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Video Source", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a supported video link to switch this room into a Watch Party without creating a new code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = linkText,
                    onValueChange = { linkText = it },
                    placeholder = { Text("Paste a playable video link") },
                    isError = validation is VideoLinkValidationResult.Invalid,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (validation is VideoLinkValidationResult.Invalid) {
                    Text(
                        text = validation.errorMessage,
                        color = WachyError,
                        style = MaterialTheme.typography.labelSmall
                    )
                } else if (validation is VideoLinkValidationResult.Valid) {
                    Text(
                        text = "${validation.metadata.platform.displayName}: ${validation.metadata.title}",
                        color = WachySuccess,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmVideo(linkText) },
                enabled = validation is VideoLinkValidationResult.Valid,
                colors = ButtonDefaults.buttonColors(containerColor = WachyPrimary)
            ) {
                Text("Start Watch Party", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageRoomBottomSheet(
    room: WachyRoom,
    currentUserId: String,
    joinRequests: List<PrivateJoinRequest>,
    invitations: List<RoomInvitation>,
    peers: List<PreviewPeerOption>,
    onDismiss: () -> Unit,
    onApproveRequest: (String) -> Unit,
    onRejectRequest: (String) -> Unit,
    onSimulateRequest: () -> Unit,
    onSendInvite: (PreviewPeerOption) -> Unit,
    onRevokeInvite: (String) -> Unit,
    onUpdateAdminPermissions: (PreviewPeerOption, RoomPermissionSet) -> Unit,
    onRequestDestroyRoom: () -> Unit
) {
    val isOwner = room.isOwner(currentUserId)
    val canApprove = room.canApproveJoinRequests(currentUserId)
    val canInvite = room.canInviteUsers(currentUserId)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Room Access & Controls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Code ${room.roomCode} • ${room.privacy.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            }

            if (canApprove) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pending Join Requests (${joinRequests.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (room.privacy == RoomPrivacyOption.PRIVATE) {
                            TextButton(onClick = onSimulateRequest) {
                                Text("Simulate Request", fontSize = 11.sp)
                            }
                        }
                    }
                }

                if (joinRequests.isEmpty()) {
                    item {
                        Text(
                            text = "No pending join requests.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(joinRequests, key = { it.id }) { req ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.requesterName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("@${req.requesterUsername}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { onRejectRequest(req.id) }) {
                                        Text("Reject", color = WachyError, fontSize = 11.sp)
                                    }
                                    Button(
                                        onClick = { onApproveRequest(req.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = WachyPrimary)
                                    ) {
                                        Text("Approve", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (canInvite) {
                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Invite Friends",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(peers.take(4), key = { "inv_peer_${it.userId}" }) { peer ->
                    val pendingInvite = invitations.firstOrNull { it.targetUserId == peer.userId }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(peer.displayName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("@${peer.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (pendingInvite != null) {
                                OutlinedButton(onClick = { onRevokeInvite(pendingInvite.id) }) {
                                    Text("Revoke", color = WachyError, fontSize = 11.sp)
                                }
                            } else {
                                Button(
                                    onClick = { onSendInvite(peer) },
                                    colors = ButtonDefaults.buttonColors(containerColor = WachyPrimary)
                                ) {
                                    Text("Invite", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (isOwner) {
                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Admin Permissions (Owner Only)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(peers.take(2), key = { "adm_${it.userId}" }) { peer ->
                    val currentAdmin = room.admins.firstOrNull { it.userId == peer.userId }
                    val perms = currentAdmin?.permissions ?: RoomPermissionSet()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${peer.displayName} (@${peer.username})",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            PermissionToggleRow(
                                label = "Approve Join Requests",
                                checked = perms.canApproveJoinRequests,
                                onCheckedChange = {
                                    onUpdateAdminPermissions(peer, perms.copy(canApproveJoinRequests = it))
                                }
                            )
                            PermissionToggleRow(
                                label = "Invite Users",
                                checked = perms.canInviteUsers,
                                onCheckedChange = {
                                    onUpdateAdminPermissions(peer, perms.copy(canInviteUsers = it))
                                }
                            )
                            PermissionToggleRow(
                                label = "Manage Video Source",
                                checked = perms.canManageVideo,
                                onCheckedChange = {
                                    onUpdateAdminPermissions(peer, perms.copy(canManageVideo = it))
                                }
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onRequestDestroyRoom,
                        colors = ButtonDefaults.buttonColors(containerColor = WachyError),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Destroy Room", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

