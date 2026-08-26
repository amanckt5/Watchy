package com.watchy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.watchy.ui.theme.CardShape
import com.watchy.ui.theme.Dimens
import com.watchy.ui.theme.WatchyOutline
import com.watchy.ui.theme.WatchySurface

@Composable
fun WatchyCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = WatchySurface,
    borderColor: Color = WatchyOutline,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = CardShape,
            color = backgroundColor,
            border = BorderStroke(Dimens.borderThicknessThin, borderColor),
            shadowElevation = Dimens.cardElevation
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingLg),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = CardShape,
            color = backgroundColor,
            border = BorderStroke(Dimens.borderThicknessThin, borderColor),
            shadowElevation = Dimens.cardElevation
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingLg),
                content = content
            )
        }
    }
}
