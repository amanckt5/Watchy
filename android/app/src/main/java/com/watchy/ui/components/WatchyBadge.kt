package com.watchy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.watchy.ui.theme.Dimens
import com.watchy.ui.theme.PillShape
import com.watchy.ui.theme.WatchyLiveBadge
import com.watchy.ui.theme.WatchyOnline
import com.watchy.ui.theme.WatchyPrimary

enum class BadgeStyle {
    LIVE,
    ONLINE,
    HOST,
    DEFAULT
}

@Composable
fun WatchyBadge(
    text: String,
    modifier: Modifier = Modifier,
    style: BadgeStyle = BadgeStyle.DEFAULT,
    showDot: Boolean = true
) {
    val (backgroundColor, textColor, dotColor) = when (style) {
        BadgeStyle.LIVE -> Triple(WatchyLiveBadge.copy(alpha = 0.2f), WatchyLiveBadge, WatchyLiveBadge)
        BadgeStyle.ONLINE -> Triple(WatchyOnline.copy(alpha = 0.2f), WatchyOnline, WatchyOnline)
        BadgeStyle.HOST -> Triple(WatchyPrimary.copy(alpha = 0.2f), WatchyPrimary, WatchyPrimary)
        BadgeStyle.DEFAULT -> Triple(Color(0xFF26263D), Color.White, Color.White)
    }

    Box(
        modifier = modifier
            .background(color = backgroundColor, shape = PillShape)
            .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingXs),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(color = dotColor, shape = CircleShape)
                )
                Spacer(modifier = Modifier.width(Dimens.spacingXs))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = textColor
            )
        }
    }
}
