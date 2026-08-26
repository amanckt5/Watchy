package com.watchy.ui.screens.party

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.runtime.Composable
import com.watchy.ui.components.WatchyPlaceholderScreen

@Composable
fun CreatePartyScreen(
    onPartyCreated: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    WatchyPlaceholderScreen(
        title = "Create a Watch Party",
        destinationName = "6 / 12 (Create Party)",
        description = "Configure room privacy, select initial media/stream source, and generate an invite code.",
        icon = Icons.Default.AddCircle,
        canNavigateBack = true,
        onNavigateBack = onNavigateBack,
        primaryActionLabel = "Create & Open Lobby",
        onPrimaryAction = { onPartyCreated("mock_party_123") }
    )
}
