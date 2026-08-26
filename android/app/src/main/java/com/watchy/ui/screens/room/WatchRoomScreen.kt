package com.watchy.ui.screens.room

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.runtime.Composable
import com.watchy.ui.components.WatchyPlaceholderScreen

@Composable
fun WatchRoomScreen(
    partyId: String,
    onOpenChat: () -> Unit,
    onNavigateBack: () -> Unit
) {
    WatchyPlaceholderScreen(
        title = "Live Watch Room",
        destinationName = "9 / 12 (Watch Room)",
        description = "Synchronized video player canvas with host controls, floating participant avatars, and live emoji reactions.",
        icon = Icons.Default.LiveTv,
        canNavigateBack = true,
        onNavigateBack = onNavigateBack,
        primaryActionLabel = "Open Chat Overlay",
        onPrimaryAction = onOpenChat,
        secondaryActionLabel = "Return to Lobby",
        onSecondaryAction = onNavigateBack
    )
}
