package com.wachy.ui.screens.messages

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.data.model.AppealStatus
import com.wachy.data.model.ModerationActionRecord
import com.wachy.data.model.ModerationAppeal
import com.wachy.data.model.SystemMessage
import com.wachy.data.model.SystemMessageCategory
import com.wachy.data.model.SystemMessagePriority
import com.wachy.ui.components.AppealStatusBadge
import com.wachy.ui.components.ModerationAppealBottomSheet
import com.wachy.ui.components.ModerationDurationPill
import com.wachy.viewmodel.SystemMessageViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemMessagesScreen(
    viewModel: SystemMessageViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedMessage by remember { mutableStateOf<SystemMessage?>(null) }
    var activeAppealAction by remember { mutableStateOf<ModerationActionRecord?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Wachy Messages",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (uiState.unreadCount > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.primary
                            ) {
                                Text("${uiState.unreadCount}", color = MaterialTheme.colorScheme.onPrimary, fontSize = 10.sp)
                            }
                        }
                    }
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
                actions = {
                    if (uiState.unreadCount > 0) {
                        TextButton(onClick = { viewModel.markAllAsRead() }) {
                            Text("Mark All Read", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = uiState.errorMessage ?: "An error occurred",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.refresh() }) {
                            Text("Retry")
                        }
                    }
                }
                uiState.messages.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MarkEmailRead,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No System Messages",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Official updates and administration announcements will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.messages, key = { it.id }) { message ->
                            val modAction = message.moderationAction
                            val appeal = modAction?.let { uiState.latestAppeals[it.id] }
                            SystemMessageCard(
                                message = message,
                                latestAppeal = appeal,
                                onClick = {
                                    selectedMessage = message
                                    if (!message.isRead) {
                                        viewModel.markAsRead(message.id)
                                    }
                                },
                                onOpenAppeal = modAction?.let { action ->
                                    {
                                        if (!message.isRead) {
                                            viewModel.markAsRead(message.id)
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

    // Message Details Dialog / View
    if (selectedMessage != null) {
        val msg = selectedMessage!!
        AlertDialog(
            onDismissRequest = { selectedMessage = null },
            title = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryBadge(category = msg.category)
                        Text(
                            text = formatDate(msg.timestampMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = msg.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "From: ${msg.sender}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = msg.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    )
                    msg.moderationAction?.let { action ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ModerationDurationPill(isPermanent = action.isPermanent || action.expiryDateMs == null)
                            uiState.latestAppeals[action.id]?.let { existing ->
                                AppealStatusBadge(status = existing.status)
                            }
                        }
                        if (action.isPermanent || action.expiryDateMs == null) {
                            Text(
                                text = "This restriction has no automatic expiry.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            dismissButton = msg.moderationAction?.takeIf { it.appealEligible }?.let { action ->
                {
                    val existing = uiState.latestAppeals[action.id]
                    OutlinedButton(onClick = {
                        selectedMessage = null
                        viewModel.clearAppealState()
                        activeAppealAction = action
                    }) {
                        Text(
                            when (existing?.status) {
                                AppealStatus.PENDING -> "View Appeal"
                                AppealStatus.REJECTED, AppealStatus.APPROVED -> "Appeal Details"
                                else -> "Appeal"
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedMessage = null }) {
                    Text("Close")
                }
            }
        )
    }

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

@Composable
fun SystemMessageCard(
    message: SystemMessage,
    latestAppeal: ModerationAppeal? = null,
    onClick: () -> Unit,
    onOpenAppeal: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (!message.isRead) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(category = message.category)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (message.priority == SystemMessagePriority.HIGH || message.priority == SystemMessagePriority.CRITICAL) {
                        Badge(containerColor = MaterialTheme.colorScheme.error) {
                            Text("Priority", color = MaterialTheme.colorScheme.onError, fontSize = 9.sp)
                        }
                    }
                    if (!message.isRead) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    Text(
                        text = formatRelativeTime(message.timestampMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = message.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = message.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (message.moderationAction != null) 4 else 2,
                overflow = TextOverflow.Ellipsis
            )

            message.moderationAction?.let { action ->
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModerationDurationPill(isPermanent = action.isPermanent || action.expiryDateMs == null)
                        if (latestAppeal != null) {
                            AppealStatusBadge(status = latestAppeal.status)
                        }
                    }
                    if (onOpenAppeal != null && action.appealEligible) {
                        OutlinedButton(
                            onClick = onOpenAppeal,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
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
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBadge(category: SystemMessageCategory) {
    val (bgColor, textColor) = when (category) {
        SystemMessageCategory.INFO -> Color(0xFF0984E3).copy(alpha = 0.15f) to Color(0xFF0984E3)
        SystemMessageCategory.IMPORTANT -> Color(0xFFE17055).copy(alpha = 0.15f) to Color(0xFFE17055)
        SystemMessageCategory.MAINTENANCE -> Color(0xFFF39C12).copy(alpha = 0.15f) to Color(0xFFF39C12)
        SystemMessageCategory.EMERGENCY -> Color(0xFFD63031).copy(alpha = 0.15f) to Color(0xFFD63031)
        SystemMessageCategory.UPDATE -> Color(0xFF00CEC9).copy(alpha = 0.15f) to Color(0xFF00CEC9)
        SystemMessageCategory.MODERATION -> Color(0xFFE15B5B).copy(alpha = 0.15f) to Color(0xFFE15B5B)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = category.displayName,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatDate(timestampMs: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.getDefault())
    return sdf.format(Date(timestampMs))
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diff = System.currentTimeMillis() - timestampMs
    val hours = diff / (1000 * 60 * 60)
    val days = hours / 24
    return when {
        days > 0 -> "${days}d ago"
        hours > 0 -> "${hours}h ago"
        else -> "Just now"
    }
}
