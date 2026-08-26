package com.watchy.ui.screens.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.runtime.Composable
import com.watchy.ui.components.WatchyPlaceholderScreen

@Composable
fun HomeScreen(
    onNavigateCreateParty: () -> Unit,
    onNavigateJoinParty: () -> Unit,
    onNavigateProfile: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    WatchyPlaceholderScreen(
        title = "Watchy Hub",
        destinationName = "5 / 12 (Home)",
        description = "Discover active watch parties, your saved watch rooms, and start hosting with one tap.",
        icon = Icons.Default.Group,
        primaryActionLabel = "Host New Party",
        onPrimaryAction = onNavigateCreateParty,
        secondaryActionLabel = "Join with Room Code",
        onSecondaryAction = onNavigateJoinParty
    )
}
