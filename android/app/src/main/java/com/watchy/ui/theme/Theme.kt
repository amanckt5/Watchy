package com.watchy.ui.theme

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
    primary = WatchyPrimary,
    onPrimary = WatchyDarkOnBackground,
    secondary = WatchySecondary,
    onSecondary = WatchyDarkBackground,
    tertiary = WatchyTertiary,
    background = WatchyDarkBackground,
    onBackground = WatchyDarkOnBackground,
    surface = WatchyDarkSurface,
    onSurface = WatchyDarkOnSurface,
    surfaceVariant = WatchyDarkSurfaceVariant,
    onSurfaceVariant = WatchyDarkOnSurfaceVariant,
    outline = WatchyDarkOutline,
    outlineVariant = WatchyDarkFooterText
)

private val LightColorScheme = lightColorScheme(
    primary = WatchyPrimary,
    onPrimary = WatchyLightSurface,
    secondary = WatchySecondary,
    onSecondary = WatchyLightSurface,
    tertiary = WatchyTertiary,
    background = WatchyLightBackground,
    onBackground = WatchyLightOnBackground,
    surface = WatchyLightSurface,
    onSurface = WatchyLightOnSurface,
    surfaceVariant = WatchyLightSurfaceVariant,
    onSurfaceVariant = WatchyLightOnSurfaceVariant,
    outline = WatchyLightOutline,
    outlineVariant = WatchyLightFooterText
)

@Composable
fun WatchyTheme(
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
