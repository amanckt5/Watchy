package com.wachy.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ChevronRight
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
import com.wachy.ui.theme.WachyPrimary
import com.wachy.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: HomeViewModel,
    onNavigateBack: () -> Unit,
    onNavigateProfile: () -> Unit,
    onLogout: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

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
                        // A. Stop Invitations Toggle
                        SettingsToggleRow(
                            icon = Icons.Outlined.MailOutline,
                            title = "Stop Invitations",
                            subtitle = "Pause incoming watch party invites from non-friends",
                            isChecked = uiState.stopInvitations,
                            onCheckedChange = { viewModel.toggleStopInvitations() }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                        // B. NSFW Content Filter Toggle
                        SettingsToggleRow(
                            icon = Icons.Outlined.Shield,
                            title = "NSFW / Mature Content",
                            subtitle = if (uiState.nsfwContentEnabled) "Mature content visible (Age verification pending)" else "Hide mature and 18+ rooms",
                            isChecked = uiState.nsfwContentEnabled,
                            onCheckedChange = { viewModel.toggleNsfwContent() }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                        // C. Picture-in-Picture (PiP)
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

            // SECTION 3: APP LANGUAGE & LOCALIZATION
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

            // SECTION 4: APP PERMISSIONS
            item {
                SettingsSectionHeader("System Permissions")
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        PermissionStatusRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Notifications",
                            isGranted = uiState.grantedPermissions.contains(WachyPermissionType.NOTIFICATIONS),
                            onRequest = { viewModel.requestPermission(WachyPermissionType.NOTIFICATIONS) }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                        PermissionStatusRow(
                            icon = Icons.Outlined.Mic,
                            title = "Microphone",
                            isGranted = uiState.grantedPermissions.contains(WachyPermissionType.MICROPHONE),
                            onRequest = { viewModel.requestPermission(WachyPermissionType.MICROPHONE) }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                        PermissionStatusRow(
                            icon = Icons.Outlined.PhotoLibrary,
                            title = "Photos & Storage",
                            isGranted = uiState.grantedPermissions.contains(WachyPermissionType.GALLERY_PHOTOS),
                            onRequest = { viewModel.requestPermission(WachyPermissionType.GALLERY_PHOTOS) }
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
                            subtitle = "Sign out from this device",
                            tint = Color(0xFFFF7675),
                            onClick = onLogout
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
                    colors = ButtonDefaults.buttonColors(containerColor = WachyPrimary)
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

    // Language Picker Dialog
    if (uiState.isLanguagePickerOpen) {
        LanguagePickerDialog(
            currentLanguage = uiState.selectedLanguage,
            onSelect = { viewModel.selectLanguage(it) },
            onDismiss = { viewModel.setLanguagePickerOpen(false) }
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
        color = WachyPrimary,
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
                tint = WachyPrimary,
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
                checkedThumbColor = Color.White,
                checkedTrackColor = WachyPrimary
            )
        )
    }
}

@Composable
fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = WachyPrimary,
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
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tint != WachyPrimary) tint else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ChevronRight,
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
                tint = WachyPrimary,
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
                imageVector = Icons.AutoMirrored.Filled.ChevronRight,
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
                colors = ButtonDefaults.buttonColors(containerColor = WachyPrimary)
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
                                .background(if (isSelected) WachyPrimary.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable { onSelect(lang) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${lang.flag}  ${lang.nativeName} (${lang.englishName})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) WachyPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = WachyPrimary,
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
                    Text("Close", color = WachyPrimary)
                }
            }
        }
    }
}
