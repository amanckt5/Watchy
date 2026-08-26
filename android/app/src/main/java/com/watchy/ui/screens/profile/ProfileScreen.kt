package com.watchy.ui.screens.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.runtime.Composable
import com.watchy.ui.components.WatchyPlaceholderScreen

@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    WatchyPlaceholderScreen(
        title = "User Profile",
        destinationName = "11 / 12 (Profile)",
        description = "Manage your nickname, profile badge, watch statistics, favorites history, and friends list.",
        icon = Icons.Default.AccountCircle,
        canNavigateBack = true,
        onNavigateBack = onNavigateBack,
        primaryActionLabel = "Open Settings",
        onPrimaryAction = onNavigateSettings,
        secondaryActionLabel = "Back to Home",
        onSecondaryAction = onNavigateBack
    )
}
