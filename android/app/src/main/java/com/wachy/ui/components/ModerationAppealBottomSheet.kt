package com.wachy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.data.model.AppealStatus
import com.wachy.data.model.AppealValidator
import com.wachy.data.model.ModerationActionRecord
import com.wachy.data.model.ModerationAppeal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared bottom sheet for viewing moderation details, submitting an appeal,
 * checking appeal status (Pending / Approved / Rejected), and reading Wachy Team responses.
 *
 * Security rule: Client never approves/rejects appeals or removes bans/restrictions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModerationAppealBottomSheet(
    action: ModerationActionRecord,
    existingAppeal: ModerationAppeal?,
    isSubmitting: Boolean,
    errorMessage: String?,
    confirmationMessage: String?,
    onSubmitAppeal: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var explanation by remember(action.id) { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val hasActivePending = existingAppeal?.status == AppealStatus.PENDING
    val inlineValidation = remember(explanation) {
        if (explanation.isEmpty()) null else AppealValidator.validateExplanation(explanation)
    }
    val canSubmit = !hasActivePending &&
            action.appealEligible &&
            !isSubmitting &&
            AppealValidator.validateExplanation(explanation) == null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (hasActivePending) "Appeal Status" else "Moderation Appeal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Issued by ${action.issuedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Moderation Action Details Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = action.actionType.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ModerationDurationPill(isPermanent = action.isPermanent || action.expiryDateMs == null)
                    }

                    if (!action.affectedFeature.isNullOrBlank()) {
                        Text(
                            text = "Scope: ${action.affectedFeature}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!action.reason.isNullOrBlank()) {
                        Text(
                            text = "Reason: ${action.reason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    )

                    Text(
                        text = "Start Date: ${formatModerationDate(action.startDateMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (action.isPermanent || action.expiryDateMs == null) {
                            "Expiry: No automatic expiry (permanent)"
                        } else {
                            "Expiry Date: ${formatModerationDate(action.expiryDateMs)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (action.isPermanent || action.expiryDateMs == null) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (action.isPermanent || action.expiryDateMs == null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            // Existing Appeal Status & Wachy Team Response
            if (existingAppeal != null) {
                ExistingAppealCard(appeal = existingAppeal)
            }

            // Confirmation Banner
            if (!confirmationMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF00B894).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(0xFF00B894).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF00B894),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = confirmationMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Error Banner
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Submit New Appeal Form (hidden while an active PENDING appeal exists)
            when {
                !action.appealEligible -> {
                    Text(
                        text = "Appeals are not available for this moderation action.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                hasActivePending -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "An active appeal is already under review. Duplicate submissions are disabled until the Wachy Team responds.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (existingAppeal?.status == AppealStatus.REJECTED) {
                                "Submit a New Appeal"
                            } else {
                                "Explain Your Appeal"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = explanation,
                            onValueChange = {
                                if (it.length <= AppealValidator.MAX_EXPLANATION_LENGTH) {
                                    explanation = it
                                }
                            },
                            placeholder = {
                                Text("Share clear details to help the Wachy Team review this action...")
                            },
                            minLines = 4,
                            maxLines = 6,
                            isError = inlineValidation != null,
                            supportingText = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = inlineValidation ?: "Reviewed exclusively by the Wachy Team.",
                                        color = if (inlineValidation != null) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text("${explanation.length}/${AppealValidator.MAX_EXPLANATION_LENGTH}")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = { onSubmitAppeal(explanation) },
                        enabled = canSubmit,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Submitting Appeal...")
                        } else {
                            Text("Submit Appeal", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Server-authority disclosure
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp).padding(top = 2.dp)
                )
                Text(
                    text = "Preview mode: Supabase backend is not connected yet. Appeals are saved locally and are never auto-approved; actual restriction changes are strictly server-authoritative.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun ExistingAppealCard(appeal: ModerationAppeal) {
    val (bg, fg) = appealStatusColors(appeal.status)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppealStatusBadge(status = appeal.status)
                Text(
                    text = formatModerationDate(appeal.submittedAtMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Your Appeal:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = appeal.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!appeal.teamResponse.isNullOrBlank()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                )
                Text(
                    text = "Wachy Team Response" + (appeal.respondedAtMs?.let { " • ${formatModerationDate(it)}" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
                Text(
                    text = appeal.teamResponse,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun ModerationDurationPill(isPermanent: Boolean) {
    val color = if (isPermanent) MaterialTheme.colorScheme.error else Color(0xFFF39C12)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = if (isPermanent) "Permanent" else "Temporary",
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AppealStatusBadge(status: AppealStatus) {
    val (bg, fg) = appealStatusColors(status)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg.copy(alpha = 0.18f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = status.displayName,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun appealStatusColors(status: AppealStatus): Pair<Color, Color> = when (status) {
    AppealStatus.PENDING -> Color(0xFFF39C12) to Color(0xFFD68910)
    AppealStatus.APPROVED -> Color(0xFF00B894) to Color(0xFF009B7D)
    AppealStatus.REJECTED -> Color(0xFFD63031) to Color(0xFFE15B5B)
    AppealStatus.NONE -> Color(0xFF636E72) to Color(0xFF95A5A6)
}

fun formatModerationDate(timestampMs: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return sdf.format(Date(timestampMs))
}
