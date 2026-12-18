package com.wachy.ui.components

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
import com.wachy.ui.theme.Dimens
import com.wachy.ui.theme.WachyBackground
import com.wachy.ui.theme.WachyOnSurfaceVariant
import com.wachy.ui.theme.WachyPrimary
import com.wachy.ui.theme.WachySecondary
import com.wachy.ui.theme.WachySurface

@Composable
fun WachyPlaceholderScreen(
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
            WachyTopAppBar(
                title = title,
                canNavigateBack = canNavigateBack,
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = WachyBackground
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
                            colors = listOf(WachyPrimary.copy(alpha = 0.35f), WachySurface)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = destinationName,
                    tint = WachySecondary,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingXxl))

            WachyBadge(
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
                color = WachyOnSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Dimens.spacingLg)
            )

            Spacer(modifier = Modifier.height(Dimens.spacing3xl))

            if (primaryActionLabel != null && onPrimaryAction != null) {
                WachyButton(
                    onClick = onPrimaryAction,
                    modifier = Modifier.fillMaxWidth(0.85f),
                    variant = WachyButtonVariant.PRIMARY
                ) {
                    Text(primaryActionLabel)
                }
            }

            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(Dimens.spacingMd))
                WachyButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier.fillMaxWidth(0.85f),
                    variant = WachyButtonVariant.OUTLINED
                ) {
                    Text(secondaryActionLabel)
                }
            }
        }
    }
}
