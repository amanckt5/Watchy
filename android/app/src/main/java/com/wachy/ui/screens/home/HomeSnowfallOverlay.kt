package com.wachy.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Brand-new multi-layer parallax snowfall overlay built from scratch for Wachy Home Screen.
 *
 * Design highlights:
 * - Three distinct depth layers (Far, Mid, Near) with varied sizes, speeds, and horizontal sway.
 * - Pre-allocated primitive FloatArrays / IntArrays: zero per-frame object allocation, single Canvas.
 * - High-contrast palettes tailored separately for Dark mode (crisp white/ice) and Light mode
 *   (winter slate-blue/periwinkle) so flakes stay unmistakably visible on both themes.
 * - Soft outer bokeh halo on Near flakes for natural depth.
 * - Frame-rate independent motion via withFrameNanos; automatically pauses when off-tab or
 *   when the Activity lifecycle drops below STARTED.
 */
@Composable
fun HomeSnowfallOverlay(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme(),
    isActive: Boolean = true
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    // 3 parallax layers: 26 far + 22 mid + 12 near = 60 flakes total
    val flakeCount = 60
    val field = remember { SnowField.create(flakeCount) }

    // Monotonic frame counter read inside Canvas.onDraw so each frame redraws cleanly
    var frameCounter by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isActive, lifecycleOwner) {
        if (!isActive) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastNanos = 0L
            var simTime = 0f
            while (true) {
                val nowNanos = withFrameNanos { it }
                if (lastNanos == 0L) {
                    lastNanos = nowNanos
                    continue
                }
                val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nowNanos
                simTime += dt
                field.step(dt, simTime)
                frameCounter++
            }
        }
    }

    val palette = remember(isDark) {
        if (isDark) {
            SnowPalette(
                far = listOf(Color(0xFFD8E6FF), Color(0xFFFFFFFF)),
                mid = listOf(Color(0xFFEAF3FF), Color(0xFFFFFFFF)),
                nearCore = Color(0xFFFFFFFF),
                nearHalo = Color(0xFFB8D4FF)
            )
        } else {
            // Cool winter slate/periwinkle hues so snow stays crisp & visible on light backgrounds
            SnowPalette(
                far = listOf(Color(0xFF7B8EC2), Color(0xFF6B7EB5)),
                mid = listOf(Color(0xFF5D72AE), Color(0xFF7389C6)),
                nearCore = Color(0xFF4F66A8),
                nearHalo = Color(0xFF9EB2E0)
            )
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer()
    ) {
        // Bind Canvas draw scope strictly to frameCounter (avoids recomposing parent tree)
        if (frameCounter < 0L) return@Canvas

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        for (i in 0 until field.count) {
            val layer = field.layer[i]
            val cx = field.x[i] * w
            val cy = field.y[i] * h
            val rPx = field.radiusDp[i] * density
            val alpha = if (isDark) field.alphaDark[i] else field.alphaLight[i]

            when (layer) {
                0 -> {
                    val base = palette.far[field.colorIdx[i] and 1]
                    drawCircle(
                        color = base.copy(alpha = alpha),
                        radius = rPx,
                        center = Offset(cx, cy)
                    )
                }

                1 -> {
                    val base = palette.mid[field.colorIdx[i] and 1]
                    drawCircle(
                        color = base.copy(alpha = alpha),
                        radius = rPx,
                        center = Offset(cx, cy)
                    )
                }

                else -> {
                    // Subtle soft bokeh halo + crisp core for near-camera flakes
                    drawCircle(
                        color = palette.nearHalo.copy(alpha = alpha * 0.30f),
                        radius = rPx * 1.95f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = palette.nearCore.copy(alpha = alpha),
                        radius = rPx,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

private data class SnowPalette(
    val far: List<Color>,
    val mid: List<Color>,
    val nearCore: Color,
    val nearHalo: Color
)

private class SnowField(
    val count: Int,
    val x: FloatArray,
    val y: FloatArray,
    val baseX: FloatArray,
    val radiusDp: FloatArray,
    val speedY: FloatArray,
    val swayAmp: FloatArray,
    val swayFreq: FloatArray,
    val phase: FloatArray,
    val alphaDark: FloatArray,
    val alphaLight: FloatArray,
    val layer: IntArray,
    val colorIdx: IntArray
) {
    fun step(dt: Float, simTime: Float) {
        // Gentle shared breeze oscillation across the sky
        val breeze = sin(simTime * 0.35f) * 0.012f
        for (i in 0 until count) {
            var nextY = y[i] + speedY[i] * dt
            if (nextY > 1.06f) {
                nextY = -0.06f - (nextY - 1.06f).coerceAtMost(0.04f)
                baseX[i] = Random.nextFloat()
                phase[i] = Random.nextFloat() * (2f * PI.toFloat())
            }
            y[i] = nextY

            val sway = sin(simTime * swayFreq[i] + phase[i]) * swayAmp[i]
            val layerWind = when (layer[i]) {
                0 -> breeze * 0.45f
                1 -> breeze * 0.85f
                else -> breeze * 1.35f
            }
            var nextX = baseX[i] + sway + layerWind
            if (nextX < -0.04f) nextX += 1.08f
            if (nextX > 1.04f) nextX -= 1.08f
            x[i] = nextX
        }
    }

    companion object {
        fun create(count: Int): SnowField {
            val rng = Random(System.nanoTime())
            val x = FloatArray(count)
            val y = FloatArray(count)
            val baseX = FloatArray(count)
            val radiusDp = FloatArray(count)
            val speedY = FloatArray(count)
            val swayAmp = FloatArray(count)
            val swayFreq = FloatArray(count)
            val phase = FloatArray(count)
            val alphaDark = FloatArray(count)
            val alphaLight = FloatArray(count)
            val layer = IntArray(count)
            val colorIdx = IntArray(count)

            for (i in 0 until count) {
                val lyr = when {
                    i < 26 -> 0 // Far
                    i < 48 -> 1 // Mid
                    else -> 2   // Near
                }
                layer[i] = lyr
                colorIdx[i] = rng.nextInt(2)
                val bx = rng.nextFloat()
                baseX[i] = bx
                x[i] = bx
                y[i] = rng.nextFloat() * 1.12f - 0.06f
                phase[i] = rng.nextFloat() * (2f * PI.toFloat())

                when (lyr) {
                    0 -> {
                        radiusDp[i] = 1.5f + rng.nextFloat() * 0.8f
                        speedY[i] = 0.032f + rng.nextFloat() * 0.018f
                        swayAmp[i] = 0.010f + rng.nextFloat() * 0.010f
                        swayFreq[i] = 0.55f + rng.nextFloat() * 0.40f
                        alphaDark[i] = 0.42f + rng.nextFloat() * 0.22f
                        alphaLight[i] = 0.36f + rng.nextFloat() * 0.18f
                    }

                    1 -> {
                        radiusDp[i] = 2.6f + rng.nextFloat() * 1.3f
                        speedY[i] = 0.062f + rng.nextFloat() * 0.028f
                        swayAmp[i] = 0.018f + rng.nextFloat() * 0.016f
                        swayFreq[i] = 0.80f + rng.nextFloat() * 0.50f
                        alphaDark[i] = 0.64f + rng.nextFloat() * 0.22f
                        alphaLight[i] = 0.48f + rng.nextFloat() * 0.20f
                    }

                    else -> {
                        radiusDp[i] = 4.2f + rng.nextFloat() * 1.8f
                        speedY[i] = 0.105f + rng.nextFloat() * 0.040f
                        swayAmp[i] = 0.026f + rng.nextFloat() * 0.022f
                        swayFreq[i] = 1.00f + rng.nextFloat() * 0.55f
                        alphaDark[i] = 0.78f + rng.nextFloat() * 0.18f
                        alphaLight[i] = 0.56f + rng.nextFloat() * 0.20f
                    }
                }
            }

            return SnowField(
                count = count,
                x = x,
                y = y,
                baseX = baseX,
                radiusDp = radiusDp,
                speedY = speedY,
                swayAmp = swayAmp,
                swayFreq = swayFreq,
                phase = phase,
                alphaDark = alphaDark,
                alphaLight = alphaLight,
                layer = layer,
                colorIdx = colorIdx
            )
        }
    }
}
