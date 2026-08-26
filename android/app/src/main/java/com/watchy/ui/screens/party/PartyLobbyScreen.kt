package com.watchy.ui.screens.party

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.runtime.Composable
import com.watchy.ui.components.WatchyPlaceholderScreen

@Composable
fun PartyLobbyScreen(
    partyId: String,
    onStartWatch: () -> Unit,
    onOpenChat: () -> Unit,
    onLeaveParty: () -> Unit
) {
    WatchyPlaceholderScreen(
        title = "Party Lobby",
        destinationName = "8 / 12 (Party Lobby)",
        description = "Waiting room for members to join, check audio/video ready status, and vote on what to watch.",
        icon = Icons.Default.Diversity3,
        canNavigateBack = true,
        onNavigateBack = onLeaveParty,
        primaryActionLabel = "Start Watch Room",
        onPrimaryAction = onStartWatch,
        secondaryActionLabel = "Open Party Chat",
        onSecondaryAction = onOpenChat
    )
}
