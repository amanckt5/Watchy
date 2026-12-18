package com.wachy.ui.screens.chat

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.runtime.Composable
import com.wachy.ui.components.WachyPlaceholderScreen

@Composable
fun ChatScreen(
    partyId: String,
    onNavigateBack: () -> Unit
) {
    WachyPlaceholderScreen(
        title = "Room Chat",
        destinationName = "10 / 12 (Chat)",
        description = "Real-time room messaging, quick animated GIF stickers, timestamps, and spoiler-safe comments.",
        icon = Icons.Default.Forum,
        canNavigateBack = true,
        onNavigateBack = onNavigateBack,
        primaryActionLabel = "Back to Watch Room",
        onPrimaryAction = onNavigateBack
    )
}
