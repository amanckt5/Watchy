package com.wachy.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Wachy bottom navigation vector icon set.
 * Built on a mathematically symmetric 24x24 geometric grid (center 12, 12)
 * with consistent rounded stroke weights, optical alignment, and crisp
 * transparent cutouts on selected states.
 */

@Composable
fun WachyHomeNavIcon(
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val housePath = remember {
        Path().apply {
            moveTo(10.85f, 3.85f)
            cubicTo(11.52f, 3.30f, 12.48f, 3.30f, 13.15f, 3.85f)
            lineTo(19.75f, 9.25f)
            cubicTo(20.22f, 9.64f, 20.50f, 10.22f, 20.50f, 10.83f)
            lineTo(20.50f, 18.00f)
            cubicTo(20.50f, 19.38f, 19.38f, 20.50f, 18.00f, 20.50f)
            lineTo(6.00f, 20.50f)
            cubicTo(4.62f, 20.50f, 3.50f, 19.38f, 3.50f, 18.00f)
            lineTo(3.50f, 10.83f)
            cubicTo(3.50f, 10.22f, 3.78f, 9.64f, 4.25f, 9.25f)
            close()
        }
    }
    val doorStrokePath = remember {
        Path().apply {
            moveTo(9.35f, 20.50f)
            lineTo(9.35f, 16.00f)
            cubicTo(9.35f, 14.54f, 10.54f, 13.35f, 12.00f, 13.35f)
            cubicTo(13.46f, 13.35f, 14.65f, 14.54f, 14.65f, 16.00f)
            lineTo(14.65f, 20.50f)
        }
    }
    val doorCutoutPath = remember {
        Path().apply {
            moveTo(9.30f, 20.75f)
            lineTo(9.30f, 16.05f)
            cubicTo(9.30f, 14.56f, 10.51f, 13.35f, 12.00f, 13.35f)
            cubicTo(13.49f, 13.35f, 14.70f, 14.56f, 14.70f, 16.05f)
            lineTo(14.70f, 20.75f)
            close()
        }
    }

    Canvas(
        modifier = modifier
            .size(iconSize)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        withTransform({
            scale(scaleX = size.width / 24f, scaleY = size.height / 24f, pivot = Offset.Zero)
        }) {
            if (selected) {
                drawPath(path = housePath, color = tint, style = Fill)
                drawPath(
                    path = doorCutoutPath,
                    color = Color.Transparent,
                    style = Fill,
                    blendMode = BlendMode.Clear
                )
            } else {
                drawPath(
                    path = housePath,
                    color = tint,
                    style = Stroke(width = 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = doorStrokePath,
                    color = tint,
                    style = Stroke(width = 1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

@Composable
fun WachyChatsNavIcon(
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val bubblePath = remember {
        Path().apply {
            moveTo(7.40f, 4.10f)
            lineTo(16.60f, 4.10f)
            cubicTo(18.75f, 4.10f, 20.50f, 5.85f, 20.50f, 8.00f)
            lineTo(20.50f, 13.00f)
            cubicTo(20.50f, 15.15f, 18.75f, 16.90f, 16.60f, 16.90f)
            lineTo(10.55f, 16.90f)
            lineTo(6.25f, 19.95f)
            cubicTo(5.78f, 20.28f, 5.13f, 19.95f, 5.13f, 19.37f)
            lineTo(5.13f, 16.22f)
            cubicTo(4.13f, 15.52f, 3.50f, 14.34f, 3.50f, 13.00f)
            lineTo(3.50f, 8.00f)
            cubicTo(3.50f, 5.85f, 5.25f, 4.10f, 7.40f, 4.10f)
            close()
        }
    }

    Canvas(
        modifier = modifier
            .size(iconSize)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        withTransform({
            scale(scaleX = size.width / 24f, scaleY = size.height / 24f, pivot = Offset.Zero)
        }) {
            val dotCenters = listOf(8.6f, 12.0f, 15.4f)
            if (selected) {
                drawPath(path = bubblePath, color = tint, style = Fill)
                dotCenters.forEach { cx ->
                    drawCircle(
                        color = Color.Transparent,
                        radius = 1.1f,
                        center = Offset(cx, 10.5f),
                        style = Fill,
                        blendMode = BlendMode.Clear
                    )
                }
            } else {
                drawPath(
                    path = bubblePath,
                    color = tint,
                    style = Stroke(width = 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                dotCenters.forEach { cx ->
                    drawCircle(
                        color = tint,
                        radius = 1.0f,
                        center = Offset(cx, 10.5f),
                        style = Fill
                    )
                }
            }
        }
    }
}

@Composable
fun WachyCreateNavIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        withTransform({
            scale(scaleX = size.width / 24f, scaleY = size.height / 24f, pivot = Offset.Zero)
        }) {
            drawLine(
                color = tint,
                start = Offset(12f, 5.5f),
                end = Offset(12f, 18.5f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(5.5f, 12f),
                end = Offset(18.5f, 12f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun WachyGlobalChatNavIcon(
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val meridianRect = remember { Rect(8.2f, 3.5f, 15.8f, 20.5f) }
    val globePath = remember {
        Path().apply {
            addOval(Rect(3.5f, 3.5f, 20.5f, 20.5f))
        }
    }
    val meridianPath = remember {
        Path().apply {
            addOval(meridianRect)
        }
    }

    Canvas(
        modifier = modifier
            .size(iconSize)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        withTransform({
            scale(scaleX = size.width / 24f, scaleY = size.height / 24f, pivot = Offset.Zero)
        }) {
            if (selected) {
                drawPath(path = globePath, color = tint, style = Fill)
                drawPath(
                    path = meridianPath,
                    color = Color.Transparent,
                    style = Stroke(width = 1.6f),
                    blendMode = BlendMode.Clear
                )
                drawLine(
                    color = Color.Transparent,
                    start = Offset(3.5f, 12f),
                    end = Offset(20.5f, 12f),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Clear
                )
            } else {
                drawPath(
                    path = globePath,
                    color = tint,
                    style = Stroke(width = 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = meridianPath,
                    color = tint,
                    style = Stroke(width = 1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawLine(
                    color = tint,
                    start = Offset(3.8f, 12f),
                    end = Offset(20.2f, 12f),
                    strokeWidth = 1.55f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun WachyProfileNavIcon(
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val shoulderStroke = remember {
        Path().apply {
            moveTo(6.4f, 19.2f)
            cubicTo(7.1f, 15.8f, 9.3f, 14.3f, 12.0f, 14.3f)
            cubicTo(14.7f, 14.3f, 16.9f, 15.8f, 17.6f, 19.2f)
        }
    }
    val shoulderCutout = remember {
        Path().apply {
            moveTo(6.3f, 19.8f)
            cubicTo(7.0f, 15.7f, 9.2f, 14.1f, 12.0f, 14.1f)
            cubicTo(14.8f, 14.1f, 17.0f, 15.7f, 17.7f, 19.8f)
            close()
        }
    }

    Canvas(
        modifier = modifier
            .size(iconSize)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        withTransform({
            scale(scaleX = size.width / 24f, scaleY = size.height / 24f, pivot = Offset.Zero)
        }) {
            if (selected) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(3.5f, 3.5f),
                    size = Size(17f, 17f),
                    cornerRadius = CornerRadius(5.5f, 5.5f),
                    style = Fill
                )
                drawCircle(
                    color = Color.Transparent,
                    radius = 2.75f,
                    center = Offset(12f, 9.4f),
                    style = Fill,
                    blendMode = BlendMode.Clear
                )
                drawPath(
                    path = shoulderCutout,
                    color = Color.Transparent,
                    style = Fill,
                    blendMode = BlendMode.Clear
                )
            } else {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(3.5f, 3.5f),
                    size = Size(17f, 17f),
                    cornerRadius = CornerRadius(5.5f, 5.5f),
                    style = Stroke(width = 1.85f)
                )
                drawCircle(
                    color = tint,
                    radius = 2.55f,
                    center = Offset(12f, 9.4f),
                    style = Stroke(width = 1.75f)
                )
                drawPath(
                    path = shoulderStroke,
                    color = tint,
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun WachyRecentPeopleNavIcon(
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val primaryShouldersStroke = remember {
        Path().apply {
            moveTo(3.6f, 19.6f)
            cubicTo(4.0f, 15.85f, 6.2f, 14.1f, 9.0f, 14.1f)
            cubicTo(11.8f, 14.1f, 14.0f, 15.85f, 14.4f, 19.6f)
        }
    }
    val primaryShouldersFill = remember {
        Path().apply {
            moveTo(3.6f, 19.7f)
            cubicTo(4.0f, 15.85f, 6.2f, 14.0f, 9.0f, 14.0f)
            cubicTo(11.8f, 14.0f, 14.0f, 15.85f, 14.4f, 19.7f)
            cubicTo(14.44f, 20.12f, 14.10f, 20.45f, 13.68f, 20.45f)
            lineTo(4.32f, 20.45f)
            cubicTo(3.90f, 20.45f, 3.56f, 20.12f, 3.6f, 19.7f)
            close()
        }
    }
    val secondaryShouldersStroke = remember {
        Path().apply {
            moveTo(15.2f, 14.8f)
            cubicTo(17.55f, 15.0f, 19.4f, 16.5f, 19.95f, 19.6f)
        }
    }
    val secondaryShouldersFill = remember {
        Path().apply {
            moveTo(15.1f, 14.7f)
            cubicTo(17.6f, 14.95f, 19.55f, 16.5f, 20.1f, 19.7f)
            cubicTo(20.16f, 20.1f, 19.84f, 20.45f, 19.42f, 20.45f)
            lineTo(15.55f, 20.45f)
            cubicTo(15.35f, 18.0f, 14.85f, 16.25f, 14.15f, 15.05f)
            cubicTo(14.45f, 14.88f, 14.78f, 14.76f, 15.1f, 14.7f)
            close()
        }
    }
    val recentOrbitArc = remember {
        Path().apply {
            moveTo(13.2f, 3.9f)
            cubicTo(16.2f, 3.55f, 18.9f, 4.95f, 20.1f, 7.65f)
        }
    }
    val recentOrbitArrow = remember {
        Path().apply {
            moveTo(18.15f, 7.2f)
            lineTo(20.15f, 7.95f)
            lineTo(20.6f, 5.85f)
        }
    }

    Canvas(modifier = modifier.size(iconSize)) {
        withTransform({
            scale(scaleX = size.width / 24f, scaleY = size.height / 24f, pivot = Offset.Zero)
        }) {
            if (selected) {
                drawCircle(
                    color = tint.copy(alpha = 0.42f),
                    radius = 2.2f,
                    center = Offset(15.8f, 10.3f),
                    style = Fill
                )
                drawPath(
                    path = secondaryShouldersFill,
                    color = tint.copy(alpha = 0.42f),
                    style = Fill
                )
                drawCircle(
                    color = tint,
                    radius = 2.85f,
                    center = Offset(9.0f, 9.2f),
                    style = Fill
                )
                drawPath(path = primaryShouldersFill, color = tint, style = Fill)
                drawPath(
                    path = recentOrbitArc,
                    color = tint,
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = recentOrbitArrow,
                    color = tint,
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawCircle(
                    color = tint,
                    radius = 2.65f,
                    center = Offset(9.0f, 9.2f),
                    style = Stroke(width = 1.85f)
                )
                drawPath(
                    path = primaryShouldersStroke,
                    color = tint,
                    style = Stroke(width = 1.85f, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = tint,
                    radius = 2.1f,
                    center = Offset(15.8f, 10.3f),
                    style = Stroke(width = 1.7f)
                )
                drawPath(
                    path = secondaryShouldersStroke,
                    color = tint,
                    style = Stroke(width = 1.7f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = recentOrbitArc,
                    color = tint,
                    style = Stroke(width = 1.7f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = recentOrbitArrow,
                    color = tint,
                    style = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
