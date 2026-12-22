package com.wachy.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.wachy.data.model.AppLanguage
import com.wachy.data.model.WachyPermissionType
import com.wachy.ui.components.WachyPermissionDialog
import com.wachy.ui.theme.Dimens
import com.wachy.ui.theme.WachyAccentPreset
import com.wachy.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: HomeViewModel,
    onNavigateBack: () -> Unit,
    onNavigateProfile: () -> Unit,
    onNavigateSystemMessages: () -> Unit = {},
    onLogout: () -> Unit = {},
    onLogoutAllDevices: () -> Unit = {},
    isRevokingAllSessions: Boolean = false,
    sessionErrorMessage: String? = null,
    onDismissSessionError: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    var isFriendAlertPickerOpen by remember { mutableStateOf(false) }
    var isLogoutAllDialogOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SECTION 1: ACCOUNT & PROFILE
            item {
                SettingsSectionHeader("Account & Identity")
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        SettingsNavigationRow(
                            icon = Icons.Outlined.Person,
                            title = "User Profile",
                            subtitle = "Manage name, avatar, watch statistics & friends",
                            onClick = onNavigateProfile
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        SettingsNavigationRow(
                            icon = Icons.Outlined.Campaign,
                            title = "Wachy Messages",
                            subtitle = "Official announcements & system updates",
                            onClick = onNavigateSystemMessages
                        )
                    }
                }
            }

            // PRIVACY SETTINGS
            item {
                SettingsSectionHeader("Privacy")
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        SettingsToggleRow(
                            icon = Icons.Outlined.Visibility,
                            title = "Show my online status",
                            subtitle = if (uiState.showOnlineStatus) {
                                "Other users can see when you are online"
                            } else {
                                "Your online status is hidden from other users"
                            },
                            isChecked = uiState.showOnlineStatus,
                            onCheckedChange = { viewModel.toggleShowOnlineStatus() }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                        SettingsToggleRow(
                            icon = Icons.Outlined.AccessTime,
                            title = "Show my last seen",
                            subtitle = if (uiState.lastSeenVisible) {
                                "Other users can see your last active time"
                            } else {
                                "Your last active time is hidden from other users"
                            },
                            isChecked = uiState.lastSeenVisible,
                            onCheckedChange = { viewModel.toggleLastSeen() }
                        )
                    }
                }
            }

            // SECTION 2: PARTY & SOCIAL PREFERENCES
            item {
                SettingsSectionHeader("Watch Party Preferences")
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        // A. Invitations Toggle
                        SettingsToggleRow(
                            icon = Icons.Outlined.MailOutline,
                            title = "Invitations",
                            subtitle = if (uiState.invitationsAllowed) "Accept party invitations from everyone" else "Watch party invitations restricted",
                            isChecked = uiState.invitationsAllowed,
                            onCheckedChange = { viewModel.setInvitationsAllowed(it) }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                        // B. Friend Request Alerts Value Row
                        SettingsValueRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "Friend Request Alerts",
                            value = uiState.friendRequestAlertMode.name.lowercase().replaceFirstChar { it.uppercase() },
                            onClick = { isFriendAlertPickerOpen = true }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                        // C. NSFW Content Filter Toggle
                        SettingsToggleRow(
                            icon = Icons.Outlined.Shield,
                            title = "NSFW / Mature Content",
                            subtitle = if (uiState.nsfwContentEnabled) "Mature content allowed (18+)" else "Filtered (Hide 18+ rooms)",
                            isChecked = uiState.nsfwContentEnabled,
                            onCheckedChange = { viewModel.toggleNsfwContent() }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                        // D. Picture-in-Picture (PiP)
                        SettingsToggleRow(
                            icon = Icons.Outlined.PictureInPicture,
                            title = "Picture-in-Picture (PiP)",
                            subtitle = "Allow video playback to float when leaving the party screen",
                            isChecked = uiState.pipEnabled,
                            onCheckedChange = { viewModel.togglePip() }
                        )
                    }
                }
            }

            // SECTION 3: APPEARANCE (ACCENT COLOUR)
            item {
                val isDarkTheme = isSystemInDarkTheme()
                SettingsSectionHeader("Appearance")
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setAccentPickerOpen(true) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = "App Accent Colour",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = "App Accent Colour",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Personalize buttons, icons, switches & highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(uiState.accentPreset.primaryFor(isDarkTheme))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                                Text(
                                    text = uiState.accentPreset.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Choose Accent Colour",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // SECTION 4: APP LANGUAGE & LOCALIZATION
            item {
                SettingsSectionHeader("Language & Display")
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        SettingsValueRow(
                            icon = Icons.Outlined.Language,
                            title = "App Language",
                            value = "${uiState.selectedLanguage.flag} ${uiState.selectedLanguage.nativeName}",
                            onClick = { viewModel.setLanguagePickerOpen(true) }
                        )
                    }
                }
            }



            // SECTION 5: DANGER ZONE & LOGOUT
            item {
                SettingsSectionHeader("Session")
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        SettingsNavigationRow(
                            icon = Icons.Default.ExitToApp,
                            title = "Log Out",
                            subtitle = "Sign out from this device only",
                            tint = Color(0xFFFF7675),
                            onClick = onLogout
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        SettingsNavigationRow(
                            icon = Icons.Outlined.Devices,
                            title = if (isRevokingAllSessions) "Revoking All Sessions..." else "Log Out from All Devices",
                            subtitle = "Terminate all active sessions including this device",
                            tint = Color(0xFFD63031),
                            onClick = {
                                if (!isRevokingAllSessions) {
                                    onDismissSessionError()
                                    isLogoutAllDialogOpen = true
                                }
                            }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Wachy v1.0.0 (Build 42)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Watch it together • Synchronized Streaming",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }

    // NSFW Content Confirmation Dialog (Modular Age-Gate Preparation)
    if (uiState.isNsfwNoticeOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissNsfwNotice() },
            icon = {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Mature Content",
                    tint = Color(0xFFFFD166),
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Mature Content Notice",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "You are enabling mature/NSFW party rooms. Age-gating and formal identity eligibility will be required in a future release. Confirm you wish to reveal mature room listings?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmNsfwContent() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Confirm (18+)")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissNsfwNotice() }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Friend Request Alert Picker Dialog
    if (isFriendAlertPickerOpen) {
        AlertDialog(
            onDismissRequest = { isFriendAlertPickerOpen = false },
            title = {
                Text(
                    text = "Friend Request Alerts",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.wachy.data.model.FriendRequestAlertMode.entries.forEach { mode ->
                        val isSelected = uiState.friendRequestAlertMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setFriendRequestAlertMode(mode)
                                    isFriendAlertPickerOpen = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (mode == com.wachy.data.model.FriendRequestAlertMode.POPUP) "Show immediate in-app popup on arrival" else "Add to notifications without interruption",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { isFriendAlertPickerOpen = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Language Picker Dialog
    if (uiState.isLanguagePickerOpen) {
        LanguagePickerDialog(
            currentLanguage = uiState.selectedLanguage,
            onSelect = { viewModel.selectLanguage(it) },
            onDismiss = { viewModel.setLanguagePickerOpen(false) }
        )
    }

    // Accent Colour Picker Dialog
    if (uiState.isAccentPickerOpen) {
        AccentColourPickerDialog(
            currentAccent = uiState.accentPreset,
            onSelect = { viewModel.selectAccent(it) },
            onReset = { viewModel.selectAccent(WachyAccentPreset.DEFAULT) },
            onDismiss = { viewModel.setAccentPickerOpen(false) }
        )
    }

    // Confirm Log Out from All Devices
    if (isLogoutAllDialogOpen) {
        AlertDialog(
            onDismissRequest = { if (!isRevokingAllSessions) isLogoutAllDialogOpen = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Devices,
                    contentDescription = null,
                    tint = Color(0xFFD63031),
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text("Log Out from All Devices?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "All active Wachy sessions across every device — including this device — will be terminated. Ordinary Log Out affects only this device.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isLogoutAllDialogOpen = false
                        onLogoutAllDevices()
                    },
                    enabled = !isRevokingAllSessions,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD63031),
                        contentColor = Color.White
                    )
                ) {
                    Text("Log Out All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { isLogoutAllDialogOpen = false },
                    enabled = !isRevokingAllSessions
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Honest Session Revocation Error Dialog (never falsely logs user out on failure)
    if (!sessionErrorMessage.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = onDismissSessionError,
            icon = {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text("Couldn't Log Out All Devices", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = sessionErrorMessage,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = onDismissSessionError) {
                    Text("OK")
                }
            }
        )
    }

    // Active Permission Request Dialog
    uiState.activePermissionRequest?.let { permissionType ->
        WachyPermissionDialog(
            permissionType = permissionType,
            onGrant = { viewModel.grantCurrentPermission() },
            onDismiss = { viewModel.dismissPermissionDialog() }
        )
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!isChecked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val resolvedTint = tint ?: MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = resolvedTint,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tint != null) tint else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Go",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun SettingsValueRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Edit",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    isGranted: Boolean,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (!isGranted) onRequest() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isGranted) Color(0xFF00B894) else Color(0xFFFF7675),
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isGranted) "Permission Granted" else "Tap to Grant Permission",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isGranted) Color(0xFF00B894) else Color(0xFFFF7675)
                )
            }
        }

        if (isGranted) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Granted",
                tint = Color(0xFF00B894),
                modifier = Modifier.size(20.dp)
            )
        } else {
            Button(
                onClick = onRequest,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Allow", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun LanguagePickerDialog(
    currentLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Select Language",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(AppLanguage.values().toList()) { lang ->
                        val isSelected = lang == currentLanguage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    else Color.Transparent
                                )
                                .clickable { onSelect(lang) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${lang.flag}  ${lang.nativeName} (${lang.englishName})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun AccentColourPickerDialog(
    currentAccent: WachyAccentPreset,
    onSelect: (WachyAccentPreset) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDarkTheme = isSystemInDarkTheme()
    val previewPrimary = currentAccent.primaryFor(isDarkTheme)
    val previewOnPrimary = currentAccent.onPrimaryFor(isDarkTheme)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "App Accent Colour",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Applies instantly across Wachy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live Preview Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, previewPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(previewPrimary)
                                )
                                Text(
                                    text = "Live Preview · ${currentAccent.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Switch(
                                checked = true,
                                onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = previewOnPrimary,
                                    checkedTrackColor = previewPrimary
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(previewPrimary)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Join Party",
                                    color = previewOnPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(previewPrimary.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Active Tab",
                                    color = previewPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { 0.68f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = previewPrimary,
                            trackColor = previewPrimary.copy(alpha = 0.2f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Swatch Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.heightIn(max = 290.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gridItems(WachyAccentPreset.entries) { preset ->
                        val isSelected = preset == currentAccent
                        val swatchColor = preset.primaryFor(isDarkTheme)
                        val checkColor = preset.onPrimaryFor(isDarkTheme)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) swatchColor.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) swatchColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(preset) }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = checkColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = preset.displayName,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) swatchColor else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onReset,
                        enabled = currentAccent != WachyAccentPreset.DEFAULT
                    ) {
                        Text(
                            text = "Reset to Default",
                            color = if (currentAccent != WachyAccentPreset.DEFAULT) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = previewPrimary,
                            contentColor = previewOnPrimary
                        )
                    ) {
                        Text("Done", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
