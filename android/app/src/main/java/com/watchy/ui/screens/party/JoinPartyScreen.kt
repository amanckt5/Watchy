package com.watchy.ui.screens.party

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.runtime.Composable
import com.watchy.ui.components.WatchyPlaceholderScreen

@Composable
fun JoinPartyScreen(
    onPartyJoined: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    WatchyPlaceholderScreen(
        title = "Join Watch Party",
        destinationName = "7 / 12 (Join Party)",
        description = "Enter the 6-digit party code or tap an invite link from your friends to join instantly.",
        icon = Icons.Default.MeetingRoom,
        canNavigateBack = true,
        onNavigateBack = onNavigateBack,
        primaryActionLabel = "Enter Party Lobby",
        onPrimaryAction = { onPartyJoined("mock_party_123") }
    )
}
