package com.wachy.ui.screens.room

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.wachy.data.model.*
import com.wachy.ui.theme.WachyError
import com.wachy.ui.theme.WachyOnline
import com.wachy.ui.theme.WachyPrimary
import com.wachy.ui.theme.WachySuccess
import com.wachy.viewmodel.HomeViewModel
import com.wachy.viewmodel.PreviewPeerOption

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

    // Silent Join: Mic is MUTED by default on room entry.
    // Do NOT trigger system microphone permission dialog on room entry or lifecycle hooks.
    var isMicMuted by remember(partyId) { mutableStateOf(true) }
    var chatDraft by remember { mutableStateOf("") }
    var isVideoSourceDialogOpen by remember { mutableStateOf(false) }
    var isManageRoomSheetOpen by remember { mutableStateOf(false) }
    var isDestroyConfirmOpen by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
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

    if (room == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Room Ended", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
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
    val pendingRequestsForRoom = uiState.joinRequests.filter {
        it.roomId == room.internalId && it.status == JoinRequestStatus.PENDING
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = room.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = WachyPrimary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = room.roomType.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WachyPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${room.privacy.displayName} • ${room.participants.size} in room",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(room.roomCode))
                                    Toast.makeText(context, "Copied code ${room.roomCode}", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = room.roomCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        homeViewModel.leaveActiveRoom()
                        onNavigateBack()
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Leave Room")
                    }
                },
                actions = {
                    if (canManageRoom) {
                        BadgedBox(
                            badge = {
                                if (pendingRequestsForRoom.isNotEmpty()) {
                                    Badge { Text("${pendingRequestsForRoom.size}") }
                                }
                            }
                        ) {
                            IconButton(onClick = { isManageRoomSheetOpen = true }) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = "Manage Room")
                            }
                        }
                    }
                    IconButton(onClick = onOpenChat) {
                        Icon(Icons.Default.Forum, contentDescription = "Global Chat")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                // 1. Primary Experience Stage (Watch Party vs Hangout)
                item(key = "room_stage") {
                    if (room.roomType == RoomType.WATCH_PARTY && room.videoSource != null) {
                        WatchPartyVideoStage(
                            videoSource = room.videoSource,
                            canManageVideo = room.canManageVideo(currentUserId),
                            onChangeVideoClick = { isVideoSourceDialogOpen = true }
                        )
                    } else {
                        HangoutRoomStage(
                            room = room,
                            canManageVideo = room.canManageVideo(currentUserId),
                            onSelectVideoClick = { isVideoSourceDialogOpen = true }
                        )
                    }
                }

                // 2. JIT Microphone Voice Controls
                item(key = "mic_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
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
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isMicMuted) WachyError.copy(alpha = 0.15f)
                                            else WachySuccess.copy(alpha = 0.15f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                        contentDescription = if (isMicMuted) "Mic Off" else "Mic On",
                                        tint = if (isMicMuted) WachyError else WachySuccess,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = if (isMicMuted) "Microphone Muted" else "Microphone Active",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isMicMuted) "Silent join • Tap to unmute" else "Voice active in room",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Button(
                                onClick = handleToggleMic,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isMicMuted) WachyPrimary else WachyError
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (isMicMuted) "Unmute Mic" else "Mute Mic",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // 3. Room Chat Section Header
                item(key = "chat_hdr") {
                    Text(
                        text = "Room Chat",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (roomMessages.isEmpty()) {
                    item(key = "chat_empty") {
                        Text(
                            text = "Say hello to everyone in the room.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(roomMessages, key = { it.id }) { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (msg.isSelf) {
                                WachyPrimary.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (msg.senderId == "system") WachyPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = msg.timestampLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Room Chat Input Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = chatDraft,
                        onValueChange = { chatDraft = it },
                        placeholder = { Text("Message room...") },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (chatDraft.isNotBlank()) {
                                homeViewModel.sendRoomChatMessage(room.internalId, chatDraft)
                                chatDraft = ""
                            }
                        },
                        enabled = chatDraft.isNotBlank()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send",
                            tint = if (chatDraft.isNotBlank()) WachyPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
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

    // Manage Room Sheet (Join Requests, Invitations, Granular Admin Permissions, Destroy Room)
    if (isManageRoomSheetOpen) {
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

    if (isDestroyConfirmOpen) {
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
private fun WatchPartyVideoStage(
    videoSource: VideoSourceMetadata,
    canManageVideo: Boolean,
    onChangeVideoClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF10101A),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1F193A), Color(0xFF0D0D16))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WachyPrimary.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = "${videoSource.platform.displayName} • Watch Party",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.PlayCircleFilled,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = videoSource.title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = videoSource.normalizedUrl,
                        color = Color.White.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (canManageVideo) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Synced playback ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    TextButton(onClick = onChangeVideoClick) {
                        Text("Change Video", color = WachyPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HangoutRoomStage(
    room: WachyRoom,
    canManageVideo: Boolean,
    onSelectVideoClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, WachyPrimary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(WachyPrimary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.HeadsetMic,
                    contentDescription = null,
                    tint = WachyPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = "Hangout Room",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Talk and chat together. No video is playing right now.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Active participant badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                room.participants.take(4).forEach { member ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(WachyOnline)
                            )
                            Text(
                                text = member.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (canManageVideo) {
                Button(
                    onClick = onSelectVideoClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WachyPrimary),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddLink,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Select Video Source", fontWeight = FontWeight.Bold)
                }
            }
        }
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

            // Pending Join Requests (Private Rooms)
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

            // Invitations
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

            // Granular Admin Permissions (Owner only)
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
