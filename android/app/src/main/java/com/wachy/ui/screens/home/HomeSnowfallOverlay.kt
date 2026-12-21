package com.wachy.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
 * - Automatically adapts to Light and Dark system themes.
 * - Renders via lightweight Compose Canvas with controlled particle count (~55).
 * - Non-interactive background overlay that never interferes with touch, scrolling, or UI controls.
 */
@Composable
fun HomeSnowfallOverlay(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme(),
    particleCount: Int = 55
) {
    val snowflakes = remember(particleCount) {
        List(particleCount) { i ->
            Snowflake(
                id = i,
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = Random.nextFloat() * 2.2f + 1.2f, // 1.2dp to 3.4dp radius
                speed = Random.nextFloat() * 0.00016f + 0.00007f, // vertical falling speed
                driftSpeed = Random.nextFloat() * 0.0018f + 0.0009f, // sway frequency
                driftAmplitude = Random.nextFloat() * 0.012f + 0.004f, // sway width
                opacity = Random.nextFloat() * 0.45f + 0.25f, // 0.25 to 0.70 alpha
                colorVariant = Random.nextInt(3)
            )
        }
    }

    var time by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastTime = withFrameNanos { it }
        while (true) {
            val currentFrameTime = withFrameNanos { it }
            val dt = (currentFrameTime - lastTime) / 1_000_000_000f
            lastTime = currentFrameTime
            time += dt

            snowflakes.forEach { flake ->
                flake.y += flake.speed * (dt * 60f) * 1.5f
                if (flake.y > 1.05f) {
                    flake.y = -0.05f
                    flake.x = Random.nextFloat()
                }
                // Subtle horizontal sine drift
                val drift = sin(time * flake.driftSpeed + flake.id) * flake.driftAmplitude
                var newX = flake.x + drift * 0.02f
                if (newX < 0f) newX = 1f
                if (newX > 1f) newX = 0f
                flake.x = newX
            }
        }
    }

    val particleColors = if (isDark) {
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

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        snowflakes.forEach { flake ->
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
