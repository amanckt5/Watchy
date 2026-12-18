package com.wachy.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
 * Exclusive custom vector icon set for Wachy bottom navigation.
 * Designed on a unified 24x24 geometric grid with soft rounded contours,
 * consistent stroke weight, and true transparent cutouts on selected states.
 */

@Composable
fun WachyHomeNavIcon(
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp
) {
    val housePath = remember {
        Path().apply {
            moveTo(11.15f, 3.65f)
            cubicTo(11.65f, 3.25f, 12.35f, 3.25f, 12.85f, 3.65f)
            lineTo(19.65f, 9.05f)
            cubicTo(20.1f, 9.4f, 20.35f, 9.95f, 20.35f, 10.52f)
            lineTo(20.35f, 17.85f)
            cubicTo(20.35f, 19.4f, 19.1f, 20.65f, 17.55f, 20.65f)
            lineTo(6.45f, 20.65f)
            cubicTo(4.9f, 20.65f, 3.65f, 19.4f, 3.65f, 17.85f)
            lineTo(3.65f, 10.52f)
            cubicTo(3.65f, 9.95f, 3.9f, 9.4f, 4.35f, 9.05f)
            close()
        }
    }
    val playPrismPath = remember {
        Path().apply {
            moveTo(10.1f, 11.1f)
            cubicTo(10.1f, 10.56f, 10.68f, 10.22f, 11.15f, 10.49f)
            lineTo(15.45f, 12.99f)
            cubicTo(15.92f, 13.26f, 15.92f, 13.94f, 15.45f, 14.21f)
            lineTo(11.15f, 16.71f)
            cubicTo(10.68f, 16.98f, 10.1f, 16.64f, 10.1f, 16.1f)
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
                    path = playPrismPath,
                    color = Color.Transparent,
                    style = Fill,
                    blendMode = BlendMode.Clear
                )
            } else {
                drawPath(
                    path = housePath,
                    color = tint,
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = playPrismPath,
                    color = tint,
                    style = Stroke(width = 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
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
    iconSize: Dp = 22.dp
) {
    val frontBubblePath = remember {
        Path().apply {
            moveTo(6.0f, 7.6f)
            lineTo(13.6f, 7.6f)
            cubicTo(15.15f, 7.6f, 16.4f, 8.85f, 16.4f, 10.4f)
            lineTo(16.4f, 14.8f)
            cubicTo(16.4f, 16.35f, 15.15f, 17.6f, 13.6f, 17.6f)
            lineTo(7.6f, 17.6f)
            lineTo(4.1f, 20.1f)
            cubicTo(3.75f, 20.35f, 3.25f, 20.08f, 3.3f, 19.65f)
            lineTo(3.65f, 16.85f)
            cubicTo(3.36f, 16.25f, 3.2f, 15.55f, 3.2f, 14.8f)
            lineTo(3.2f, 10.4f)
            cubicTo(3.2f, 8.85f, 4.45f, 7.6f, 6.0f, 7.6f)
            close()
        }
    }
    val backBubbleFullPath = remember {
        Path().apply {
            moveTo(11.8f, 3.4f)
            lineTo(18.0f, 3.4f)
            cubicTo(19.55f, 3.4f, 20.8f, 4.65f, 20.8f, 6.2f)
            lineTo(20.8f, 10.8f)
            cubicTo(20.8f, 11.65f, 20.42f, 12.42f, 19.82f, 12.94f)
            lineTo(20.25f, 14.65f)
            cubicTo(20.35f, 15.05f, 19.95f, 15.38f, 19.58f, 15.2f)
            lineTo(17.45f, 14.15f)
            lineTo(11.8f, 14.15f)
            cubicTo(10.25f, 14.15f, 9.0f, 12.9f, 9.0f, 11.35f)
            lineTo(9.0f, 6.2f)
            cubicTo(9.0f, 4.65f, 10.25f, 3.4f, 11.8f, 3.4f)
            close()
        }
    }
    val backBubblePeekPath = remember {
        Path().apply {
            moveTo(9.2f, 6.4f)
            lineTo(9.2f, 6.2f)
            cubicTo(9.2f, 4.65f, 10.45f, 3.4f, 12.0f, 3.4f)
            lineTo(18.0f, 3.4f)
            cubicTo(19.55f, 3.4f, 20.8f, 4.65f, 20.8f, 6.2f)
            lineTo(20.8f, 10.9f)
            cubicTo(20.8f, 11.68f, 20.45f, 12.4f, 19.9f, 12.9f)
            lineTo(20.3f, 14.55f)
            cubicTo(20.4f, 14.95f, 20.0f, 15.28f, 19.64f, 15.1f)
            lineTo(17.85f, 14.2f)
            lineTo(17.1f, 14.2f)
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
                drawPath(
                    path = backBubbleFullPath,
                    color = tint.copy(alpha = 0.34f),
                    style = Fill
                )
                drawPath(path = frontBubblePath, color = tint, style = Fill)
                drawLine(
                    color = Color.Transparent,
                    start = Offset(6.8f, 11.4f),
                    end = Offset(12.8f, 11.4f),
                    strokeWidth = 1.75f,
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Clear
                )
                drawLine(
                    color = Color.Transparent,
                    start = Offset(6.8f, 14.1f),
                    end = Offset(10.5f, 14.1f),
                    strokeWidth = 1.75f,
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Clear
                )
            } else {
                drawPath(
                    path = backBubblePeekPath,
                    color = tint,
                    style = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = frontBubblePath,
                    color = tint,
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawLine(
                    color = tint,
                    start = Offset(6.8f, 11.4f),
                    end = Offset(12.8f, 11.4f),
                    strokeWidth = 1.65f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(6.8f, 14.1f),
                    end = Offset(10.4f, 14.1f),
                    strokeWidth = 1.65f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun WachyCreateNavIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp
) {
    val topLeftBracket = remember {
        Path().apply {
            moveTo(5.2f, 8.2f)
            lineTo(5.2f, 6.8f)
            cubicTo(5.2f, 5.92f, 5.92f, 5.2f, 6.8f, 5.2f)
            lineTo(8.2f, 5.2f)
        }
    }
    val bottomRightBracket = remember {
        Path().apply {
            moveTo(15.8f, 18.8f)
            lineTo(17.2f, 18.8f)
            cubicTo(18.08f, 18.8f, 18.8f, 18.08f, 18.8f, 17.2f)
            lineTo(18.8f, 15.8f)
        }
    }

    Canvas(modifier = modifier.size(iconSize)) {
        withTransform({
            scale(scaleX = size.width / 24f, scaleY = size.height / 24f, pivot = Offset.Zero)
        }) {
            val bracketStroke = Stroke(width = 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(path = topLeftBracket, color = tint.copy(alpha = 0.58f), style = bracketStroke)
            drawPath(path = bottomRightBracket, color = tint.copy(alpha = 0.58f), style = bracketStroke)

            drawLine(
                color = tint,
                start = Offset(12f, 7.1f),
                end = Offset(12f, 16.9f),
                strokeWidth = 2.35f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(7.1f, 12f),
                end = Offset(16.9f, 12f),
                strokeWidth = 2.35f,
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
    iconSize: Dp = 22.dp
) {
    val globeBubblePath = remember {
        Path().apply {
            moveTo(11.8f, 3.6f)
            cubicTo(16.33f, 3.6f, 20.0f, 7.27f, 20.0f, 11.8f)
            cubicTo(20.0f, 13.45f, 19.51f, 14.99f, 18.67f, 16.28f)
            lineTo(19.85f, 19.35f)
            cubicTo(20.02f, 19.8f, 19.58f, 20.23f, 19.13f, 20.05f)
            lineTo(15.96f, 18.88f)
            cubicTo(14.74f, 19.59f, 13.32f, 20.0f, 11.8f, 20.0f)
            cubicTo(7.27f, 20.0f, 3.6f, 16.33f, 3.6f, 11.8f)
            cubicTo(3.6f, 7.27f, 7.27f, 3.6f, 11.8f, 3.6f)
            close()
        }
    }
    val leftMeridian = remember {
        Path().apply {
            moveTo(11.8f, 3.8f)
            cubicTo(9.45f, 6.15f, 8.65f, 8.9f, 8.65f, 11.8f)
            cubicTo(8.65f, 14.7f, 9.45f, 17.45f, 11.8f, 19.8f)
        }
    }
    val rightMeridian = remember {
        Path().apply {
            moveTo(11.8f, 3.8f)
            cubicTo(14.15f, 6.15f, 14.95f, 8.9f, 14.95f, 11.8f)
            cubicTo(14.95f, 14.7f, 14.15f, 17.45f, 11.8f, 19.8f)
        }
    }
    val equatorCurve = remember {
        Path().apply {
            moveTo(4.0f, 11.4f)
            quadraticBezierTo(11.8f, 13.1f, 19.6f, 11.4f)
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
                drawPath(path = globeBubblePath, color = tint, style = Fill)
                val cutoutStroke = Stroke(width = 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(
                    path = leftMeridian,
                    color = Color.Transparent,
                    style = cutoutStroke,
                    blendMode = BlendMode.Clear
                )
                drawPath(
                    path = rightMeridian,
                    color = Color.Transparent,
                    style = cutoutStroke,
                    blendMode = BlendMode.Clear
                )
                drawPath(
                    path = equatorCurve,
                    color = Color.Transparent,
                    style = cutoutStroke,
                    blendMode = BlendMode.Clear
                )
            } else {
                drawPath(
                    path = globeBubblePath,
                    color = tint,
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val innerStroke = Stroke(width = 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(path = leftMeridian, color = tint, style = innerStroke)
                drawPath(path = rightMeridian, color = tint, style = innerStroke)
                drawPath(path = equatorCurve, color = tint, style = innerStroke)
            }
        }
    }
}

@Composable
fun WachyProfileNavIcon(
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp
) {
    val squircleFramePath = remember {
        Path().apply {
            moveTo(9.2f, 3.6f)
            lineTo(14.8f, 3.6f)
            cubicTo(17.89f, 3.6f, 20.4f, 6.11f, 20.4f, 9.2f)
            lineTo(20.4f, 14.8f)
            cubicTo(20.4f, 17.89f, 17.89f, 20.4f, 14.8f, 20.4f)
            lineTo(9.2f, 20.4f)
            cubicTo(6.11f, 20.4f, 3.6f, 17.89f, 3.6f, 14.8f)
            lineTo(3.6f, 9.2f)
            cubicTo(3.6f, 6.11f, 6.11f, 3.6f, 9.2f, 3.6f)
            close()
        }
    }
    val shoulderArchStrokePath = remember {
        Path().apply {
            moveTo(6.8f, 18.5f)
            cubicTo(7.5f, 15.75f, 9.55f, 14.35f, 12.0f, 14.35f)
            cubicTo(14.45f, 14.35f, 16.5f, 15.75f, 17.2f, 18.5f)
        }
    }
    val shoulderArchCutoutPath = remember {
        Path().apply {
            moveTo(6.7f, 19.1f)
            cubicTo(7.3f, 15.65f, 9.35f, 14.2f, 12.0f, 14.2f)
            cubicTo(14.65f, 14.2f, 16.7f, 15.65f, 17.3f, 19.1f)
            cubicTo(17.38f, 19.55f, 17.02f, 19.95f, 16.56f, 19.95f)
            lineTo(7.44f, 19.95f)
            cubicTo(6.98f, 19.95f, 6.62f, 19.55f, 6.7f, 19.1f)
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
                drawPath(path = squircleFramePath, color = tint, style = Fill)
                drawCircle(
                    color = Color.Transparent,
                    radius = 2.65f,
                    center = Offset(12f, 9.45f),
                    style = Fill,
                    blendMode = BlendMode.Clear
                )
                drawPath(
                    path = shoulderArchCutoutPath,
                    color = Color.Transparent,
                    style = Fill,
                    blendMode = BlendMode.Clear
                )
            } else {
                drawPath(
                    path = squircleFramePath,
                    color = tint,
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = tint,
                    radius = 2.45f,
                    center = Offset(12f, 9.55f),
                    style = Stroke(width = 1.7f)
                )
                drawPath(
                    path = shoulderArchStrokePath,
                    color = tint,
                    style = Stroke(width = 1.75f, cap = StrokeCap.Round)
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
    iconSize: Dp = 22.dp
) {
    val primaryShouldersStroke = remember {
        Path().apply {
            moveTo(4.2f, 19.2f)
            cubicTo(4.6f, 15.9f, 6.8f, 14.3f, 9.5f, 14.3f)
            cubicTo(12.2f, 14.3f, 14.4f, 15.9f, 14.8f, 19.2f)
        }
    }
    val primaryShouldersFill = remember {
        Path().apply {
            moveTo(4.2f, 19.4f)
            cubicTo(4.6f, 15.8f, 6.8f, 14.2f, 9.5f, 14.2f)
            cubicTo(12.2f, 14.2f, 14.4f, 15.8f, 14.8f, 19.4f)
            cubicTo(14.85f, 19.8f, 14.52f, 20.1f, 14.12f, 20.1f)
            lineTo(4.88f, 20.1f)
            cubicTo(4.48f, 20.1f, 4.15f, 19.8f, 4.2f, 19.4f)
            close()
        }
    }
    val secondaryShouldersStroke = remember {
        Path().apply {
            moveTo(15.1f, 15.0f)
            cubicTo(17.3f, 15.2f, 19.0f, 16.5f, 19.5f, 19.2f)
        }
    }
    val secondaryShouldersFill = remember {
        Path().apply {
            moveTo(15.1f, 14.9f)
            cubicTo(17.4f, 15.1f, 19.2f, 16.5f, 19.7f, 19.35f)
            cubicTo(19.75f, 19.75f, 19.44f, 20.1f, 19.02f, 20.1f)
            lineTo(15.6f, 20.1f)
            cubicTo(15.4f, 17.9f, 14.9f, 16.3f, 14.2f, 15.2f)
            cubicTo(14.5f, 15.05f, 14.8f, 14.95f, 15.1f, 14.9f)
            close()
        }
    }
    val recentOrbitArc = remember {
        Path().apply {
            moveTo(13.5f, 4.2f)
            cubicTo(16.3f, 3.9f, 18.8f, 5.2f, 19.9f, 7.6f)
        }
    }
    val recentOrbitArrow = remember {
        Path().apply {
            moveTo(18.1f, 7.2f)
            lineTo(20.0f, 7.9f)
            lineTo(20.4f, 5.9f)
        }
    }

    Canvas(modifier = modifier.size(iconSize)) {
        withTransform({
            scale(scaleX = size.width / 24f, scaleY = size.height / 24f, pivot = Offset.Zero)
        }) {
            if (selected) {
                drawCircle(
                    color = tint.copy(alpha = 0.40f),
                    radius = 2.15f,
                    center = Offset(15.9f, 10.6f),
                    style = Fill
                )
                drawPath(
                    path = secondaryShouldersFill,
                    color = tint.copy(alpha = 0.40f),
                    style = Fill
                )
                drawCircle(
                    color = tint,
                    radius = 2.75f,
                    center = Offset(9.5f, 9.6f),
                    style = Fill
                )
                drawPath(path = primaryShouldersFill, color = tint, style = Fill)
                drawPath(
                    path = recentOrbitArc,
                    color = tint,
                    style = Stroke(width = 1.75f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = recentOrbitArrow,
                    color = tint,
                    style = Stroke(width = 1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawCircle(
                    color = tint,
                    radius = 2.55f,
                    center = Offset(9.5f, 9.6f),
                    style = Stroke(width = 1.8f)
                )
                drawPath(
                    path = primaryShouldersStroke,
                    color = tint,
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = tint,
                    radius = 2.0f,
                    center = Offset(15.9f, 10.6f),
                    style = Stroke(width = 1.65f)
                )
                drawPath(
                    path = secondaryShouldersStroke,
                    color = tint,
                    style = Stroke(width = 1.65f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = recentOrbitArc,
                    color = tint,
                    style = Stroke(width = 1.65f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = recentOrbitArrow,
                    color = tint,
                    style = Stroke(width = 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
