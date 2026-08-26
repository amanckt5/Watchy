package com.watchy.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.watchy.R

/**
 * Reusable official Watchy Brand Logo component.
 * Preserves the supplied logo identity, scales cleanly, and adapts to theme.
 */
@Composable
fun WatchyLogo(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    tint: Color? = null,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val effectiveTint = tint ?: MaterialTheme.colorScheme.onBackground
    Image(
        painter = painterResource(id = R.drawable.ic_launcher_foreground),
        contentDescription = "Watchy Logo",
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(effectiveTint)
    )
}
