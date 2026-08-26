package com.watchy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.watchy.ui.theme.Dimens
import com.watchy.ui.theme.WatchyBackground
import com.watchy.ui.theme.WatchyOnline
import com.watchy.ui.theme.WatchyPrimary
import com.watchy.ui.theme.WatchySecondary

@Composable
fun WatchyAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.avatarMd,
    isOnline: Boolean = false,
    showBorder: Boolean = false
) {
    val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "W"

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .size(size)
                .then(
                    if (showBorder) {
                        Modifier.border(2.dp, WatchyPrimary, CircleShape)
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(WatchyPrimary, WatchySecondary)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }

        if (isOnline) {
            Box(
                modifier = Modifier
                    .size(size / 3.5f)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(WatchyOnline)
                    .border(1.5.dp, WatchyBackground, CircleShape)
            )
        }
    }
}
