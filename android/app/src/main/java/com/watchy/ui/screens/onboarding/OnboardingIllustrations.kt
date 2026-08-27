package com.watchy.ui.screens.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watchy.ui.theme.*
import com.watchy.ui.theme.WatchyBackground
import com.watchy.ui.theme.WatchyOnline
import com.watchy.ui.theme.WatchyOutline
import com.watchy.ui.theme.WatchyPrimary
import com.watchy.ui.theme.WatchyPrimaryDark
import com.watchy.ui.theme.WatchyPrimaryLight
import com.watchy.ui.theme.WatchySecondary
import com.watchy.ui.theme.WatchySecondaryLight
import com.watchy.ui.theme.WatchySurface
import com.watchy.ui.theme.WatchySurfaceHigh
import com.watchy.ui.theme.WatchySurfaceVariant
import com.watchy.ui.theme.WatchyTertiary

/**
 * Custom Compose Vector Illustrations for Watchy Onboarding Flow.
 * Built entirely with native Compose drawing and primitives (no external images).
 */

/**
 * PAGE 1 ILLUSTRATION: "Watch together. Anywhere."
 * Depicts synchronized dual viewers/devices connected across space with glowing sync rays.
 */
@Composable
fun WatchTogetherIllustration(
    modifier: Modifier = Modifier,
    height: Dp = 240.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "TogetherPulse")
    
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )
    
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "syncWave"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center
    ) {
        // Ambient Radial Backdrop Glow
        Box(
            modifier = Modifier
                .size(240.dp)
                .blur(50.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            WatchyPrimary.copy(alpha = pulseGlow * 0.7f),
                            WatchySecondary.copy(alpha = pulseGlow * 0.4f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Connecting Sync Arc Canvas
        Canvas(modifier = Modifier.size(width = 280.dp, height = 180.dp)) {
            val start = Offset(x = size.width * 0.22f, y = size.height * 0.65f)
            val end = Offset(x = size.width * 0.78f, y = size.height * 0.65f)
            val control = Offset(x = size.width * 0.5f, y = size.height * 0.15f)

            val syncPath = Path().apply {
                moveTo(start.x, start.y)
                quadraticTo(control.x, control.y, end.x, end.y)
            }

            // Sync connection beam
            drawPath(
                path = syncPath,
                brush = Brush.linearGradient(
                    colors = listOf(WatchyPrimaryLight, WatchySecondary, WatchyPrimary),
                    start = start,
                    end = end
                ),
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(16f, 12f),
                        phase = waveOffset * 28f
                    )
                )
            )
        }

        // Center Cinema Screen
        Box(
            modifier = Modifier
                .size(width = 170.dp, height = 110.dp)
                .offset(y = (-16).dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF201D38),
                            WatchySurface,
                            Color(0xFF0F0F1A)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(WatchyPrimaryLight.copy(alpha = 0.8f), WatchySecondary.copy(alpha = 0.6f))
                    ),
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            // Screen Play Button + Ambient Beam
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(WatchyPrimary, WatchyPrimaryDark)
                        ),
                        shape = CircleShape
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            // Floating "LIVE" badge on top screen corner
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .background(WatchyTertiary, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "SYNCED",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }

        // Left Viewer Avatar Capsule (Host / Friend 1)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 24.dp, y = (-12).dp)
                .clip(RoundedCornerShape(16.dp))
                .background(WatchySurfaceVariant)
                .border(1.dp, WatchyPrimary.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            Brush.linearGradient(listOf(WatchyPrimary, WatchyPrimaryLight)),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "A",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Alex (Host)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    Text(
                        text = "Playing",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = WatchySecondary
                    )
                }
            }
        }

        // Right Viewer Avatar Capsule (Friend 2)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-24).dp, y = (-12).dp)
                .clip(RoundedCornerShape(16.dp))
                .background(WatchySurfaceVariant)
                .border(1.dp, WatchySecondary.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            Brush.linearGradient(listOf(WatchySecondary, Color(0xFF00B894))),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "M",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0C1B2A)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Maya",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    Text(
                        text = "0.0s latency",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = WatchyOnline
                    )
                }
            }
        }
    }
}

/**
 * PAGE 2 ILLUSTRATION: "Your party. Your people."
 * Depicts a private watch-party room lobby with invite code, host crown, and participant slots.
 */
