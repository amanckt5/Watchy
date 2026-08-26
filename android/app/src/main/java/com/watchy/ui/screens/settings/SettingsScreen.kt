package com.watchy.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import com.watchy.ui.components.WatchyPlaceholderScreen

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onLogout: () -> Unit
) {
    WatchyPlaceholderScreen(
        title = "Settings",
        destinationName = "12 / 12 (Settings)",
        description = "Adjust audio sync buffer, video playback quality, push notifications, theme preferences, and privacy rules.",
        icon = Icons.Default.Settings,
        canNavigateBack = true,
        onNavigateBack = onNavigateBack,
        primaryActionLabel = "Log Out (Test Flow)",
        onPrimaryAction = onLogout,
        secondaryActionLabel = "Back",
        onSecondaryAction = onNavigateBack
    )
}
