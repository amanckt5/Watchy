package com.wachy.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

data class Snowflake(
    val id: Int,
    var x: Float, // 0f to 1f normalized
    var y: Float, // 0f to 1f normalized
    val radius: Float,
    val speed: Float,
    val driftSpeed: Float,
    val driftAmplitude: Float,
    val opacity: Float,
    val colorVariant: Int
)

/**
 * Isolated, lightweight natural snowfall background animation for Wachy Home Screen only.
 * - Pauses automatically when [isActive] is false (e.g. when swiped to another tab).
 * - Uses a gentle ~30fps step so calm snowfall does not compete with 60/90/120Hz scrolling.
 * - Renders via a dedicated hardware layer Canvas with a fixed particle count.
 */
@Composable
fun HomeSnowfallOverlay(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme(),
    isActive: Boolean = true,
    particleCount: Int = 48
) {
    val snowflakes = remember(particleCount) {
        List(particleCount) { i ->
            Snowflake(
                id = i,
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = Random.nextFloat() * 2.2f + 1.2f,
                speed = Random.nextFloat() * 0.00016f + 0.00007f,
                driftSpeed = Random.nextFloat() * 0.0018f + 0.0009f,
                driftAmplitude = Random.nextFloat() * 0.012f + 0.004f,
                opacity = Random.nextFloat() * 0.45f + 0.25f,
                colorVariant = Random.nextInt(3)
            )
        }
    }

    var frameTick by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        var lastTime = withFrameNanos { it }
        while (true) {
            delay(33L)
            val currentFrameTime = withFrameNanos { it }
            val dt = ((currentFrameTime - lastTime) / 1_000_000_000f).coerceIn(0f, 0.08f)
            lastTime = currentFrameTime
            elapsedSec += dt

            for (i in snowflakes.indices) {
                val flake = snowflakes[i]
                flake.y += flake.speed * (dt * 60f) * 1.5f
                if (flake.y > 1.05f) {
                    flake.y = -0.05f
                    flake.x = Random.nextFloat()
                }
                val drift = sin(elapsedSec * flake.driftSpeed + flake.id) * flake.driftAmplitude
                var newX = flake.x + drift * 0.02f
                if (newX < 0f) newX = 1f
                if (newX > 1f) newX = 0f
                flake.x = newX
            }
            frameTick = (frameTick + 1) and 0x7FFF
        }
    }

    val particleColors = remember(isDark) {
        if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.75f),
                Color(0xFFE2EEFF).copy(alpha = 0.6f),
                Color(0xFFD0E3FF).copy(alpha = 0.45f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.65f),
                Color(0xFFE2EAFF).copy(alpha = 0.55f),
                Color(0xFFD8D8E8).copy(alpha = 0.4f)
            )
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer()
    ) {
        // Read frameTick so Compose invalidates the Canvas on each tick
        if (frameTick < 0) return@Canvas
        val width = size.width
        val height = size.height

        for (i in snowflakes.indices) {
            val flake = snowflakes[i]
            val color = particleColors[flake.colorVariant % particleColors.size].copy(
                alpha = flake.opacity
            )
            drawCircle(
                color = color,
                radius = flake.radius * density,
                center = Offset(
                    x = flake.x * width,
                    y = flake.y * height
                )
            )
        }
    }
}