@Composable
fun PartyLobbyIllustration(
    modifier: Modifier = Modifier,
    height: Dp = 240.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "LobbyPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center
    ) {
        // Ambient Teal/Indigo Glow
        Box(
            modifier = Modifier
                .size(220.dp)
                .blur(48.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            WatchySecondary.copy(alpha = pulseAlpha * 0.5f),
                            WatchyPrimary.copy(alpha = pulseAlpha * 0.4f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Main Lobby Card Container
        Column(
            modifier = Modifier
                .width(290.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(WatchySurface)
                .border(1.5.dp, WatchyOutline, RoundedCornerShape(22.dp))
                .padding(14.dp)
        ) {
            // Lobby Header with Lock and Party Code
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(WatchyPrimary.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = WatchyPrimaryLight,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Private Room",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                // Invite Code Capsule
                Box(
                    modifier = Modifier
                        .background(WatchySurfaceVariant, RoundedCornerShape(8.dp))
                        .border(1.dp, WatchySecondary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "CODE: #WCH-489",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            fontSize = 9.sp
                        ),
                        color = WatchySecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Participant Grid / Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Host Participant
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFF1E1E34), RoundedCornerShape(12.dp))
                        .border(1.dp, WatchyPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Brush.linearGradient(listOf(WatchyPrimary, WatchyPrimaryLight)), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("A", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Alex", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
                        Text("HOST • READY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold), color = WatchyOnline)
                    }
                }

                // Guest Participant 1
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFF17172A), RoundedCornerShape(12.dp))
                        .border(1.dp, WatchyOutlineVariant, RoundedCornerShape(12.dp))
                        .padding(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Brush.linearGradient(listOf(WatchySecondary, Color(0xFF00B894))), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("M", color = Color(0xFF0C1B2A), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Maya", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
                        Text("READY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold), color = WatchyOnline)
                    }
                }

                // Guest Participant 2 (Invite slot)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(WatchySurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .border(1.dp, WatchyOutline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color(0xFF25253F), CircleShape)
                                .border(1.dp, WatchyOutline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = WatchyPrimaryLight, modifier = Modifier.size(14.dp))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Invite", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = WatchyOnSurfaceVariant)
                        Text("+ Add", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp), color = WatchyPrimaryLight)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Audio Channel Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF161628), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        tint = WatchyOnline,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Voice Channel Connected",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = WatchyOnSurface
                    )
                }

                // Audio pulse dots
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(modifier = Modifier.size(3.dp, 8.dp).background(WatchySecondary, CircleShape))
                    Box(modifier = Modifier.size(3.dp, 12.dp).background(WatchyOnline, CircleShape))
                    Box(modifier = Modifier.size(3.dp, 6.dp).background(WatchySecondary, CircleShape))
                }
            }
        }
    }
}

/**
 * PAGE 3 ILLUSTRATION: "Stay in sync."
 * Depicts synchronized live video canvas with timeline scrubber, real-time emoji reactions, and chat overlays.
 */
@Composable
fun SyncedPlaybackIllustration(
    modifier: Modifier = Modifier,
    height: Dp = 240.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ReactionFloat")

    val floatY1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reaction1"
    )

    val floatY2 by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = -24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, delayMillis = 200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reaction2"
    )

    val floatY3 by infiniteTransition.animateFloat(
        initialValue = 2f,
        targetValue = -16f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, delayMillis = 400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reaction3"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center
    ) {
        // Ambient Neon Glow
        Box(
            modifier = Modifier
                .size(240.dp)
                .blur(50.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            WatchyTertiary.copy(alpha = 0.35f),
                            WatchyPrimary.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Video Player Container
        Column(
            modifier = Modifier
                .width(285.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF1B1B32),
                            WatchySurface,
                            Color(0xFF0D0D18)
                        )
                    )
                )
                .border(
                    1.5.dp,
                    Brush.linearGradient(listOf(WatchyPrimaryLight.copy(alpha = 0.7f), WatchyTertiary.copy(alpha = 0.5f))),
                    RoundedCornerShape(20.dp)
                )
                .padding(12.dp)
        ) {
            // Live Status Header inside Player
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live Stream Pill
                Row(
                    modifier = Modifier
                        .background(WatchyTertiary.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                        .border(0.8.dp, WatchyTertiary.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(5.dp).background(WatchyTertiary, CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "LIVE SYNC",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                // Sync delta stat
                Text(
                    text = "Δ < 12ms (Locked)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Medium),
                    color = WatchySecondary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Central Video Frame Graphic with mini chat overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(Color(0xFF111122), RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                // Floating Chat Message Bubble
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .background(WatchySurfaceHigh.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ChatBubble,
                        contentDescription = null,
                        tint = WatchyPrimaryLight,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Maya: Best plot twist ever!! 🔥",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Playback Progress Bar with Timestamps
            Column(modifier = Modifier.fillMaxWidth()) {
                // Timeline Track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(Color(0xFF2B2B44), CircleShape)
                ) {
                    // Active Progress Segment
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(5.dp)
                            .background(
                                Brush.horizontalGradient(listOf(WatchyPrimary, WatchySecondary)),
                                CircleShape
                            )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("01:24:18", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = WatchyOnSurfaceVariant)
                    Text("-00:42:10", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = WatchyOnSurfaceVariant)
                }
            }
        }

        // Floating Animated Reaction Emojis & Badges on the right / top
        // Reaction 1 (Fire)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-12).dp, y = (floatY1 - 10f).dp)
                .size(34.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFF9F43), Color(0xFFFF5252))),
                    CircleShape
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("🔥", fontSize = 16.sp)
        }

        // Reaction 2 (Heart)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 8.dp, y = (floatY2 - 30f).dp)
                .size(32.dp)
                .background(
                    Brush.radialGradient(listOf(WatchyTertiary, Color(0xFFFF3838))),
                    CircleShape
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("❤️", fontSize = 15.sp)
        }

        // Reaction 3 (Popcorn)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 10.dp, y = (floatY3 - 10f).dp)
                .size(32.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFED330), Color(0xFFF7B731))),
                    CircleShape
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("🍿", fontSize = 15.sp)
        }
    }
}
