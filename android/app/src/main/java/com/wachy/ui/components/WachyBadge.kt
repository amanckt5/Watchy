package com.wachy.ui.components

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
import com.wachy.ui.theme.Dimens
import com.wachy.ui.theme.PillShape
import com.wachy.ui.theme.WachyLiveBadge
import com.wachy.ui.theme.WachyOnline

enum class BadgeStyle {
    LIVE,
    ONLINE,
    HOST,
    DEFAULT
}

@Composable
fun WachyBadge(
    text: String,
    modifier: Modifier = Modifier,
    style: BadgeStyle = BadgeStyle.DEFAULT,
    showDot: Boolean = true
) {
    val (backgroundColor, textColor, dotColor) = when (style) {
        BadgeStyle.LIVE -> Triple(WachyLiveBadge.copy(alpha = 0.2f), WachyLiveBadge, WachyLiveBadge)
        BadgeStyle.ONLINE -> Triple(WachyOnline.copy(alpha = 0.2f), WachyOnline, WachyOnline)
        BadgeStyle.HOST -> Triple(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary
        )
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
