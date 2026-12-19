package com.wachy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.wachy.ui.theme.Dimens
import com.wachy.ui.theme.PillShape
import com.wachy.ui.theme.WachyOutline
import com.wachy.ui.theme.WachySecondary
import com.wachy.ui.theme.WachySurfaceVariant
import com.wachy.ui.theme.wachyAccentGradientEnd
import com.wachy.ui.theme.wachyAccentGradientMiddle
import com.wachy.ui.theme.wachyAccentGradientStart

enum class WachyButtonVariant {
    PRIMARY,
    SECONDARY,
    OUTLINED,
    TEXT,
    DANGER
}

@Composable
fun WachyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: WachyButtonVariant = WachyButtonVariant.PRIMARY,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    when (variant) {
        WachyButtonVariant.PRIMARY -> {
            val gradientStart = wachyAccentGradientStart()
            val gradientMiddle = wachyAccentGradientMiddle()
            val gradientEnd = wachyAccentGradientEnd()
            val containerModifier = if (enabled) {
                modifier
                    .height(Dimens.buttonHeightMedium)
                    .clip(PillShape)
                    .background(
                        Brush.linearGradient(
                            listOf(gradientStart, gradientMiddle, gradientEnd)
                        )
                    )
            } else {
                modifier.height(Dimens.buttonHeightMedium)
            }

            Button(
                onClick = onClick,
                modifier = containerModifier,
                enabled = enabled,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (enabled) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 1.dp,
                    disabledElevation = 0.dp
                ),
                contentPadding = PaddingValues(horizontal = Dimens.spacingXxl),
                content = content
            )
        }
        WachyButtonVariant.SECONDARY -> {
            Button(
                onClick = onClick,
                modifier = modifier.height(Dimens.buttonHeightMedium),
                enabled = enabled,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WachySecondary,
                    contentColor = Color(0xFF0F0F17)
                ),
                contentPadding = PaddingValues(horizontal = Dimens.spacingXxl),
                content = content
            )
        }
        WachyButtonVariant.OUTLINED -> {
            OutlinedButton(
                onClick = onClick,
                modifier = modifier.height(Dimens.buttonHeightMedium),
                enabled = enabled,
                shape = PillShape,
                border = BorderStroke(Dimens.borderThicknessThin, WachyOutline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = Dimens.spacingXxl),
                content = content
            )
        }
        WachyButtonVariant.TEXT -> {
            TextButton(
                onClick = onClick,
                modifier = modifier.height(Dimens.buttonHeightMedium),
                enabled = enabled,
                shape = PillShape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = PaddingValues(horizontal = Dimens.spacingLg),
                content = content
            )
        }
        WachyButtonVariant.DANGER -> {
            Button(
                onClick = onClick,
                modifier = modifier.height(Dimens.buttonHeightMedium),
                enabled = enabled,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF4757),
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = Dimens.spacingXxl),
                content = content
            )
        }
    }
}
