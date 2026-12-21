package com.wachy.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun buildDarkColorScheme(accent: WachyAccentPreset) = darkColorScheme(
    primary = accent.primaryFor(darkTheme = true),
    onPrimary = accent.onPrimaryFor(darkTheme = true),
    primaryContainer = accent.primaryFor(darkTheme = true).copy(alpha = 0.2f),
    onPrimaryContainer = accent.primaryFor(darkTheme = true),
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

private fun buildLightColorScheme(accent: WachyAccentPreset) = lightColorScheme(
    primary = accent.primaryFor(darkTheme = false),
    onPrimary = accent.onPrimaryFor(darkTheme = false),
    primaryContainer = accent.primaryFor(darkTheme = false).copy(alpha = 0.14f),
    onPrimaryContainer = accent.primaryFor(darkTheme = false),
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
    accentPreset: WachyAccentPreset = WachyAccentPreset.DEFAULT,
    content: @Composable () -> Unit
) {
    val colorScheme = remember(darkTheme, accentPreset) {
        if (darkTheme) buildDarkColorScheme(accentPreset) else buildLightColorScheme(accentPreset)
    }
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            window.setBackgroundDrawable(ColorDrawable(colorScheme.background.toArgb()))
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalWachyAccent provides accentPreset) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
