package com.wachy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wachy.data.model.WachyPermissionType
import com.wachy.ui.theme.Dimens

@Composable
fun WachyPermissionDialog(
    permissionType: WachyPermissionType,
    onGrant: () -> Unit,
    onDismiss: () -> Unit
) {
    val (icon: ImageVector, title: String, description: String, grantLabel: String) = when (permissionType) {
        WachyPermissionType.NOTIFICATIONS -> Quadruple(
            Icons.Default.Notifications,
            "Enable Notifications?",
            "Stay in the loop with party invites from friends, new room mentions, and watch party starting alerts.",
            "Allow Notifications"
        )
        WachyPermissionType.MICROPHONE -> Quadruple(
            Icons.Default.Mic,
            "Microphone Access",
            "Wachy needs microphone access so your friends can hear your voice and reactions in voice-enabled watch parties.",
            "Allow Microphone"
        )
        WachyPermissionType.GALLERY_PHOTOS -> Quadruple(
            Icons.Default.PhotoLibrary,
            "Photos & Media Access",
            "Wachy uses the system photo picker so you can upload your custom profile avatar or share party cover pictures.",
            "Choose Photos"
        )
        WachyPermissionType.CAMERA -> Quadruple(
            Icons.Default.CameraAlt,
            "Camera Access",
            "Wachy needs camera access if you wish to take a live photo for your profile avatar.",
            "Allow Camera"
        )
        WachyPermissionType.LOCATION -> Quadruple(
            Icons.Default.LocationOn,
            "Location Access",
            "Wachy uses your approximate location to connect you with nearby watch parties and local community discussions.",
            "Allow Location"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Icon Header
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.spacingMd))

                // Title
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(Dimens.spacingSm))

                // Description
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(Dimens.spacingLg))

                // Action Buttons
                Button(
                    onClick = {
                        onGrant()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = grantLabel,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Not Now",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
