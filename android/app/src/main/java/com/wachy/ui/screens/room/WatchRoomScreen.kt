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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.wachy.data.model.*
import com.wachy.permission.MediaPickerHelper
import com.wachy.ui.theme.WachyError
import com.wachy.ui.theme.WachySuccess
import com.wachy.util.LocalMediaUtils
import com.wachy.viewmodel.HomeViewModel
import com.wachy.viewmodel.PreviewPeerOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

    // Hangout-only voice states (reset & released immediately in Watch Party)
    var isMicMuted by remember(partyId) { mutableStateOf(true) }
    var isVoiceAudioMuted by remember(partyId) { mutableStateOf(false) }
    var voiceTick by remember(partyId) { mutableIntStateOf(0) }

    // Watch-Party-only cinema states (stopped & released immediately in Hangout)
    var isMockPlaying by remember(partyId) { mutableStateOf(false) }
    var mockProgressFraction by remember(partyId) { mutableFloatStateOf(0.18f) }
    var isVideoSoundMuted by remember(partyId) { mutableStateOf(false) }
    var isVideoFullscreen by remember(partyId) { mutableStateOf(false) }
    var isNoDisturbance by remember(partyId) { mutableStateOf(false) }
    var isChatPanelOpen by remember(partyId) { mutableStateOf(true) }

    var chatDraft by remember { mutableStateOf("") }
    var pendingChatImageUri by remember(partyId) { mutableStateOf<String?>(null) }
    var previewImageUri by remember(partyId) { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    var isVideoSourceDialogOpen by remember { mutableStateOf(false) }
    var isRoomSettingsSheetOpen by remember { mutableStateOf(false) }
    var isParticipantsSheetOpen by remember { mutableStateOf(false) }
    var isRoomInfoSheetOpen by remember { mutableStateOf(false) }
    var isChangeRoomTypeDialogOpen by remember { mutableStateOf(false) }
    var isPrivacyPinDialogOpen by remember { mutableStateOf(false) }
    var isLeaveConfirmOpen by remember { mutableStateOf(false) }
    var isDestroyConfirmOpen by remember { mutableStateOf(false) }

    val activeRoomType = room?.roomType
    val isHangout = activeRoomType == RoomType.HANGOUT
    val effectiveFullscreen = activeRoomType == RoomType.WATCH_PARTY && isVideoFullscreen

    // Strict resource separation & cleanup whenever roomType changes
    LaunchedEffect(partyId, activeRoomType) {
        when (activeRoomType) {
            RoomType.WATCH_PARTY -> {
                // Release Hangout voice resources on entering/converting to Watch Party
                isMicMuted = true
                isVoiceAudioMuted = false
                voiceTick = 0
                isMockPlaying = true
            }
            RoomType.HANGOUT -> {
                // Release Watch Party video resources on entering/converting to Hangout
                isMockPlaying = false
                mockProgressFraction = 0f
                isVideoSoundMuted = false
                isVideoFullscreen = false
                isNoDisturbance = false
                isVideoSourceDialogOpen = false
            }
            null -> {
                isMicMuted = true
                isMockPlaying = false
                isVideoFullscreen = false
            }
        }
    }

    val currentUserId = uiState.currentUserId
    val canCurrentUserUseMic = room?.canUseMicrophone(currentUserId) == true

    // Enforce mic lock if Hangout host restricts mic or disables voice
    LaunchedEffect(canCurrentUserUseMic, isHangout) {
        if ((!isHangout || !canCurrentUserUseMic) && !isMicMuted) {
            isMicMuted = true
        }
    }

    val activity = remember(context) { context.findActivity() }
    LaunchedEffect(effectiveFullscreen) {
        val window = activity?.window
        if (activity != null && window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (effectiveFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(partyId, activity) {
        onDispose {
            isMicMuted = true
            isMockPlaying = false
            isVideoFullscreen = false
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
        if (isGranted && room?.canUseMicrophone(currentUserId) == true) {
            voiceTick = 0
            isMicMuted = false
            Toast.makeText(context, "Microphone unmuted - Voice active", Toast.LENGTH_SHORT).show()
        } else {
            isMicMuted = true
            Toast.makeText(
                context,
                "Microphone permission is required to speak in Hangout rooms.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val roomImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            coroutineScope.launch {
                val cachedUri = LocalMediaUtils.copyPickedImageToCache(context, pickedUri)
                if (cachedUri != null) {
                    pendingChatImageUri = cachedUri
                    if (!isHangout && !isChatPanelOpen && !effectiveFullscreen) {
                        isChatPanelOpen = true
                    }
                } else {
                    Toast.makeText(context, "Unable to load selected photo.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val handleToggleMic = {
        val currentRoom = room
        if (currentRoom == null || currentRoom.roomType != RoomType.HANGOUT) {
            isMicMuted = true
        } else if (!currentRoom.isVoiceEnabled) {
            Toast.makeText(context, "Voice lounge audio is currently paused by the host.", Toast.LENGTH_SHORT).show()
        } else if (!currentRoom.canUseMicrophone(currentUserId)) {
            isMicMuted = true
            Toast.makeText(context, "Participant microphones are currently locked by the host.", Toast.LENGTH_SHORT).show()
        } else if (isMicMuted) {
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

    // Voice activity ticker ONLY runs in active Hangout Rooms when voice is enabled
    LaunchedEffect(partyId, activeRoomType, room?.isVoiceEnabled) {
        if (activeRoomType != RoomType.HANGOUT || room?.isVoiceEnabled != true) return@LaunchedEffect
        while (true) {
            delay(420L)
            voiceTick = (voiceTick + 1) % 1000
        }
    }

    // Mock playback progress ticker ONLY runs in active Watch Party Rooms while playing
    LaunchedEffect(partyId, activeRoomType, isMockPlaying) {
        if (activeRoomType != RoomType.WATCH_PARTY || !isMockPlaying) return@LaunchedEffect
        while (true) {
            delay(1000L)
            mockProgressFraction = if (mockProgressFraction >= 0.995f) 0f else mockProgressFraction + 0.002f
        }
    }

    // Exit fullscreen first on Back, otherwise show intentional Leave confirmation
    BackHandler(enabled = effectiveFullscreen || room != null) {
        if (effectiveFullscreen) {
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Back to Home")
                }
            }
        }
        return
    }

    val isOwner = room.isOwner(currentUserId)
    val canApprove = room.canApproveJoinRequests(currentUserId)
    val canInvite = room.canInviteUsers(currentUserId)
    val canManageVideo = room.canManageVideo(currentUserId)
    val canControlPlayback = room.canControlPlayback(currentUserId)
    val canSendChat = room.canSendGroupChat(currentUserId)
    val canManageRoom = isOwner || canApprove || canInvite || canManageVideo
    val pendingRequestsForRoom = uiState.joinRequests.filter {
        it.roomId == room.internalId && it.status == JoinRequestStatus.PENDING
    }

    // Voice activity map exists ONLY in Hangout Rooms with voice enabled (empty in Watch Party)
    val voiceStatesByUserId = remember(
        isHangout,
        room.isVoiceEnabled,
        room.allowParticipantMic,
        room.participants,
        currentUserId,
        isMicMuted,
        voiceTick
    ) {
        if (!isHangout || !room.isVoiceEnabled) {
            emptyMap()
        } else {
            val otherPeers = room.participants.filter { it.userId != currentUserId }
            val phraseTick = voiceTick / 3
            buildMap {
                room.participants.forEach { member ->
                    if (member.userId == currentUserId) {
                        val effectiveMuted = isMicMuted || !room.canUseMicrophone(currentUserId)
                        val selfSpeaking = !effectiveMuted && (voiceTick % 4 != 3)
                        put(
                            member.userId,
                            RoomParticipantVoiceState(
                                isMicMuted = effectiveMuted,
                                isSpeaking = selfSpeaking,
                                audioLevel = if (selfSpeaking) 0.78f else 0f
                            )
                        )
                    } else {
                        val peerIdx = otherPeers.indexOfFirst { it.userId == member.userId }.coerceAtLeast(0)
                        val peerAllowed = member.isOwner || room.allowParticipantMic
                        val isPeerMuted = !peerAllowed || (peerIdx % 4 == 3)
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

    val handleSendRoomChat = {
        if (!canSendChat) {
            Toast.makeText(context, "Group chat is currently restricted to Host & Admins.", Toast.LENGTH_SHORT).show()
        } else if (!pendingChatImageUri.isNullOrBlank()) {
            homeViewModel.sendRoomChatImageMessage(
                roomId = room.internalId,
                imageUri = pendingChatImageUri!!,
                caption = chatDraft
            )
            pendingChatImageUri = null
            chatDraft = ""
            if (!isHangout && !isChatPanelOpen && !effectiveFullscreen) {
                isChatPanelOpen = true
            }
        } else if (chatDraft.isNotBlank()) {
            homeViewModel.sendRoomChatMessage(room.internalId, chatDraft)
            chatDraft = ""
            if (!isHangout && !isChatPanelOpen && !effectiveFullscreen) {
                isChatPanelOpen = true
            }
        }
    }

    val handlePickRoomImage = {
        if (!canSendChat) {
            Toast.makeText(context, "Group chat is currently restricted to Host & Admins.", Toast.LENGTH_SHORT).show()
        } else {
            roomImagePickerLauncher.launch(MediaPickerHelper.createImageOnlyRequest())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (effectiveFullscreen) Color.Black else MaterialTheme.colorScheme.background)
    ) {
        if (!effectiveFullscreen) {
            WachyRoomTopHeader(
                room = room,
                canManageRoom = canManageRoom,
                pendingRequestsCount = pendingRequestsForRoom.size,
                onCopyCode = handleCopyRoomCode,
                onOpenRoomSettings = { isRoomSettingsSheetOpen = true },
                onOpenRoomInfo = { isRoomInfoSheetOpen = true },
                onOpenParticipantsSheet = { isParticipantsSheetOpen = true },
                onRequestLeave = { isLeaveConfirmOpen = true }
            )
        }

        // Strict single active room experience — never keeps both room trees mounted in background
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (isHangout) {
                HangoutRoomContent(
                    room = room,
                    currentUserId = currentUserId,
                    voiceStatesByUserId = voiceStatesByUserId,
                    isVoiceAudioMuted = isVoiceAudioMuted,
                    chatMessages = roomMessages,
                    onImageClick = { previewImageUri = it }
                )
            } else {
                WatchPartyRoomContent(
                    room = room,
                    currentUserId = currentUserId,
                    isVideoSoundMuted = isVideoSoundMuted,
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
                    canControlPlayback = canControlPlayback,
                    canSendChat = canSendChat,
                    onPlaybackRestricted = {
                        Toast.makeText(
                            context,
                            "Only Host & authorized video admins can control playback.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onToggleMockPlayPause = { isMockPlaying = !isMockPlaying },
                    onSeekMockProgress = { mockProgressFraction = it.coerceIn(0f, 1f) },
                    onToggleVideoSound = {
                        isVideoSoundMuted = !isVideoSoundMuted
                        Toast.makeText(
                            context,
                            if (isVideoSoundMuted) "Video muted" else "Video sound active",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onSetVideoFullscreen = { isVideoFullscreen = it },
                    onToggleNoDisturbance = { isNoDisturbance = !isNoDisturbance },
                    onToggleChatPanel = { isChatPanelOpen = !isChatPanelOpen },
                    onChangeVideoSource = { isVideoSourceDialogOpen = true },
                    onImageClick = { previewImageUri = it }
                )
            }
        }

        if (!effectiveFullscreen) {
            WachyRoomBottomBar(
                isHangout = isHangout,
                chatDraft = chatDraft,
                onChatDraftChange = { chatDraft = it },
                onSendChat = handleSendRoomChat,
                pendingImageUri = pendingChatImageUri,
                onPickImage = handlePickRoomImage,
                onClearPendingImage = { pendingChatImageUri = null },
                showComposer = isHangout || isChatPanelOpen,
                canSendChat = canSendChat,
                canUseMic = canCurrentUserUseMic,
                isMicMuted = isMicMuted,
                isVoiceAudioMuted = isVoiceAudioMuted,
                isChatVisible = isHangout || isChatPanelOpen,
                onToggleMic = handleToggleMic,
                onToggleVoiceAudio = {
                    isVoiceAudioMuted = !isVoiceAudioMuted
                    Toast.makeText(
                        context,
                        if (isVoiceAudioMuted) "Voice audio muted" else "Voice audio active",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onToggleChat = {
                    if (!isHangout) {
                        isChatPanelOpen = !isChatPanelOpen
                    } else {
                        Toast.makeText(context, "Group chat is active above", Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenRoomInfo = { isRoomInfoSheetOpen = true },
                onRequestLeave = { isLeaveConfirmOpen = true }
            )
        }
    }

    previewImageUri?.let { uriStr ->
        ChatImagePreviewDialog(
            uriString = uriStr,
            onDismiss = { previewImageUri = null }
        )
    }

    // Participants Drawer / Sheet
    if (isParticipantsSheetOpen) {
        RoomParticipantsBottomSheet(
            room = room,
            currentUserId = currentUserId,
            voiceStatesByUserId = voiceStatesByUserId,
            isVoiceAudioMuted = isVoiceAudioMuted,
            onWaveParticipant = handleWaveParticipant,
            onDismiss = { isParticipantsSheetOpen = false }
        )
    }

    // Read-Only Room Info Sheet (accessible to ALL participants)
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
                isMicMuted = true
                isMockPlaying = false
                isVideoFullscreen = false
                homeViewModel.leaveActiveRoom()
                onNavigateBack()
            },
            onDismiss = { isLeaveConfirmOpen = false }
        )
    }

    // Watch Party Only: Change Video Source Dialog
    if (isVideoSourceDialogOpen && !isHangout && canManageVideo) {
        UpdateWatchPartyVideoDialog(
            initialUrl = room.videoSource?.rawUrl ?: "",
            onDismiss = { isVideoSourceDialogOpen = false },
            onConfirmVideo = { url ->
                val res = homeViewModel.updateWatchPartyVideoSource(room.internalId, url)
                res.onSuccess {
                    isVideoSourceDialogOpen = false
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Invalid link", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // In-Room Settings Sheet (Strictly type-filtered & role-gated)
    if (isRoomSettingsSheetOpen) {
        RoomSettingsBottomSheet(
            room = room,
            currentUserId = currentUserId,
            joinRequests = pendingRequestsForRoom,
            invitations = uiState.invitations.filter {
                it.roomId == room.internalId && it.status == InvitationStatus.PENDING
            },
            peers = homeViewModel.peerDirectory,
            isConvertingRoomType = uiState.isConvertingRoomType,
            onDismiss = { isRoomSettingsSheetOpen = false },
            onOpenParticipants = {
                isRoomSettingsSheetOpen = false
                isParticipantsSheetOpen = true
            },
            onTogglePrivacy = {
                if (!isOwner) return@RoomSettingsBottomSheet
                if (room.privacy == RoomPrivacyOption.PUBLIC) {
                    isPrivacyPinDialogOpen = true
                } else {
                    homeViewModel.updateRoomPrivacy(room.internalId, RoomPrivacyOption.PUBLIC)
                }
            },
            onUpdateHostOnlyPlayback = { hostOnly ->
                homeViewModel.updateWatchPartySettings(room.internalId, allowHostOnlyPlayback = hostOnly)
            },
            onUpdateAllowVideoQueue = { allowQueue ->
                homeViewModel.updateWatchPartySettings(room.internalId, allowVideoQueue = allowQueue)
            },
            onOpenChangeVideo = {
                isRoomSettingsSheetOpen = false
                isVideoSourceDialogOpen = true
            },
            onUpdateAllowParticipantMic = { allowMic ->
                homeViewModel.updateHangoutSettings(room.internalId, allowParticipantMic = allowMic)
            },
            onUpdateVoiceEnabled = { enabled ->
                homeViewModel.updateHangoutSettings(room.internalId, isVoiceEnabled = enabled)
            },
            onUpdateGroupChat = { allowChat ->
                homeViewModel.updateGroupChatSetting(room.internalId, allowGroupChat = allowChat)
            },
            onApproveRequest = { homeViewModel.approveJoinRequest(it) },
            onRejectRequest = { homeViewModel.rejectJoinRequest(it) },
            onSimulateRequest = { homeViewModel.simulateIncomingJoinRequestForRoom(room.internalId) },
            onSendInvite = { peer -> homeViewModel.sendRoomInvitation(room.internalId, peer) },
            onRevokeInvite = { invId -> homeViewModel.revokeRoomInvitation(invId) },
            onUpdateAdminPermissions = { peer, perms ->
                homeViewModel.assignAdminPermissions(room.internalId, peer, perms)
            },
            onRequestChangeRoomType = {
                if (isOwner && !uiState.isConvertingRoomType) {
                    isRoomSettingsSheetOpen = false
                    isChangeRoomTypeDialogOpen = true
                }
            },
            onRequestLeaveRoom = {
                isRoomSettingsSheetOpen = false
                isLeaveConfirmOpen = true
            },
            onRequestDestroyRoom = {
                isRoomSettingsSheetOpen = false
                isDestroyConfirmOpen = true
            }
        )
    }

    // Owner-Only Change Room Type Confirmation Dialog
    if (isChangeRoomTypeDialogOpen && isOwner) {
        ChangeRoomTypeConfirmDialog(
            currentRoomType = room.roomType,
            isConverting = uiState.isConvertingRoomType,
            onDismiss = { isChangeRoomTypeDialogOpen = false },
            onConfirmConvert = { targetType, rawVideoUrl ->
                val res = homeViewModel.convertRoomType(
                    roomId = room.internalId,
                    targetRoomType = targetType,
                    rawVideoUrl = rawVideoUrl
                )
                res.onSuccess {
                    isChangeRoomTypeDialogOpen = false
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Unable to convert room type.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    // Owner-Only Private Room PIN Prompt when switching Public -> Private
    if (isPrivacyPinDialogOpen && isOwner) {
        PrivateRoomPinDialog(
            onDismiss = { isPrivacyPinDialogOpen = false },
            onConfirmPin = { pin ->
                val res = homeViewModel.updateRoomPrivacy(
                    roomId = room.internalId,
                    privacy = RoomPrivacyOption.PRIVATE,
                    numericPassword = pin
                )
                res.onSuccess {
                    isPrivacyPinDialogOpen = false
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Invalid PIN", Toast.LENGTH_SHORT).show()
                }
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
                        isMicMuted = true
                        isMockPlaying = false
                        isVideoFullscreen = false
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
private fun UpdateWatchPartyVideoDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirmVideo: (String) -> Unit
) {
    var linkText by remember { mutableStateOf(initialUrl) }
    val validation = remember(linkText) { VideoLinkValidator.validate(linkText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Video Source", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a supported playable video link for this Watch Party.",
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
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Update Video", fontWeight = FontWeight.Bold)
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
private fun ChangeRoomTypeConfirmDialog(
    currentRoomType: RoomType,
    isConverting: Boolean,
    onDismiss: () -> Unit,
    onConfirmConvert: (RoomType, String) -> Unit
) {
    val targetRoomType = if (currentRoomType == RoomType.HANGOUT) {
        RoomType.WATCH_PARTY
    } else {
        RoomType.HANGOUT
    }
    var videoUrlInput by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val validation = remember(videoUrlInput) { VideoLinkValidator.validate(videoUrlInput) }
    val needsVideo = targetRoomType == RoomType.WATCH_PARTY
    val canConfirm = !isConverting && (!needsVideo || validation is VideoLinkValidationResult.Valid)

    AlertDialog(
        onDismissRequest = { if (!isConverting) onDismiss() },
        title = {
            Text(
                text = if (needsVideo) "Switch to Watch Party?" else "Switch to Hangout Room?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (needsVideo) {
                        "Switching to a Watch Party will:\n" +
                            "• Stop and release Hangout microphone and voice controls.\n" +
                            "• Activate the Watch Party video layout and playback controls.\n" +
                            "• Keep the same room ID, code, participants, privacy, admins, and chat history."
                    } else {
                        "Switching to a Hangout Room will:\n" +
                            "• Stop video playback and release video controls.\n" +
                            "• Activate Hangout voice & microphone controls.\n" +
                            "• Keep the same room ID, code, participants, privacy, admins, and chat history."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (needsVideo) {
                    Text(
                        text = "A valid playable video link must be provided first before switching to Watch Party.",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = videoUrlInput,
                        onValueChange = {
                            videoUrlInput = it
                            localError = null
                        },
                        placeholder = { Text("Paste a playable video link") },
                        isError = validation is VideoLinkValidationResult.Invalid || localError != null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    when {
                        localError != null -> {
                            Text(
                                text = localError!!,
                                color = WachyError,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        validation is VideoLinkValidationResult.Invalid -> {
                            Text(
                                text = validation.errorMessage,
                                color = WachyError,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        validation is VideoLinkValidationResult.Valid -> {
                            Text(
                                text = "${validation.metadata.platform.displayName}: ${validation.metadata.title}",
                                color = WachySuccess,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isConverting) return@Button
                    if (needsVideo && validation !is VideoLinkValidationResult.Valid) {
                        localError = (validation as? VideoLinkValidationResult.Invalid)?.errorMessage
                            ?: "Please provide a valid video link first."
                        return@Button
                    }
                    onConfirmConvert(targetRoomType, videoUrlInput)
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = if (isConverting) "Switching..." else if (needsVideo) "Switch to Watch Party" else "Switch to Hangout",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isConverting
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PrivateRoomPinDialog(
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    val pinValidation = remember(pinInput) { NumericPasswordValidator.validate(pinInput) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Private Room PIN", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Private rooms are hidden from Discover and require a 4–8 digit numeric password plus approval.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        pinInput = raw.filter { it.isDigit() }.take(NumericPasswordValidator.MAX_LENGTH)
                    },
                    placeholder = { Text("4–8 digits (e.g. 4820)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (pinInput.isNotEmpty() && pinValidation is NumericPasswordValidationResult.Invalid) {
                    Text(
                        text = pinValidation.errorMessage,
                        color = WachyError,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmPin(pinInput) },
                enabled = pinValidation is NumericPasswordValidationResult.Valid,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Make Private", fontWeight = FontWeight.Bold)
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
private fun RoomSettingsBottomSheet(
    room: WachyRoom,
    currentUserId: String,
    joinRequests: List<PrivateJoinRequest>,
    invitations: List<RoomInvitation>,
    peers: List<PreviewPeerOption>,
    isConvertingRoomType: Boolean,
    onDismiss: () -> Unit,
    onOpenParticipants: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onUpdateHostOnlyPlayback: (Boolean) -> Unit,
    onUpdateAllowVideoQueue: (Boolean) -> Unit,
    onOpenChangeVideo: () -> Unit,
    onUpdateAllowParticipantMic: (Boolean) -> Unit,
    onUpdateVoiceEnabled: (Boolean) -> Unit,
    onUpdateGroupChat: (Boolean) -> Unit,
    onApproveRequest: (String) -> Unit,
    onRejectRequest: (String) -> Unit,
    onSimulateRequest: () -> Unit,
    onSendInvite: (PreviewPeerOption) -> Unit,
    onRevokeInvite: (String) -> Unit,
    onUpdateAdminPermissions: (PreviewPeerOption, RoomPermissionSet) -> Unit,
    onRequestChangeRoomType: () -> Unit,
    onRequestLeaveRoom: () -> Unit,
    onRequestDestroyRoom: () -> Unit
) {
    val isOwner = room.isOwner(currentUserId)
    val canApprove = room.canApproveJoinRequests(currentUserId)
    val canInvite = room.canInviteUsers(currentUserId)
    val canManageVideo = room.canManageVideo(currentUserId)
    val isWatchParty = room.roomType == RoomType.WATCH_PARTY

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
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
                            text = if (isWatchParty) "Watch Party Settings" else "Hangout Room Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Code ${room.roomCode} • ${room.privacy.displayName} • ${room.roomType.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            }

            // 1. Room Privacy
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Room Privacy: ${room.privacy.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = room.privacy.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isOwner) {
                            OutlinedButton(
                                onClick = onTogglePrivacy,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (room.privacy == RoomPrivacyOption.PUBLIC) "Make Private" else "Make Public",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Strictly Room-Type-Specific Settings
            if (isWatchParty) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Playback & Video Queue",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (isOwner) {
                                PermissionToggleRow(
                                    label = "Host & Video Admins Only Playback",
                                    checked = room.allowHostOnlyPlayback,
                                    onCheckedChange = onUpdateHostOnlyPlayback
                                )
                                PermissionToggleRow(
                                    label = "Allow Video Queue Additions",
                                    checked = room.allowVideoQueue,
                                    onCheckedChange = onUpdateAllowVideoQueue
                                )
                            } else {
                                SettingsStatusRow(
                                    label = "Who Can Play Videos",
                                    value = if (room.allowHostOnlyPlayback) "Host & Video Admins" else "Everyone"
                                )
                                SettingsStatusRow(
                                    label = "Video Queue",
                                    value = if (room.allowVideoQueue) "Open" else "Host Only"
                                )
                            }
                            if (canManageVideo) {
                                OutlinedButton(
                                    onClick = onOpenChangeVideo,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Change Video Source", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            } else {
                // Hangout Room Settings ONLY (Zero video/playback/queue options)
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Microphone & Voice",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (isOwner) {
                                PermissionToggleRow(
                                    label = "Allow Participants to Unmute Mic",
                                    checked = room.allowParticipantMic,
                                    onCheckedChange = onUpdateAllowParticipantMic
                                )
                                PermissionToggleRow(
                                    label = "Voice Lounge Audio Active",
                                    checked = room.isVoiceEnabled,
                                    onCheckedChange = onUpdateVoiceEnabled
                                )
                            } else {
                                SettingsStatusRow(
                                    label = "Microphone Access",
                                    value = if (room.allowParticipantMic) "Everyone Can Speak" else "Host Only"
                                )
                                SettingsStatusRow(
                                    label = "Voice Audio",
                                    value = if (room.isVoiceEnabled) "Active" else "Paused by Host"
                                )
                            }
                        }
                    }
                }
            }

            // 3. Group Chat Settings (Shared across both room types)
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Group Chat Settings",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (isOwner) {
                            PermissionToggleRow(
                                label = "Allow Everyone to Send Messages",
                                checked = room.allowGroupChat,
                                onCheckedChange = onUpdateGroupChat
                            )
                        } else {
                            SettingsStatusRow(
                                label = "Who Can Chat",
                                value = if (room.allowGroupChat) "Everyone" else "Host & Admins"
                            )
                        }
                    }
                }
            }

            // 4. Participant Management Quick Entry
            item {
                OutlinedButton(
                    onClick = onOpenParticipants,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.People, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Manage / View Participants (${room.participants.size})", fontWeight = FontWeight.SemiBold)
                }
            }

            // 5. Join Requests (Owner or Approve-Permitted Admin)
            if (canApprove) {
                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(4.dp))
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
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text("Approve", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Invite Friends (Owner or Invite-Permitted Admin)
            if (canInvite) {
                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(4.dp))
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
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Invite", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 7. Owner-Only Admin Permissions & Change Room Type
            if (isOwner) {
                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(4.dp))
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
                            // Video admin toggle is ONLY shown in Watch Party Rooms
                            if (isWatchParty) {
                                PermissionToggleRow(
                                    label = "Manage Video & Playback",
                                    checked = perms.canManageVideo,
                                    onCheckedChange = {
                                        onUpdateAdminPermissions(peer, perms.copy(canManageVideo = it))
                                    }
                                )
                            }
                        }
                    }
                }

                // Owner-Only Change Room Type
                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Change Room Type (Owner Only)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isWatchParty) {
                                    "Convert this Watch Party into a Hangout Room. Video playback stops and voice controls activate while keeping the same room code and members."
                                } else {
                                    "Convert this Hangout Room into a Watch Party. Mic controls stop and a playable video link will be requested while keeping the same room code and members."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onRequestChangeRoomType,
                                enabled = !isConvertingRoomType,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isWatchParty) "Switch to Hangout Room" else "Switch to Watch Party",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 8. Session Actions: Leave Room (All) & Destroy Room (Owner Only)
            item {
                HorizontalDivider()
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onRequestLeaveRoom,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, WachyError.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = null, tint = WachyError, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Leave Room", color = WachyError, fontWeight = FontWeight.Bold)
                }

                if (isOwner) {
                    Spacer(modifier = Modifier.height(8.dp))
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
private fun SettingsStatusRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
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
