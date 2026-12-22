package com.wachy.ui.screens.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.data.model.AppealStatus
import com.wachy.data.model.ModerationActionRecord
import com.wachy.data.model.ModerationAppeal
import com.wachy.data.model.NotificationCategory
import com.wachy.data.model.WachyNotification
import com.wachy.ui.components.AppealStatusBadge
import com.wachy.ui.components.ModerationAppealBottomSheet
import com.wachy.ui.components.WachySubtleToastBanner
import com.wachy.ui.theme.Dimens
import com.wachy.viewmodel.NotificationsViewModel

/**
 * Wachy-Wide Shared Notification Center
 *
 * Categories:
 * - Security (new logins, account security alerts, moderation notices + appeal access)
 * - Invitations (room, watch party, and hangout invites)
 * - Friend Requests (incoming requests, accepted/declined updates, friend activity)
 *
 * All notifications remain strictly inside this center (no popup interruptions).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedCategory by remember { mutableStateOf<NotificationCategory?>(null) }
    var pendingDeleteSecurity by remember { mutableStateOf<WachyNotification?>(null) }
    var activeAppealAction by remember { mutableStateOf<ModerationActionRecord?>(null) }

    val filteredList = remember(uiState.notifications, selectedCategory) {
        uiState.filtered(selectedCategory)
    }
    val unreadInCurrentTab = remember(uiState.notifications, selectedCategory) {
        uiState.countUnread(selectedCategory)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Notifications",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            val totalUnread = uiState.countUnread(null)
                            if (totalUnread > 0) {
                                Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                    Text(
                                        text = "$totalUnread",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        if (unreadInCurrentTab > 0) {
                            TextButton(onClick = { viewModel.markAllAsRead(selectedCategory) }) {
                                Text(
                                    text = "Mark Read",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Compact Category Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationFilterTab(
                        label = "All",
                        unreadCount = uiState.countUnread(null),
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null }
                    )
                    NotificationCategory.entries.forEach { category ->
                        NotificationFilterTab(
                            label = category.displayName,
                            unreadCount = uiState.countUnread(category),
                            selected = selectedCategory == category,
                            accentColor = categoryVisuals(category).accent,
                            onClick = { selectedCategory = category }
                        )
                    }
                }

                // Clear preview-mode banner while Supabase is not connected
                if (!viewModel.isBackendConnected) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Preview data • Real-time sync & audit logs connect once Supabase backend setup is complete.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        uiState.isLoading -> {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        }
                        uiState.errorMessage != null -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(Dimens.spacingLg),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = uiState.errorMessage ?: "Unable to load notifications.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(onClick = { viewModel.refresh() }) {
                                    Text("Retry")
                                }
                            }
                        }
                        filteredList.isEmpty() -> {
                            EmptyNotificationsView(category = selectedCategory)
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    top = 8.dp,
                                    end = 16.dp,
                                    bottom = 28.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(
                                    items = filteredList,
                                    key = { it.id },
                                    contentType = { it.category.name }
                                ) { notification ->
                                    val modAction = notification.moderationActionId?.let { uiState.moderationActions[it] }
                                    val appeal = notification.moderationActionId?.let { uiState.latestAppeals[it] }
                                    NotificationCard(
                                        notification = notification,
                                        moderationAction = modAction,
                                        latestAppeal = appeal,
                                        onMarkRead = {
                                            if (!notification.isRead) {
                                                viewModel.markAsRead(notification.id)
                                            }
                                        },
                                        onDeleteSecurity = if (notification.category == NotificationCategory.SECURITY) {
                                            { pendingDeleteSecurity = notification }
                                        } else null,
                                        onOpenAppeal = modAction?.let { action ->
                                            {
                                                if (!notification.isRead) {
                                                    viewModel.markAsRead(notification.id)
                                                }
                                                viewModel.clearAppealState()
                                                activeAppealAction = action
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        WachySubtleToastBanner(
            visible = !uiState.feedbackMessage.isNullOrBlank(),
            message = uiState.feedbackMessage.orEmpty(),
            onDismiss = { viewModel.clearFeedback() }
        )
    }

    // Confirm permanent deletion of a Security notification from visible feed ONLY
    pendingDeleteSecurity?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSecurity = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text("Delete Security Alert?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "\"${target.title}\" will be permanently removed from your visible notification feed. Protected security audit records remain securely preserved and cannot be deleted from here.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSecurityNotification(target.id)
                        pendingDeleteSecurity = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete from Feed")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSecurity = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Moderation Appeal Bottom Sheet (shared with System Messages)
    activeAppealAction?.let { action ->
        ModerationAppealBottomSheet(
            action = action,
            existingAppeal = uiState.latestAppeals[action.id],
            isSubmitting = uiState.isSubmittingAppeal,
            errorMessage = uiState.appealError,
            confirmationMessage = uiState.appealSubmittedConfirmation,
            onSubmitAppeal = { explanation ->
                viewModel.submitAppeal(action.id, explanation)
            },
            onDismiss = {
                activeAppealAction = null
                viewModel.clearAppealState()
            }
        )
    }
}

private data class NotificationVisuals(
    val icon: ImageVector,
    val accent: Color
)

private fun categoryVisuals(category: NotificationCategory): NotificationVisuals = when (category) {
    NotificationCategory.SECURITY -> NotificationVisuals(Icons.Default.Security, Color(0xFFE15B5B))
    NotificationCategory.INVITATIONS -> NotificationVisuals(Icons.Default.Tv, Color(0xFF7C6AE6))
    NotificationCategory.FRIEND_REQUESTS -> NotificationVisuals(Icons.Default.PersonAdd, Color(0xFF00A896))
}

@Composable
private fun NotificationFilterTab(
    label: String,
    unreadCount: Int,
    selected: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) accentColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) Color.White.copy(alpha = 0.28f) else accentColor.copy(alpha = 0.20f))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$unreadCount",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: WachyNotification,
    moderationAction: ModerationActionRecord?,
    latestAppeal: ModerationAppeal?,
    onMarkRead: () -> Unit,
    onDeleteSecurity: (() -> Unit)?,
    onOpenAppeal: (() -> Unit)?
) {
    val visuals = categoryVisuals(notification.category)
    val icon = if (moderationAction != null) Icons.Default.Gavel else visuals.icon
    val accent = visuals.accent

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (!notification.isRead) {
            accent.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (!notification.isRead) 1.2.dp else 1.dp,
            color = if (!notification.isRead) {
                accent.copy(alpha = 0.36f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onMarkRead() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Distinct Category Icon Container
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = notification.category.displayName,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = notification.category.displayName,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!notification.isRead) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                            Text(
                                text = formatNotificationTime(notification.timestampMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (!notification.isRead) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = notification.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }

            // Footer Actions (Mark read, Appeal / Status, Delete for Security)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (latestAppeal != null) {
                        AppealStatusBadge(status = latestAppeal.status)
                    }
                    if (!notification.isRead) {
                        TextButton(
                            onClick = onMarkRead,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark Read", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onOpenAppeal != null && moderationAction?.appealEligible == true) {
                        OutlinedButton(
                            onClick = onOpenAppeal,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                text = when (latestAppeal?.status) {
                                    AppealStatus.PENDING -> "View Appeal"
                                    AppealStatus.REJECTED, AppealStatus.APPROVED -> "Appeal Details"
                                    else -> "Appeal"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                    if (onDeleteSecurity != null) {
                        IconButton(
                            onClick = onDeleteSecurity,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete security notification from feed",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNotificationsView(category: NotificationCategory?) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Dimens.spacingLg)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (category != null) categoryVisuals(category).icon else Icons.Default.NotificationsNone,
                contentDescription = null,
                tint = if (category != null) categoryVisuals(category).accent else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(Dimens.spacingMd))
        Text(
            text = if (category == null) "You're All Caught Up" else "No ${category.displayName} Alerts",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(Dimens.spacingSm))
        Text(
            text = when (category) {
                NotificationCategory.SECURITY -> "New sign-ins, security alerts, and Wachy Team moderation notices will appear here."
                NotificationCategory.INVITATIONS -> "Room, Watch Party, and Hangout invitations will appear here."
                NotificationCategory.FRIEND_REQUESTS -> "Incoming friend requests and friend updates will appear here."
                null -> "Security alerts, party invitations, and friend requests will appear here without popup interruptions."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatNotificationTime(timestampMs: Long): String {
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        days > 0 -> "${days}d ago"
        hours > 0 -> "${hours}h ago"
        mins > 0 -> "${mins}m ago"
        else -> "Just now"
    }
}
