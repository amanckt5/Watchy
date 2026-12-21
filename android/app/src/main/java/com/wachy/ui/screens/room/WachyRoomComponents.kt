package com.wachy.ui.screens.room

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wachy.data.model.*
import com.wachy.ui.components.WachySubtleToastHost
import com.wachy.ui.theme.WachyError
import com.wachy.ui.theme.WachySecondary
import com.wachy.ui.theme.WachySuccess
import com.wachy.util.LocalMediaUtils
import com.wachy.util.rememberLocalImageBitmap
import kotlinx.coroutines.launch
import kotlin.math.abs

private val StaticAvatarPalette = listOf(
    WachySecondary,
    Color(0xFF4F7CAC),
    Color(0xFFD97757),
    Color(0xFF2E9F7B),
    Color(0xFF8C6BB1)
)

@Composable
internal fun avatarColorForUser(userId: String): Color {
    val idx = abs(userId.hashCode()) % (StaticAvatarPalette.size + 1)
    return if (idx == 0) MaterialTheme.colorScheme.primary else StaticAvatarPalette[idx - 1]
}

internal fun initialsForName(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

/**
 * Shared Wachy participant avatar component.
 *
 * Architectural layering keeps the minimal circular speaking ring cleanly isolated from
 * future decorative avatar frames:
 *  1. [decorationFrameOverlay] (outer non-interfering frame slot for future Premium items)
 *  2. Minimal circular speaking activity ring (expands gently ONLY when [voiceState.isSpeaking] && ![voiceState.isMicMuted] && ![isRoomAudioMuted])
 *  3. Core avatar circle + compact muted mic / host indicator
 */
@Composable
fun WachyParticipantAvatar(
    participant: RoomParticipant,
    voiceState: RoomParticipantVoiceState,
    isCurrentUser: Boolean,
    isRoomAudioMuted: Boolean,
    avatarSize: Dp,
    modifier: Modifier = Modifier,
    showVoiceIndicators: Boolean = true,
    decorationFrameOverlay: (@Composable BoxScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val isActivelySpeaking = showVoiceIndicators &&
        voiceState.isSpeaking &&
        !voiceState.isMicMuted &&
        !isRoomAudioMuted
    val intensity = if (isActivelySpeaking) voiceState.audioLevel.coerceIn(0.25f, 1f) else 0f

    // Immediate, crisp speaking response ONLY in active Hangout speakers.
    // Watch Party avatars and silent Hangout members run zero animations.
    val breathProgress by if (isActivelySpeaking) {
        val infiniteTransition = rememberInfiniteTransition(label = "wachy_speaking_${participant.userId}")
        infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wachy_speaking_pulse"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val ringAlpha by animateFloatAsState(
        targetValue = if (isActivelySpeaking) (0.72f + 0.28f * intensity) else 0f,
        animationSpec = tween(durationMillis = 80),
        label = "ring_alpha"
    )

    val ringExpansionDp by animateDpAsState(
        targetValue = if (isActivelySpeaking) {
            (1.5f + (4.2f * intensity) + (1.0f * intensity * breathProgress)).dp
        } else {
            0.dp
        },
        animationSpec = tween(durationMillis = 80),
        label = "ring_expansion"
    )

    val ringColor = if (isCurrentUser) WachySecondary else MaterialTheme.colorScheme.primary
    val outerContainerSize = avatarSize + 12.dp
    val accentBg = avatarColorForUser(participant.userId)

    Box(
        modifier = modifier
            .size(outerContainerSize)
            .then(
                if (onClick != null) {
                    Modifier.clip(CircleShape).clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Minimal circular speaking activity ring (Hangout only; hidden in Watch Party)
        if (showVoiceIndicators) {
            val idleBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = if (isActivelySpeaking) 2.5.dp.toPx() else 1.dp.toPx()
                val baseRadius = (avatarSize.toPx() / 2f) + 2.dp.toPx()
                val targetRadius = baseRadius + ringExpansionDp.toPx()
                if (isActivelySpeaking) {
                    drawCircle(
                        color = ringColor.copy(alpha = ringAlpha),
                        radius = targetRadius,
                        style = Stroke(width = strokePx)
                    )
                } else {
                    drawCircle(
                        color = idleBorderColor,
                        radius = baseRadius,
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }

        // Layer 2: Future-ready decorative frame boundary (null by default)
        if (decorationFrameOverlay != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                decorationFrameOverlay()
            }
        }

        // Layer 3: Core circular avatar
        Box(
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accentBg.copy(alpha = 0.92f),
                            accentBg.copy(alpha = 0.68f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialsForName(participant.displayName),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = when {
                    avatarSize >= 76.dp -> 24.sp
                    avatarSize >= 58.dp -> 18.sp
                    else -> 14.sp
                }
            )
        }

        // Subtle Host Crown marker at top-right when room owner
        if (participant.isOwner) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(if (avatarSize >= 64.dp) 22.dp else 18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Room Host",
                        tint = Color.White,
                        modifier = Modifier.size(if (avatarSize >= 64.dp) 12.dp else 10.dp)
                    )
                }
            }
        }

        // Subtle mic-muted indicator at bottom-right ONLY in Hangout voice rooms
        if (showVoiceIndicators && voiceState.isMicMuted) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(if (avatarSize >= 64.dp) 22.dp else 18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MicOff,
                        contentDescription = "Muted",
                        tint = WachyError,
                        modifier = Modifier.size(if (avatarSize >= 64.dp) 12.dp else 10.dp)
                    )
                }
            }
        }
    }
}

