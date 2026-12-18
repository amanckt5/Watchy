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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.data.model.*
import com.wachy.ui.theme.WachyError
import com.wachy.ui.theme.WachyOnline
import com.wachy.ui.theme.WachyPrimary
import com.wachy.ui.theme.WachySecondary
import com.wachy.ui.theme.WachySuccess
import com.wachy.ui.theme.WachyTertiary
import kotlin.math.abs

private val AvatarPalette = listOf(
    WachyPrimary,
    WachySecondary,
    Color(0xFF4F7CAC),
    Color(0xFFD97757),
    Color(0xFF2E9F7B),
    Color(0xFF8C6BB1)
)

internal fun avatarColorForUser(userId: String): Color {
    val idx = abs(userId.hashCode()) % AvatarPalette.size
    return AvatarPalette[idx]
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
    decorationFrameOverlay: (@Composable BoxScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val isActivelySpeaking = voiceState.isSpeaking && !voiceState.isMicMuted && !isRoomAudioMuted
    val intensity = voiceState.audioLevel.coerceIn(0.25f, 1f)

    // Smooth, minimal breathing expansion ONLY while actively speaking.
    // Silent unmuted mics or muted mics remain completely calm with zero animation.
    val breathProgress by if (isActivelySpeaking) {
        val infiniteTransition = rememberInfiniteTransition(label = "wachy_speaking_${participant.userId}")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wachy_speaking_pulse"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val ringAlpha by animateFloatAsState(
        targetValue = if (isActivelySpeaking) (0.58f + 0.34f * intensity * (0.4f + 0.6f * breathProgress)) else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "ring_alpha"
    )

    val ringExpansionDp = if (isActivelySpeaking) {
        (2.5f + (2.5f * intensity * breathProgress)).dp
    } else {
        0.dp
    }

    val ringColor = if (isCurrentUser) WachySecondary else WachyPrimary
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
        // Layer 1: Minimal circular speaking activity ring (single clean circle, zero spikes/bars)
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
                color = WachyPrimary,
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

        // Subtle mic-muted indicator at bottom-right when muted
        if (voiceState.isMicMuted) {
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
 */
@Composable
fun WachyRoomTopHeader(
    room: WachyRoom,
    canManageRoom: Boolean,
    pendingRequestsCount: Int,
    onCopyCode: () -> Unit,
    onOpenManageRoom: () -> Unit,
    onOpenRoomInfo: () -> Unit,
    onOpenGlobalChat: () -> Unit,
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
                            color = WachyPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(onClick = onCopyCode)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                if (canManageRoom) {
                    BadgedBox(
                        badge = {
                            if (pendingRequestsCount > 0) {
                                Badge(containerColor = WachyError) {
                                    Text("$pendingRequestsCount", fontSize = 10.sp)
                                }
                            }
                        }
                    ) {
                        IconButton(onClick = onOpenManageRoom, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "Manage Room",
                                tint = WachyPrimary
                            )
                        }
                    }
                }

                IconButton(onClick = onOpenRoomInfo, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Room Info",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onOpenGlobalChat, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Forum,
                        contentDescription = "Global Chat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        }
    }
}

/**
 * Room Type 1: HANGOUT ROOM — People, conversation, and social lounge first.
 * No central video player frame; adaptive participant stage dominates vertical attention.
 */
@Composable
fun HangoutRoomContent(
    room: WachyRoom,
    currentUserId: String,
    voiceStatesByUserId: Map<String, RoomParticipantVoiceState>,
    isRoomAudioMuted: Boolean,
    isMockVoicePreviewEnabled: Boolean,
    chatMessages: List<RoomChatMessage>,
    canManageVideo: Boolean,
    onToggleMockVoicePreview: () -> Unit,
    onSelectVideoSource: () -> Unit,
    onWaveParticipant: (RoomParticipant) -> Unit,
    onOpenParticipantsSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleParticipants = remember(room.participants, currentUserId) {
        val sorted = room.participants.sortedWith(
            compareByDescending<RoomParticipant> { it.userId == currentUserId }
                .thenByDescending { it.isOwner }
                .thenBy { it.displayName }
        )
        sorted.take(9)
    }
    val hiddenExtraCount = (room.participants.size - visibleParticipants.size).coerceAtLeast(0)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Social Lounge Header & Mock Voice Preview / Watch Together Switch
        item(key = "hangout_lounge_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Social Lounge",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (room.participants.size <= 1) {
                            "Waiting for friends · Share #${room.roomCode}"
                        } else {
                            "${room.participants.size} people hanging out live"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Clearly labeled Mock Voice Preview toggle for demonstrating speaking rings
                Surface(
                    onClick = onToggleMockVoicePreview,
                    shape = RoundedCornerShape(10.dp),
                    color = if (isMockVoicePreviewEnabled) {
                        WachyPrimary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isMockVoicePreviewEnabled) WachyPrimary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isMockVoicePreviewEnabled) Icons.Default.GraphicEq else Icons.Outlined.RecordVoiceOver,
                            contentDescription = null,
                            tint = if (isMockVoicePreviewEnabled) WachyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isMockVoicePreviewEnabled) "Voice Preview On (Mock)" else "Preview Voice (Mock)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMockVoicePreviewEnabled) WachyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 2. Adaptive Participant Stage (Dominant Anchor of Hangout Room)
        item(key = "hangout_participant_stage") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val count = visibleParticipants.size
                    when {
                        count <= 2 -> {
                            // Spacious focal layout for 1–2 participants
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Top
                            ) {
                                visibleParticipants.forEach { member ->
                                    val vState = voiceStatesByUserId[member.userId] ?: RoomParticipantVoiceState()
                                    val isSelf = member.userId == currentUserId
                                    HangoutParticipantTile(
                                        participant = member,
                                        voiceState = vState,
                                        isCurrentUser = isSelf,
                                        isRoomAudioMuted = isRoomAudioMuted,
                                        avatarSize = 84.dp,
                                        compact = false,
                                        onClick = if (!isSelf) ({ onWaveParticipant(member) }) else null,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        count <= 4 -> {
                            // Balanced 2x2 social cluster for 3–4 participants
                            val rows = visibleParticipants.chunked(2)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowItems.forEach { member ->
                                            val vState = voiceStatesByUserId[member.userId] ?: RoomParticipantVoiceState()
                                            val isSelf = member.userId == currentUserId
                                            HangoutParticipantTile(
                                                participant = member,
                                                voiceState = vState,
                                                isCurrentUser = isSelf,
                                                isRoomAudioMuted = isRoomAudioMuted,
                                                avatarSize = 68.dp,
                                                compact = false,
                                                onClick = if (!isSelf) ({ onWaveParticipant(member) }) else null,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // Adaptive 3-column grid for 5+ participants
                            val rows = visibleParticipants.chunked(3)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { member ->
                                            val vState = voiceStatesByUserId[member.userId] ?: RoomParticipantVoiceState()
                                            val isSelf = member.userId == currentUserId
                                            HangoutParticipantTile(
                                                participant = member,
                                                voiceState = vState,
                                                isCurrentUser = isSelf,
                                                isRoomAudioMuted = isRoomAudioMuted,
                                                avatarSize = 54.dp,
                                                compact = true,
                                                onClick = if (!isSelf) ({ onWaveParticipant(member) }) else null,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(3 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onOpenParticipantsSheet,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (hiddenExtraCount > 0) {
                                    "+$hiddenExtraCount more · View all ${room.participants.size}"
                                } else {
                                    "Tap someone to wave · All (${room.participants.size})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (canManageVideo) {
                            Button(
                                onClick = onSelectVideoSource,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WachyPrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OndemandVideo,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Watch Video",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Secondary Anchor: Communal Live Group Chat Feed (NOT DM bubbles)
        item(key = "hangout_chat_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Room Chat",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${chatMessages.size} messages",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (chatMessages.isEmpty()) {
            item(key = "hangout_chat_empty") {
                Text(
                    text = "Say hello to kick off the conversation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(chatMessages, key = { "h_msg_${it.id}" }) { msg ->
                CommunalRoomChatLine(
                    message = msg,
                    roomOwnerId = room.ownerId
                )
            }
        }
    }
}

@Composable
private fun HangoutParticipantTile(
    participant: RoomParticipant,
    voiceState: RoomParticipantVoiceState,
    isCurrentUser: Boolean,
    isRoomAudioMuted: Boolean,
    avatarSize: Dp,
    compact: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isSpeakingNow = voiceState.isSpeaking && !voiceState.isMicMuted && !isRoomAudioMuted
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isCurrentUser) {
            WachyPrimary.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        border = BorderStroke(
            1.dp,
            when {
                isSpeakingNow -> WachyPrimary.copy(alpha = 0.45f)
                isCurrentUser -> WachyPrimary.copy(alpha = 0.25f)
                else -> Color.Transparent
            }
        ),
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
            else Modifier
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (compact) 10.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WachyParticipantAvatar(
                participant = participant,
                voiceState = voiceState,
                isCurrentUser = isCurrentUser,
                isRoomAudioMuted = isRoomAudioMuted,
                avatarSize = avatarSize
            )

            Text(
                text = if (isCurrentUser) "${participant.displayName} (You)" else participant.displayName,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrentUser || participant.isOwner) FontWeight.Bold else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            val subLabel = when {
                isSpeakingNow -> "Speaking"
                voiceState.isMicMuted -> if (participant.isOwner) "Host · Muted" else "Muted"
                participant.isOwner -> "Host"
                else -> "Listening"
            }
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSpeakingNow) WachyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Room Type 2: WATCH PARTY ROOM — Shared private cinema (Video first, social alongside).
 */
@Composable
fun WatchPartyRoomContent(
    room: WachyRoom,
    currentUserId: String,
    voiceStatesByUserId: Map<String, RoomParticipantVoiceState>,
    isRoomAudioMuted: Boolean,
    isMockPlaying: Boolean,
    mockProgressFraction: Float,
    isTheaterExpanded: Boolean,
    isChatPanelOpen: Boolean,
    chatMessages: List<RoomChatMessage>,
    canManageVideo: Boolean,
    onToggleMockPlayPause: () -> Unit,
    onSeekMockProgress: (Float) -> Unit,
    onToggleRoomAudio: () -> Unit,
    onToggleTheaterExpanded: () -> Unit,
    onToggleChatPanel: () -> Unit,
    onChangeVideoSource: () -> Unit,
    onWaveParticipant: (RoomParticipant) -> Unit,
    onOpenParticipantsSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val videoSource = room.videoSource
    var showOverlayControls by remember { mutableStateOf(true) }
    val stageHeight by animateDpAsState(
        targetValue = if (isTheaterExpanded) 292.dp else 216.dp,
        animationSpec = tween(240),
        label = "cinema_stage_height"
    )

    val totalMinutes = 169 // Mock 2h 49m duration for UI preview
    val elapsedMinutes = (mockProgressFraction * totalMinutes).toInt()
    val elapsedLabel = "%d:%02d:00".format(elapsedMinutes / 60, elapsedMinutes % 60)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Dominant Cinema Stage (extracted into a private @Composable to isolate receiver scope for AnimatedVisibility)
        WatchPartyCinemaStage(
            room = room,
            stageHeight = stageHeight,
            showOverlayControls = showOverlayControls,
            onToggleControls = { showOverlayControls = !showOverlayControls },
            isMockPlaying = isMockPlaying,
            mockProgressFraction = mockProgressFraction,
            elapsedLabel = elapsedLabel,
            isTheaterExpanded = isTheaterExpanded,
            canManageVideo = canManageVideo,
            onChangeVideoSource = onChangeVideoSource,
            onToggleTheaterExpanded = onToggleTheaterExpanded,
            onToggleMockPlayPause = onToggleMockPlayPause,
            onSeekMockProgress = onSeekMockProgress,
            isRoomAudioMuted = isRoomAudioMuted,
            onToggleRoomAudio = onToggleRoomAudio
        )

        // 2. Compact Participant Strip with Minimal Circular Speaking Rings
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ordered = room.participants.sortedWith(
                        compareByDescending<RoomParticipant> { it.userId == currentUserId }
                            .thenByDescending { it.isOwner }
                    )
                    items(ordered.take(12), key = { "wp_p_${it.userId}" }) { member ->
                        val vState = voiceStatesByUserId[member.userId] ?: RoomParticipantVoiceState()
                        val isSelf = member.userId == currentUserId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (!isSelf) onWaveParticipant(member) else onOpenParticipantsSheet()
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            WachyParticipantAvatar(
                                participant = member,
                                voiceState = vState,
                                isCurrentUser = isSelf,
                                isRoomAudioMuted = isRoomAudioMuted,
                                avatarSize = 42.dp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isSelf) "You" else member.displayName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelf) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    item(key = "wp_all_people") {
                        Surface(
                            onClick = onOpenParticipantsSheet,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${room.participants.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = WachyPrimary
                                )
                                Text(
                                    text = "People",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
            }
        }

        // 3. Secondary Collapsible / Expandable Communal Room Chat Panel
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
                        tint = WachyPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isChatPanelOpen) {
                            "Room Chat (${chatMessages.size})"
                        } else {
                            chatMessages.lastOrNull()?.let { "${it.senderName}: ${it.content}" }
                                ?: "Room Chat · Tap to open"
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chatMessages, key = { "wp_msg_${it.id}" }) { msg ->
                        CommunalRoomChatLine(
                            message = msg,
                            roomOwnerId = room.ownerId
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

/**
 * Shared communal live room chat message line (distinct from 1-to-1 DM chat bubbles).
 * Compact inline sender avatar + name + quiet timestamp + message copy.
 */
@Composable
fun CommunalRoomChatLine(
    message: RoomChatMessage,
    roomOwnerId: String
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val isHost = message.senderId == roomOwnerId
    val avatarColor = avatarColorForUser(message.senderId)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(24.dp)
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

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (message.isSelf) "${message.senderName} (You)" else message.senderName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (message.isSelf) WachyPrimary else MaterialTheme.colorScheme.onSurface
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
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 18.sp
            )
        }
    }
}

/**
 * Shared bottom room composer + control dock.
 */
@Composable
fun WachyRoomBottomBar(
    chatDraft: String,
    onChatDraftChange: (String) -> Unit,
    onSendChat: () -> Unit,
    showComposer: Boolean,
    isMicMuted: Boolean,
    isRoomAudioMuted: Boolean,
    participantCount: Int,
    isChatVisible: Boolean,
    onToggleMic: () -> Unit,
    onToggleRoomAudio: () -> Unit,
    onOpenParticipants: () -> Unit,
    onToggleChat: () -> Unit,
    onOpenRoomInfo: () -> Unit,
    onRequestLeave: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            if (showComposer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = chatDraft,
                        onValueChange = onChatDraftChange,
                        placeholder = { Text("Message everyone in room...", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onSendChat,
                        enabled = chatDraft.isNotBlank(),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (chatDraft.isNotBlank()) WachyPrimary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (chatDraft.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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
                RoomDockActionButton(
                    icon = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    label = if (isMicMuted) "Mic Off" else "Mic On",
                    isActive = !isMicMuted,
                    activeTint = WachySuccess,
                    inactiveTint = WachyError,
                    onClick = onToggleMic
                )
                RoomDockActionButton(
                    icon = if (isRoomAudioMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    label = if (isRoomAudioMuted) "Audio Off" else "Audio",
                    isActive = !isRoomAudioMuted,
                    activeTint = MaterialTheme.colorScheme.onSurface,
                    inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onToggleRoomAudio
                )
                RoomDockActionButton(
                    icon = Icons.Outlined.People,
                    label = "People ($participantCount)",
                    isActive = false,
                    activeTint = WachyPrimary,
                    inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onOpenParticipants
                )
                RoomDockActionButton(
                    icon = if (isChatVisible) Icons.Default.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                    label = "Chat",
                    isActive = isChatVisible,
                    activeTint = WachyPrimary,
                    inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onToggleChat
                )
                RoomDockActionButton(
                    icon = Icons.Outlined.Info,
                    label = "Info",
                    isActive = false,
                    activeTint = WachyPrimary,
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
    isRoomAudioMuted: Boolean,
    onWaveParticipant: (RoomParticipant) -> Unit,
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
                    val vState = voiceStatesByUserId[member.userId] ?: RoomParticipantVoiceState()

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
                                isRoomAudioMuted = isRoomAudioMuted,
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
                                    if (vState.isSpeaking && !vState.isMicMuted && !isRoomAudioMuted) {
                                        append(" · Speaking")
                                    } else if (vState.isMicMuted) {
                                        append(" · Muted")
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
                                        color = WachyPrimary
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
    isMockVoicePreviewEnabled: Boolean,
    onToggleMockVoicePreview: () -> Unit,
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCopyCode,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy #${room.roomCode}", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onToggleMockVoicePreview,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isMockVoicePreviewEnabled) "Stop Mock Voice" else "Mock Voice Ring",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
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
    showOverlayControls: Boolean,
    onToggleControls: () -> Unit,
    isMockPlaying: Boolean,
    mockProgressFraction: Float,
    elapsedLabel: String,
    isTheaterExpanded: Boolean,
    canManageVideo: Boolean,
    onChangeVideoSource: () -> Unit,
    onToggleTheaterExpanded: () -> Unit,
    onToggleMockPlayPause: () -> Unit,
    onSeekMockProgress: (Float) -> Unit,
    isRoomAudioMuted: Boolean,
    onToggleRoomAudio: () -> Unit
) {
    val videoSource = room.videoSource
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(stageHeight)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A162D),
                        Color(0xFF0A0A12)
                    )
                )
            )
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
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isMockPlaying) "Mock Playback Active (UI Preview)" else "Playback Paused (Mock Preview)",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.56f)
            )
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
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                // Top overlay row: Change video (strictly owner/video-admin) + Expand toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canManageVideo) {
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
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    IconButton(
                        onClick = onToggleTheaterExpanded,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isTheaterExpanded) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = if (isTheaterExpanded) "Exit Theater Size" else "Expand Stage",
                            tint = Color.White
                        )
                    }
                }

                // Center Play/Pause button
                Surface(
                    onClick = onToggleMockPlayPause,
                    shape = CircleShape,
                    color = WachyPrimary.copy(alpha = 0.88f),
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

                // Bottom scrub timeline + audio output toggle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    Slider(
                        value = mockProgressFraction,
                        onValueChange = onSeekMockProgress,
                        colors = SliderDefaults.colors(
                            thumbColor = WachyPrimary,
                            activeTrackColor = WachyPrimary,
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
                            text = "$elapsedLabel / 2:49:00 · Mock Seek",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        IconButton(
                            onClick = onToggleRoomAudio,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isRoomAudioMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = if (isRoomAudioMuted) "Unmute Audio" else "Mute Audio",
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
