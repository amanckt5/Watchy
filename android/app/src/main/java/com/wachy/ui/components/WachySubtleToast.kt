package com.wachy.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

/**
 * Non-blocking, understated top floating toast pill used across Wachy.
 * - Anchored near the top safe area so it never blocks bottom nav, chat composer, or keyboard.
 * - Auto-dismisses quickly (~1.8s) and can be tapped or swiped up to dismiss immediately.
 * - Muted neutral styling so it stays subtle and non-distracting.
 */
@Composable
fun WachySubtleToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    autoDismissMillis: Long = 1800L
) {
    val isDark = isSystemInDarkTheme()
    val pillBg = if (isDark) Color(0xE01C1B24) else Color(0xE622232D)
    val pillBorder = Color.White.copy(alpha = 0.10f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, start = 24.dp, end = 24.dp)
            .zIndex(999f),
        contentAlignment = Alignment.TopCenter
    ) {
        SnackbarHost(hostState = hostState) { data ->
            LaunchedEffect(data) {
                delay(autoDismissMillis)
                data.dismiss()
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = pillBg,
                contentColor = Color.White.copy(alpha = 0.90f),
                shadowElevation = 2.dp,
                border = BorderStroke(0.5.dp, pillBorder),
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .pointerInput(data) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -10f) {
                                data.dismiss()
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        data.dismiss()
                    }
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 16.sp
                    ),
                    color = Color.White.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

/**
 * Overlay wrapper for boolean-driven subtle top pills (e.g., "Press back again to exit").
 */
@Composable
fun WachySubtleToastBanner(
    visible: Boolean,
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val pillBg = if (isDark) Color(0xE01C1B24) else Color(0xE622232D)

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 10.dp, start = 24.dp, end = 24.dp)
            .zIndex(998f),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(140)) + slideInVertically(tween(160)) { -it / 2 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { -it / 2 }
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = pillBg,
                shadowElevation = 2.dp,
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -10f) onDismiss()
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}