/**
 * Shared compact top header for both Hangout and Watch Party rooms.
 * Displays In-Room Settings (gear icon) and People button (with participant count).
 */
@Composable
fun WachyRoomTopHeader(
    room: WachyRoom,
    canManageRoom: Boolean,
    pendingRequestsCount: Int,
    onCopyCode: () -> Unit,
    onOpenRoomSettings: () -> Unit,
    onOpenRoomInfo: () -> Unit,
    onOpenParticipantsSheet: () -> Unit,
    onRequestLeave: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onRequestLeave,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Leave Room",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val typeLabel = if (room.roomType == RoomType.WATCH_PARTY) "Watch Party" else "Hangout"
                        Text(
                            text = "$typeLabel · ${room.privacy.displayName} · ${room.participants.size} inside",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "#${room.roomCode}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(onClick = onCopyCode)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                BadgedBox(
                    badge = {
                        if (canManageRoom && pendingRequestsCount > 0) {
                            Badge(containerColor = WachyError) {
                                Text("$pendingRequestsCount", fontSize = 10.sp)
                            }
                        }
                    }
                ) {
                    IconButton(onClick = onOpenRoomSettings, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Room Settings",
                            tint = if (canManageRoom) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onOpenRoomInfo, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Room Info",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                BadgedBox(
                    badge = {
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = "${room.participants.size}",
                                fontSize = 10.sp,
                                color = Color.White
                            )
                        }
                    }
                ) {
                    IconButton(onClick = onOpenParticipantsSheet, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.People,
                            contentDescription = "Participants",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        }
    }
}

/**
 * Room Type 1: HANGOUT ROOM — Conversation-only social lounge.
 * Shows compact "On Mic" speaker seats ONLY for participants who currently have their mic on
 * (all listeners remain accessible via the top-right People button).
 * Zero video player, playback, or queue UI.
 */
