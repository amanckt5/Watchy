package com.wachy.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = WachyPrimary,
    onPrimary = WachyDarkOnBackground,
    secondary = WachySecondary,
    onSecondary = WachyDarkBackground,
    tertiary = WachyTertiary,
    background = WachyDarkBackground,
    onBackground = WachyDarkOnBackground,
    surface = WachyDarkSurface,
    onSurface = WachyDarkOnSurface,
    surfaceVariant = WachyDarkSurfaceVariant,
    onSurfaceVariant = WachyDarkOnSurfaceVariant,
    outline = WachyDarkOutline,
    outlineVariant = WachyDarkFooterText
)

private val LightColorScheme = lightColorScheme(
    primary = WachyPrimary,
    onPrimary = WachyLightSurface,
    secondary = WachySecondary,
    onSecondary = WachyLightSurface,
    tertiary = WachyTertiary,
    background = WachyLightBackground,
    onBackground = WachyLightOnBackground,
    surface = WachyLightSurface,
    onSurface = WachyLightOnSurface,
    surfaceVariant = WachyLightSurfaceVariant,
    onSurfaceVariant = WachyLightOnSurfaceVariant,
    outline = WachyLightOutline,
    outlineVariant = WachyLightFooterText
)

@Composable
fun WachyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
