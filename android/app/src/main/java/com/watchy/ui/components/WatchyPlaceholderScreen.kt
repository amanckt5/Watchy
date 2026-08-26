package com.watchy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.watchy.ui.theme.Dimens
import com.watchy.ui.theme.WatchyBackground
import com.watchy.ui.theme.WatchyOnSurfaceVariant
import com.watchy.ui.theme.WatchyPrimary
import com.watchy.ui.theme.WatchySecondary
import com.watchy.ui.theme.WatchySurface

@Composable
fun WatchyPlaceholderScreen(
    title: String,
    destinationName: String,
    description: String,
    icon: ImageVector = Icons.Default.Info,
    canNavigateBack: Boolean = false,
    onNavigateBack: () -> Unit = {},
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Scaffold(
        topBar = {
            WatchyTopAppBar(
                title = title,
                canNavigateBack = canNavigateBack,
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = WatchyBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Dimens.screenPaddingHorizontal),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(WatchyPrimary.copy(alpha = 0.35f), WatchySurface)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = destinationName,
                    tint = WatchySecondary,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingXxl))

            WatchyBadge(
                text = "Screen $destinationName",
                style = BadgeStyle.HOST,
                showDot = false
            )

            Spacer(modifier = Modifier.height(Dimens.spacingMd))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(Dimens.spacingSm))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = WatchyOnSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Dimens.spacingLg)
            )

            Spacer(modifier = Modifier.height(Dimens.spacing3xl))

            if (primaryActionLabel != null && onPrimaryAction != null) {
                WatchyButton(
                    onClick = onPrimaryAction,
                    modifier = Modifier.fillMaxWidth(0.85f),
                    variant = WatchyButtonVariant.PRIMARY
                ) {
                    Text(primaryActionLabel)
                }
            }

            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(Dimens.spacingMd))
                WatchyButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier.fillMaxWidth(0.85f),
                    variant = WatchyButtonVariant.OUTLINED
                ) {
                    Text(secondaryActionLabel)
                }
            }
        }
    }
}
