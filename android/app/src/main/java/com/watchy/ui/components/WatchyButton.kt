package com.watchy.ui.components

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
import com.watchy.ui.theme.Dimens
import com.watchy.ui.theme.PillShape
import com.watchy.ui.theme.WatchyOutline
import com.watchy.ui.theme.WatchyPrimary
import com.watchy.ui.theme.WatchySecondary
import com.watchy.ui.theme.WatchySurfaceVariant

enum class WatchyButtonVariant {
    PRIMARY,
    SECONDARY,
    OUTLINED,
    TEXT,
    DANGER
}

@Composable
fun WatchyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: WatchyButtonVariant = WatchyButtonVariant.PRIMARY,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    when (variant) {
        WatchyButtonVariant.PRIMARY -> {
            Button(
                onClick = onClick,
                modifier = modifier.height(Dimens.buttonHeightMedium),
                enabled = enabled,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WatchyPrimary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = Dimens.spacingXxl),
                content = content
            )
        }
        WatchyButtonVariant.SECONDARY -> {
            Button(
                onClick = onClick,
                modifier = modifier.height(Dimens.buttonHeightMedium),
                enabled = enabled,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WatchySecondary,
                    contentColor = Color(0xFF0F0F17)
                ),
                contentPadding = PaddingValues(horizontal = Dimens.spacingXxl),
                content = content
            )
        }
        WatchyButtonVariant.OUTLINED -> {
            OutlinedButton(
                onClick = onClick,
                modifier = modifier.height(Dimens.buttonHeightMedium),
                enabled = enabled,
                shape = PillShape,
                border = BorderStroke(Dimens.borderThicknessThin, WatchyOutline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = Dimens.spacingXxl),
                content = content
            )
        }
        WatchyButtonVariant.TEXT -> {
            TextButton(
                onClick = onClick,
                modifier = modifier.height(Dimens.buttonHeightMedium),
                enabled = enabled,
                shape = PillShape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = WatchyPrimary
                ),
                contentPadding = PaddingValues(horizontal = Dimens.spacingLg),
                content = content
            )
        }
        WatchyButtonVariant.DANGER -> {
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
