package com.wachy.ui.components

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
import com.wachy.ui.theme.Dimens
import com.wachy.ui.theme.WachyBackground
import com.wachy.ui.theme.WachyOnline
import com.wachy.ui.theme.WachySecondary

@Composable
fun WachyAvatar(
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
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(MaterialTheme.colorScheme.primary, WachySecondary)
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
                    .background(WachyOnline)
                    .border(1.5.dp, WachyBackground, CircleShape)
            )
        }
    }
}
