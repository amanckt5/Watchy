package com.watchy.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

enum class WordmarkSize(val fontSize: TextUnit, val letterSpacing: TextUnit) {
    Small(14.sp, 2.sp),
    Medium(16.sp, 3.sp),
    Large(24.sp, 4.sp),
    ExtraLarge(32.sp, 6.sp)
}

/**
 * Single source of truth for the Watchy Brand Wordmark.
 * - LIGHT THEME: Black text (via MaterialTheme.colorScheme.onBackground / onSurface)
 * - DARK THEME: White text (via MaterialTheme.colorScheme.onBackground / onSurface)
 * Strictly clean typography without gradients, glows, or accent colors.
 */
@Composable
fun WatchyWordmark(
    modifier: Modifier = Modifier,
    size: WordmarkSize = WordmarkSize.Medium,
    style: TextStyle = MaterialTheme.typography.titleLarge
) {
    Text(
        text = "WATCHY",
        modifier = modifier,
        style = style.copy(
            fontWeight = FontWeight.Black,
            letterSpacing = size.letterSpacing,
            fontSize = size.fontSize
        ),
        color = MaterialTheme.colorScheme.onBackground
    )
}