@Composable
fun HangoutRoomContent(
    room: WachyRoom,
    currentUserId: String,
    voiceStatesByUserId: Map<String, RoomParticipantVoiceState>,
    isVoiceAudioMuted: Boolean,
    chatMessages: List<RoomChatMessage>,
    onImageClick: (String) -> Unit,
    onMicSeatClick: (RoomParticipant) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val seatedSpeakers = remember(room.participants, voiceStatesByUserId, currentUserId, room.isVoiceEnabled) {
        if (!room.isVoiceEnabled) {
            emptyList()
        } else {
            room.participants
                .filter { member ->
                    val st = voiceStatesByUserId[member.userId]
                    st != null && !st.isMicMuted
                }
                .sortedWith(
                    compareByDescending<RoomParticipant> { it.userId == currentUserId }
                        .thenByDescending { voiceStatesByUserId[it.userId]?.isSpeaking == true }
                        .thenByDescending { it.isOwner }
                )
        }
    }
    val speakingCount = remember(seatedSpeakers, voiceStatesByUserId, isVoiceAudioMuted, room.isVoiceEnabled) {
        if (!room.isVoiceEnabled || isVoiceAudioMuted) 0
        else seatedSpeakers.count { member ->
            voiceStatesByUserId[member.userId]?.isSpeaking == true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Cozy Speaker Seats Stage — shows ONLY people currently ON MIC
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (room.isVoiceEnabled && !isVoiceAudioMuted) Icons.Outlined.GraphicEq else Icons.Outlined.MicOff,
                            contentDescription = null,
                            tint = if (speakingCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                !room.isVoiceEnabled -> "Mic Stage · Paused by host"
                                isVoiceAudioMuted -> "Mic Stage · Audio muted"
                                speakingCount > 0 -> "On Mic · ${seatedSpeakers.size} seated ($speakingCount speaking)"
                                seatedSpeakers.isNotEmpty() -> "On Mic · ${seatedSpeakers.size} seated"
                                else -> "On Mic · No active speakers"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (room.isVoiceEnabled) {
                    if (seatedSpeakers.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MicNone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Mic seats are open — tap Mic below to speak.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(seatedSpeakers, key = { "seat_${it.userId}" }) { member ->
                                val isSelf = member.userId == currentUserId
                                val vState = voiceStatesByUserId[member.userId] ?: RoomParticipantVoiceState(isMicMuted = false)
                                val isSpeakingNow = vState.isSpeaking && !vState.isMicMuted && !isVoiceAudioMuted

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSpeakingNow) {
                                        (if (isSelf) WachySecondary else MaterialTheme.colorScheme.primary).copy(alpha = 0.12f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSpeakingNow) 1.2.dp else 1.dp,
                                        color = if (isSpeakingNow) {
                                            (if (isSelf) WachySecondary else MaterialTheme.colorScheme.primary).copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .width(82.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onMicSeatClick(member) }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                    ) {
                                        WachyParticipantAvatar(
                                            participant = member,
                                            voiceState = vState,
                                            isCurrentUser = isSelf,
                                            isRoomAudioMuted = isVoiceAudioMuted,
                                            showVoiceIndicators = true,
                                            avatarSize = 46.dp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (isSelf) "You" else member.displayName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = when {
                                                isSpeakingNow -> "Speaking"
                                                member.isOwner -> "Host · Mic"
                                                else -> "On Mic"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = if (isSpeakingNow) {
                                                if (isSelf) WachySecondary else MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

        if (chatMessages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Say hello to kick off the conversation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(chatMessages, key = { "h_msg_${it.id}" }) { msg ->
                    CommunalRoomChatLine(
                        message = msg,
                        roomOwnerId = room.ownerId,
                        onImageClick = onImageClick
                    )
                }
            }
        }
    }
}

/**
 * Room Type 2: WATCH PARTY ROOM — Video-only shared cinema (Video + Group Chat, ZERO microphone/voice).
 * Supports YouTube-style fullscreen expansion via zoom gesture or expand button,
 * plus unobtrusive overlay chat and a No Disturbance toggle in fullscreen.
 */
@Composable
fun WatchPartyRoomContent(
    room: WachyRoom,
    currentUserId: String,
    isVideoSoundMuted: Boolean,
    isMockPlaying: Boolean,
    mockProgressFraction: Float,
    isVideoFullscreen: Boolean,
    isNoDisturbance: Boolean,
    isChatPanelOpen: Boolean,
    chatMessages: List<RoomChatMessage>,
    chatDraft: String,
    onChatDraftChange: (String) -> Unit,
    onSendChat: () -> Unit,
    canManageVideo: Boolean,
    canControlPlayback: Boolean,
    canSendChat: Boolean,
    onPlaybackRestricted: () -> Unit,
    onToggleMockPlayPause: () -> Unit,
    onSeekMockProgress: (Float) -> Unit,
    onToggleVideoSound: () -> Unit,
    onSetVideoFullscreen: (Boolean) -> Unit,
    onToggleNoDisturbance: () -> Unit,
    onToggleChatPanel: () -> Unit,
    onChangeVideoSource: () -> Unit,
    onImageClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showOverlayControls by remember { mutableStateOf(true) }
    val stageHeight by animateDpAsState(
        targetValue = 224.dp,
        animationSpec = tween(220),
        label = "cinema_stage_height"
    )

    val totalMinutes = 169 // Mock 2h 49m duration for UI preview
    val elapsedMinutes = (mockProgressFraction * totalMinutes).toInt()
    val elapsedLabel = "%d:%02d:00".format(elapsedMinutes / 60, elapsedMinutes % 60)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (isVideoFullscreen) Color.Black else MaterialTheme.colorScheme.background)
    ) {
        // 1. Dominant Cinema Stage (expands to fillMaxSize in fullscreen cinema mode)
        WatchPartyCinemaStage(
            room = room,
            stageHeight = stageHeight,
            isVideoFullscreen = isVideoFullscreen,
            isNoDisturbance = isNoDisturbance,
            canSendChat = canSendChat,
            chatMessages = chatMessages,
            chatDraft = chatDraft,
            onChatDraftChange = onChatDraftChange,
            onSendChat = onSendChat,
            showOverlayControls = showOverlayControls,
            onToggleControls = { showOverlayControls = !showOverlayControls },
            isMockPlaying = isMockPlaying,
            mockProgressFraction = mockProgressFraction,
            elapsedLabel = elapsedLabel,
            canManageVideo = canManageVideo,
            canControlPlayback = canControlPlayback,
            onPlaybackRestricted = onPlaybackRestricted,
            onChangeVideoSource = onChangeVideoSource,
            onSetVideoFullscreen = onSetVideoFullscreen,
            onToggleNoDisturbance = onToggleNoDisturbance,
            onToggleMockPlayPause = onToggleMockPlayPause,
            onSeekMockProgress = onSeekMockProgress,
            isVideoSoundMuted = isVideoSoundMuted,
            onToggleVideoSound = onToggleVideoSound,
            modifier = if (isVideoFullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        )

        if (!isVideoFullscreen) {
            // 2. Secondary Collapsible / Expandable Communal Room Chat Panel
            // (Participant strip removed; use top-right People list in room header)
            Surface(
                onClick = onToggleChatPanel,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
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
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isChatPanelOpen) {
                                "Room Chat (${chatMessages.size})"
                            } else {
                                chatMessages.lastOrNull()?.let { msg ->
                                    val preview = when {
                                        msg.imageUri != null && msg.content.isNotBlank() -> "Photo · ${msg.content}"
                                        msg.imageUri != null -> "Photo"
                                        else -> msg.content
                                    }
                                    "${msg.senderName}: $preview"
                                } ?: "Room Chat · Tap to open"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (isChatPanelOpen) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = if (isChatPanelOpen) "Collapse Chat" else "Expand Chat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isChatPanelOpen,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(140)),
                modifier = Modifier.weight(1f, fill = true)
            ) {
                if (chatMessages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No room messages yet. React or chat while watching.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(chatMessages, key = { "wp_msg_${it.id}" }) { msg ->
                            CommunalRoomChatLine(
                                message = msg,
                                roomOwnerId = room.ownerId,
                                onImageClick = onImageClick
                            )
                        }
                    }
                }
            }

            if (!isChatPanelOpen) {
                // Leave comfortable breathing room when chat is collapsed so cinema view stays focal
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/**
 * Shared live room chat message line:
 * - Join/system notices ("Maya joined the room") render WITHOUT any bubble, in softer muted text.
 * - Normal user messages render in clean Wachy chat bubbles.
 */
@Composable
fun CommunalRoomChatLine(
    message: RoomChatMessage,
    roomOwnerId: String,
    onImageClick: (String) -> Unit = {}
) {
    if (message.senderId == "system") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val isHost = message.senderId == roomOwnerId
    val avatarColor = avatarColorForUser(message.senderId)

    if (message.isSelf) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 4.dp
                ),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "You",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (isHost) {
                            Text(
                                text = "Host",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = WachySecondary
                            )
                        }
                        Text(
                            text = message.timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!message.imageUri.isNullOrBlank()) {
                        ChatLocalImageThumbnail(
                            uriString = message.imageUri,
                            onClick = { onImageClick(message.imageUri) }
                        )
                    }
                    if (message.content.isNotBlank()) {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(avatarColor.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialsForName(message.senderName),
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 4.dp,
                topEnd = 16.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            ),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isHost) {
                        Text(
                            text = "Host",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WachySecondary
                        )
                    }
                    Text(
                        text = message.timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!message.imageUri.isNullOrBlank()) {
                    ChatLocalImageThumbnail(
                        uriString = message.imageUri,
                        onClick = { onImageClick(message.imageUri) }
                    )
                }
                if (message.content.isNotBlank()) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatLocalImageThumbnail(
    uriString: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val bitmap = rememberLocalImageBitmap(uriString = uriString, maxDimensionPx = 720)
    Box(
        modifier = modifier
            .padding(top = 4.dp)
            .widthIn(min = 140.dp, max = 220.dp)
            .heightIn(min = 110.dp, max = 220.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Shared photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 220.dp)
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp
            )
        }
    }
}

@Composable
internal fun ChatImagePreviewDialog(
    uriString: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val bitmap = rememberLocalImageBitmap(uriString = uriString, maxDimensionPx = 2048)

    var scale by remember(uriString) { mutableFloatStateOf(1f) }
    var offset by remember(uriString) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var showChrome by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onSizeChanged { containerSize = it }
                .pointerInput(uriString) {
                    detectTapGestures(
                        onTap = { showChrome = !showChrome },
                        onDoubleTap = {
                            if (scale > 1.05f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.5f
                            }
                        }
                    )
                }
                .pointerInput(uriString) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 5f)
                        scale = nextScale
                        if (nextScale > 1.01f) {
                            val maxX = (containerSize.width * (nextScale - 1f)) / 2f
                            val maxY = (containerSize.height * (nextScale - 1f)) / 2f
                            offset = Offset(
                                x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                                y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                            )
                        } else {
                            offset = Offset.Zero
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            } else {
                CircularProgressIndicator(color = Color.White)
            }

            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close preview",
                            tint = Color.White
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (scale > 1.05f) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.5f),
                                modifier = Modifier.clickable {
                                    scale = 1f
                                    offset = Offset.Zero
                                }
                            ) {
                                Text(
                                    text = "${"%.1f".format(scale)}x · Reset",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        IconButton(
                            enabled = !isSaving,
                            onClick = {
                                isSaving = true
                                scope.launch {
                                    val saved = LocalMediaUtils.saveImageToGallery(context, uriString)
                                    isSaving = false
                                    snackbarHostState.showSnackbar(
                                        if (saved) "Saved to Gallery (Pictures/Wachy)"
                                        else "Couldn't save photo"
                                    )
                                }
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = "Save to gallery",
                                    tint = Color.White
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
    }
}

/**
 * Shared bottom room composer + control dock.
 * Hangout Rooms show Mic & Voice Audio controls; Watch Party Rooms strictly omit all mic/voice controls.
 */
@Composable
fun WachyRoomBottomBar(
    isHangout: Boolean,
    chatDraft: String,
    onChatDraftChange: (String) -> Unit,
    onSendChat: () -> Unit,
    pendingImageUri: String?,
    onPickImage: () -> Unit,
    onClearPendingImage: () -> Unit,
    showComposer: Boolean,
    canSendChat: Boolean,
    canUseMic: Boolean,
    isMicMuted: Boolean,
    isVoiceAudioMuted: Boolean,
    isChatVisible: Boolean,
    onToggleMic: () -> Unit,
    onToggleVoiceAudio: () -> Unit,
    onToggleChat: () -> Unit,
    onOpenRoomInfo: () -> Unit,
    onRequestLeave: () -> Unit
) {
    val canPressSend = canSendChat && (chatDraft.isNotBlank() || !pendingImageUri.isNullOrBlank())
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            if (showComposer && !pendingImageUri.isNullOrBlank()) {
                val previewBitmap = rememberLocalImageBitmap(uriString = pendingImageUri, maxDimensionPx = 240)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = "Selected photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Photo ready to send",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add a caption or tap Send (local preview only)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onClearPendingImage, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Remove photo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (showComposer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onPickImage,
                        enabled = canSendChat,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = "Send photo from gallery",
                            tint = if (canSendChat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    OutlinedTextField(
                        value = if (canSendChat) chatDraft else "",
                        onValueChange = { if (canSendChat) onChatDraftChange(it) },
                        enabled = canSendChat,
                        placeholder = {
                            Text(
                                text = when {
                                    !canSendChat -> "Chat restricted to Host & Admins"
                                    !pendingImageUri.isNullOrBlank() -> "Add a caption (optional)..."
                                    else -> "Message everyone in room..."
                                },
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onSendChat,
                        enabled = canPressSend,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (canPressSend) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (canPressSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Room Control Dock (44dp+ touch targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isHangout) {
                    RoomDockActionButton(
                        icon = if (isMicMuted || !canUseMic) Icons.Default.MicOff else Icons.Default.Mic,
                        label = when {
                            !canUseMic -> "Mic Locked"
                            isMicMuted -> "Mic Off"
                            else -> "Mic On"
                        },
                        isActive = !isMicMuted && canUseMic,
                        activeTint = WachySuccess,
                        inactiveTint = if (canUseMic) WachyError else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onToggleMic
                    )
                    RoomDockActionButton(
                        icon = if (isVoiceAudioMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        label = if (isVoiceAudioMuted) "Audio Off" else "Audio",
                        isActive = !isVoiceAudioMuted,
                        activeTint = MaterialTheme.colorScheme.onSurface,
                        inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onToggleVoiceAudio
                    )
                }
                RoomDockActionButton(
                    icon = if (isChatVisible) Icons.Default.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                    label = "Chat",
                    isActive = isChatVisible,
                    activeTint = MaterialTheme.colorScheme.primary,
                    inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onToggleChat
                )
                RoomDockActionButton(
                    icon = Icons.Outlined.Info,
                    label = "Info",
                    isActive = false,
                    activeTint = MaterialTheme.colorScheme.primary,
                    inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onOpenRoomInfo
                )
                RoomDockActionButton(
                    icon = Icons.Default.CallEnd,
                    label = "Leave",
                    isActive = true,
                    activeTint = WachyError,
                    inactiveTint = WachyError,
                    onClick = onRequestLeave
                )
            }
        }
    }
}

@Composable
private fun RoomDockActionButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    onClick: () -> Unit
) {
    val tint = if (isActive) activeTint else inactiveTint
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 46.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1
        )
    }
}

/**
 * Participants Sheet showing everyone in the room, minimal speaking rings, Host/Admin roles,
 * and Wave interaction (for Recent People history tracking).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomParticipantsBottomSheet(
    room: WachyRoom,
    currentUserId: String,
    voiceStatesByUserId: Map<String, RoomParticipantVoiceState>,
    isVoiceAudioMuted: Boolean,
    onWaveParticipant: (RoomParticipant) -> Unit,
    onDismiss: () -> Unit
) {
    val showVoiceIndicators = room.roomType == RoomType.HANGOUT && room.isVoiceEnabled
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Participants (${room.participants.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap Wave to connect & save to Recent People",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(room.participants, key = { "sheet_p_${it.userId}" }) { member ->
                    val isSelf = member.userId == currentUserId
                    val isAdmin = room.admins.any { it.userId == member.userId }
                    val vState = if (showVoiceIndicators) {
                        voiceStatesByUserId[member.userId] ?: RoomParticipantVoiceState()
                    } else {
                        RoomParticipantVoiceState()
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WachyParticipantAvatar(
                                participant = member,
                                voiceState = vState,
                                isCurrentUser = isSelf,
                                isRoomAudioMuted = isVoiceAudioMuted,
                                showVoiceIndicators = showVoiceIndicators,
                                avatarSize = 40.dp
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSelf) "${member.displayName} (You)" else member.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val roleText = buildString {
                                    append("@${member.username}")
                                    if (member.isOwner) append(" · Host")
                                    else if (isAdmin) append(" · Admin")
                                    if (showVoiceIndicators) {
                                        if (vState.isSpeaking && !vState.isMicMuted && !isVoiceAudioMuted) {
                                            append(" · Speaking")
                                        } else if (vState.isMicMuted) {
                                            append(" · Muted")
                                        }
                                    }
                                }
                                Text(
                                    text = roleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!isSelf) {
                                OutlinedButton(
                                    onClick = { onWaveParticipant(member) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Wave",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Read-only Room Info sheet accessible to ALL participants (does NOT leak owner/admin controls).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomInfoBottomSheet(
    room: WachyRoom,
    onCopyCode: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Room Info",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoomInfoRow("Room Name", room.title)
                    RoomInfoRow("Experience", room.roomType.displayName)
                    RoomInfoRow("Privacy", room.privacy.displayName)
                    RoomInfoRow("Host", "${room.ownerName} (@${room.ownerUsername})")
                    RoomInfoRow("People Inside", "${room.participants.size}")
                    room.videoSource?.let { src ->
                        RoomInfoRow("Video Source", "${src.platform.displayName} · ${src.title}")
                    }
                }
            }

            OutlinedButton(
                onClick = onCopyCode,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy #${room.roomCode}", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RoomInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LeaveRoomConfirmDialog(
    roomTitle: String,
    isOwner: Boolean,
    onConfirmLeave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Leave room?", fontWeight = FontWeight.Bold)
        },
        text = {
            Text(
                text = if (isOwner) {
                    "You will leave \"$roomTitle\". Your host ownership stays intact and the room remains active until you destroy it."
                } else {
                    "You will leave \"$roomTitle\". You can rejoin anytime while the room is active."
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmLeave,
                colors = ButtonDefaults.buttonColors(containerColor = WachyError)
            ) {
                Text("Leave Room", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Stay")
            }
        }
    )
}

@Composable
private fun WatchPartyCinemaStage(
    room: WachyRoom,
    stageHeight: Dp,
    isVideoFullscreen: Boolean,
    isNoDisturbance: Boolean,
    canSendChat: Boolean,
    chatMessages: List<RoomChatMessage>,
    chatDraft: String,
    onChatDraftChange: (String) -> Unit,
    onSendChat: () -> Unit,
    showOverlayControls: Boolean,
    onToggleControls: () -> Unit,
    isMockPlaying: Boolean,
    mockProgressFraction: Float,
    elapsedLabel: String,
    canManageVideo: Boolean,
    canControlPlayback: Boolean,
    onPlaybackRestricted: () -> Unit,
    onChangeVideoSource: () -> Unit,
    onSetVideoFullscreen: (Boolean) -> Unit,
    onToggleNoDisturbance: () -> Unit,
    onToggleMockPlayPause: () -> Unit,
    onSeekMockProgress: (Float) -> Unit,
    isVideoSoundMuted: Boolean,
    onToggleVideoSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val videoSource = room.videoSource
    var isQuickReplyOpen by remember(isVideoFullscreen) { mutableStateOf(false) }

    val stageSizeModifier = if (isVideoFullscreen) {
        modifier.fillMaxSize()
    } else {
        modifier
            .fillMaxWidth()
            .height(stageHeight)
    }

    Box(
        modifier = stageSizeModifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A162D),
                        Color(0xFF07070D)
                    )
                )
            )
            .pointerInput(isVideoFullscreen) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (!isVideoFullscreen && zoom > 1.12f) {
                        onSetVideoFullscreen(true)
                    } else if (isVideoFullscreen && zoom < 0.88f) {
                        onSetVideoFullscreen(false)
                    }
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onToggleControls() }
    ) {
        // Subtle Cinema Ambient Backdrop Content
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${videoSource?.platform?.displayName ?: "Video"} · Watch Party",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.72f)
            )
            Text(
                text = videoSource?.title ?: room.title,
                style = if (isVideoFullscreen) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isMockPlaying) {
                    if (isVideoFullscreen) "Playing Live (Cinema Mode)" else "Mock Playback Active · Pinch to zoom fullscreen"
                } else {
                    "Playback Paused (Mock Preview)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.56f)
            )
        }

        // Non-intrusive Fullscreen Overlay Chat (No solid boxes; muted join lines; hidden on No Disturbance)
        AnimatedVisibility(
            visible = isVideoFullscreen && !isNoDisturbance && chatMessages.isNotEmpty(),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = 16.dp,
                    bottom = if (showOverlayControls) 78.dp else 18.dp,
                    end = 16.dp
                )
        ) {
            val recentOverlayMessages = remember(chatMessages) { chatMessages.takeLast(4) }
            val textShadow = Shadow(
                color = Color.Black.copy(alpha = 0.9f),
                offset = Offset(0f, 1.5f),
                blurRadius = 6f
            )
            Column(
                modifier = Modifier.fillMaxWidth(0.56f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                recentOverlayMessages.forEach { msg ->
                    if (msg.senderId == "system") {
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.50f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (msg.isSelf) "You:" else "${msg.senderName.substringBefore(" ")}:",
                                style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
                                fontWeight = FontWeight.Bold,
                                color = if (msg.isSelf) WachySecondary else Color(0xFFB8AEFF)
                            )
                            Text(
                                text = when {
                                    msg.imageUri != null && msg.content.isNotBlank() -> "Photo · ${msg.content}"
                                    msg.imageUri != null -> "Photo"
                                    else -> msg.content
                                },
                                style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Minimal Overlaid Playback Controls (non-cluttering, toggleable on tap)
        AnimatedVisibility(
            visible = showOverlayControls,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.48f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.74f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // Top overlay row: Change video (owner/video-admin) + No Disturbance (fullscreen) + Fullscreen toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canManageVideo && !isVideoFullscreen) {
                        Surface(
                            onClick = onChangeVideoSource,
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Change Video",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    } else if (isVideoFullscreen) {
                        Text(
                            text = videoSource?.title ?: room.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isVideoFullscreen) {
                            // No Disturbance button toggles non-intrusive fullscreen chat overlays off/on
                            Surface(
                                onClick = onToggleNoDisturbance,
                                shape = RoundedCornerShape(10.dp),
                                color = if (isNoDisturbance) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                } else {
                                    Color.White.copy(alpha = 0.16f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isNoDisturbance) Color.White.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.18f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isNoDisturbance) Icons.Default.NotificationsOff else Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "No Disturbance",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "No Disturbance",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (!isNoDisturbance && canSendChat) {
                                IconButton(
                                    onClick = { isQuickReplyOpen = !isQuickReplyOpen },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Reply in Fullscreen",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { onSetVideoFullscreen(!isVideoFullscreen) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (isVideoFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = if (isVideoFullscreen) "Exit Fullscreen" else "Fullscreen Video",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Center Play/Pause button
                Surface(
                    onClick = {
                        if (canControlPlayback) onToggleMockPlayPause() else onPlaybackRestricted()
                    },
                    shape = CircleShape,
                    color = if (canControlPlayback) MaterialTheme.colorScheme.primary.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.24f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMockPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isMockPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Bottom scrub timeline + quick reply (if toggled in fullscreen) + video sound toggle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isVideoFullscreen && isQuickReplyOpen && !isNoDisturbance && canSendChat) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = chatDraft,
                                onValueChange = onChatDraftChange,
                                placeholder = {
                                    Text(
                                        "Send chat...",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 11.sp
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.White.copy(alpha = 0.4f),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (chatDraft.isNotBlank()) {
                                        onSendChat()
                                        isQuickReplyOpen = false
                                    }
                                },
                                enabled = chatDraft.isNotBlank(),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send",
                                    tint = if (chatDraft.isNotBlank()) WachySecondary else Color.White.copy(alpha = 0.4f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Slider(
                        value = mockProgressFraction,
                        onValueChange = {
                            if (canControlPlayback) onSeekMockProgress(it) else onPlaybackRestricted()
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$elapsedLabel / 2:49:00 · Live Sync",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        IconButton(
                            onClick = onToggleVideoSound,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isVideoSoundMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = if (isVideoSoundMuted) "Unmute Video" else "Mute Video",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
