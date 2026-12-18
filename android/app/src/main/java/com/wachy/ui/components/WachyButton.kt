package com.wachy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.wachy.ui.theme.Dimens
import com.wachy.ui.theme.PillShape
import com.wachy.ui.theme.WachyOutline
import com.wachy.ui.theme.WachyPrimary
import com.wachy.ui.theme.WachySecondary
import com.wachy.ui.theme.WachySurfaceVariant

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
            Button(
                onClick = onClick,
                modifier = modifier.height(Dimens.buttonHeightMedium),
                enabled = enabled,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WachyPrimary,
                    contentColor = Color.White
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
                    contentColor = WachyPrimary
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
