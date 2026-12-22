package com.wachy.ui.screens.home

import android.graphics.Bitmap
import android.graphics.Paint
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ultra-lightweight classic 6-branch snowflake overlay for the Wachy Home Screen ONLY.
 *
 * - Pre-renders the exact 6-branch crystal design (6 main branches spaced 60° apart,
 *   each with exactly 2 angled side lines, soft center halo, and crisp core) ONCE per
 *   palette color into cached GPU-friendly ImageBitmap sprites.
 * - Per-frame rendering draws only 32 textured quads instead of 640+ anti-aliased vector
 *   strokes & circles (~20× less GPU work), keeping scrolling silky smooth at 90/120Hz.
 * - Automatically pauses when off-tab ([isActive] == false) or app lifecycle < STARTED.
 */
@Composable
fun HomeSnowfallOverlay(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme(),
    isActive: Boolean = true
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    // 32 airy, clearly recognizable snowflakes
    val field = remember { CrystalSnowField.create(count = 32) }

    // Monotonic tick read strictly inside Canvas.onDraw (avoids recomposing HomeScreen)
    var frameCounter by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isActive, lifecycleOwner) {
        if (!isActive) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastNanos = 0L
            var simTime = 0f
            // Cap snowfall invalidation to ~60Hz so RenderThread/GPU keep headroom on 90/120Hz displays
            val minFrameIntervalNs = 15_500_000L
            while (true) {
                val nowNanos = withFrameNanos { it }
                if (lastNanos == 0L) {
                    lastNanos = nowNanos
                    continue
                }
                val elapsedNs = nowNanos - lastNanos
                if (elapsedNs < minFrameIntervalNs) {
                    continue
                }
                val dt = (elapsedNs / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nowNanos
                simTime += dt
                field.step(dt, simTime)
                frameCounter++
            }
        }
    }

    val sprites = remember(isDark) {
        val palette = if (isDark) {
            // Soft winter frost grading on dark obsidian canvas
            listOf(
                Color(0xFFFFFFFF), // Pearl white
                Color(0xFFDCEEFF), // Glacier ice blue
                Color(0xFFE0D7FF), // Soft aurora lavender
                Color(0xFFCCFBF1)  // Cool mint frost
            )
        } else {
            // Distinct charming winter tones with clean contrast on light/pastel canvas
            listOf(
                Color(0xFF5A72B8), // Winter periwinkle
                Color(0xFF6E7CC7), // Soft royal frost
                Color(0xFF8168B5), // Misty violet
                Color(0xFF4D7EA8)  // Arctic blue
            )
        }
        palette.map { createSixBranchSnowflakeSprite(it, sizePx = 96) }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer()
    ) {
        if (frameCounter < 0L) return@Canvas
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        for (i in 0 until field.count) {
            val cx = field.x[i] * w
            val cy = field.y[i] * h
            val r = field.radiusDp[i] * density
            val drawDiameter = (r * 2.25f).roundToInt().coerceAtLeast(8)
            val half = drawDiameter / 2
            val angleDeg = field.angleDeg[i]
            val alpha = if (isDark) field.alphaDark[i] else field.alphaLight[i]
            val sprite = sprites[field.colorIdx[i] % sprites.size]

            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                drawImage(
                    image = sprite,
                    dstOffset = IntOffset(cx.roundToInt() - half, cy.roundToInt() - half),
                    dstSize = IntSize(drawDiameter, drawDiameter),
                    alpha = alpha,
                    filterQuality = FilterQuality.Low
                )
            }
        }
    }
}

// Precomputed unit vectors for 6-fold (60°) symmetry and ±46° barb rotation
private val HEX_COS = FloatArray(6) { k -> cos(k * PI / 3.0).toFloat() }
private val HEX_SIN = FloatArray(6) { k -> sin(k * PI / 3.0).toFloat() }
private const val BARB_COS = 0.6946584f // cos(46°)
private const val BARB_SIN = 0.7193398f // sin(46°)

/**
 * Pre-renders the single signature snowflake ONCE: exactly 6 main branches, each with
 * exactly 2 delicate angled lines, soft center halo, and crisp rounded core.
 */
private fun createSixBranchSnowflakeSprite(color: Color, sizePx: Int): ImageBitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val center = sizePx * 0.5f
    val radius = sizePx * 0.44f
    val stroke = (radius * 0.14f).coerceAtLeast(2.2f)
    val barbOrigin = radius * 0.54f
    val barbLen = radius * 0.37f
    val barbStroke = stroke * 0.80f

    val baseArgb = color.toArgb()

    // Soft delicate center halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color.copy(alpha = 0.20f).toArgb()
    }
    canvas.drawCircle(center, center, radius * 0.42f, haloPaint)

    val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = stroke
        this.color = baseArgb
    }
    val barbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = barbStroke
        this.color = baseArgb
    }

    for (k in 0 until 6) {
        val ux = HEX_COS[k]
        val uy = HEX_SIN[k]

        // Main branch arm
        canvas.drawLine(
            center,
            center,
            center + ux * radius,
            center + uy * radius,
            mainPaint
        )

        val bx = center + ux * barbOrigin
        val by = center + uy * barbOrigin

        // Left angled barb line
        val lx = ux * BARB_COS - uy * BARB_SIN
        val ly = ux * BARB_SIN + uy * BARB_COS
        canvas.drawLine(
            bx,
            by,
            bx + lx * barbLen,
            by + ly * barbLen,
            barbPaint
        )

        // Right angled barb line
        val rx = ux * BARB_COS + uy * BARB_SIN
        val ry = -ux * BARB_SIN + uy * BARB_COS
        canvas.drawLine(
            bx,
            by,
            bx + rx * barbLen,
            by + ry * barbLen,
            barbPaint
        )
    }

    // Crisp rounded crystal core
    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color.copy(alpha = 0.96f).toArgb()
    }
    canvas.drawCircle(center, center, stroke * 1.18f, corePaint)

    return bitmap.asImageBitmap()
}

private class CrystalSnowField(
    val count: Int,
    val baseX: FloatArray,
    val x: FloatArray,
    val y: FloatArray,
    val radiusDp: FloatArray,
    val speedY: FloatArray,
    val swayAmp: FloatArray,
    val swayFreq: FloatArray,
    val phase: FloatArray,
    val angleDeg: FloatArray,
    val spinDegPerSec: FloatArray,
    val alphaDark: FloatArray,
    val alphaLight: FloatArray,
    val colorIdx: IntArray
) {
    fun step(dt: Float, simTime: Float) {
        val breeze = sin(simTime * 0.28f) * 0.015f
        for (i in 0 until count) {
            var nextY = y[i] + speedY[i] * dt
            if (nextY > 1.08f) {
                nextY -= 1.18f
            }
            y[i] = nextY

            var nextX = baseX[i] + breeze + sin(simTime * swayFreq[i] + phase[i]) * swayAmp[i]
            if (nextX < -0.06f) nextX += 1.12f
            if (nextX > 1.06f) nextX -= 1.12f
            x[i] = nextX

            angleDeg[i] = (angleDeg[i] + spinDegPerSec[i] * dt) % 360f
        }
    }

    companion object {
        fun create(count: Int): CrystalSnowField {
            val rng = Random(20261221)
            val baseX = FloatArray(count)
            val x = FloatArray(count)
            val y = FloatArray(count)
            val radiusDp = FloatArray(count)
            val speedY = FloatArray(count)
            val swayAmp = FloatArray(count)
            val swayFreq = FloatArray(count)
            val phase = FloatArray(count)
            val angleDeg = FloatArray(count)
            val spinDegPerSec = FloatArray(count)
            val alphaDark = FloatArray(count)
            val alphaLight = FloatArray(count)
            val colorIdx = IntArray(count)

            for (i in 0 until count) {
                val startX = (i.toFloat() + rng.nextFloat()) / count.toFloat()
                baseX[i] = startX
                x[i] = startX
                y[i] = rng.nextFloat() * 1.12f - 0.06f
                phase[i] = rng.nextFloat() * (2f * PI.toFloat())
                angleDeg[i] = rng.nextFloat() * 360f
                val spinDir = if (i % 2 == 0) 1f else -1f
                colorIdx[i] = rng.nextInt(4)

                // Gentler slowed falling speeds (~30% slower) preserving parallax depth
                when {
                    i < 10 -> {
                        // Far tier (dainty smaller crystals)
                        radiusDp[i] = 4.8f + rng.nextFloat() * 1.4f
                        speedY[i] = 0.022f + rng.nextFloat() * 0.011f
                        swayAmp[i] = 0.012f + rng.nextFloat() * 0.010f
                        swayFreq[i] = 0.50f + rng.nextFloat() * 0.30f
                        spinDegPerSec[i] = spinDir * (12f + rng.nextFloat() * 12f)
                        alphaDark[i] = 0.45f + rng.nextFloat() * 0.18f
                        alphaLight[i] = 0.38f + rng.nextFloat() * 0.16f
                    }

                    i < 24 -> {
                        // Mid tier (balanced signature snowflakes)
                        radiusDp[i] = 6.8f + rng.nextFloat() * 2.0f
                        speedY[i] = 0.039f + rng.nextFloat() * 0.015f
                        swayAmp[i] = 0.020f + rng.nextFloat() * 0.016f
                        swayFreq[i] = 0.65f + rng.nextFloat() * 0.38f
                        spinDegPerSec[i] = spinDir * (16f + rng.nextFloat() * 14f)
                        alphaDark[i] = 0.62f + rng.nextFloat() * 0.22f
                        alphaLight[i] = 0.48f + rng.nextFloat() * 0.18f
                    }

                    else -> {
                        // Near tier (adorable hero snowflakes)
                        radiusDp[i] = 9.2f + rng.nextFloat() * 2.6f
                        speedY[i] = 0.058f + rng.nextFloat() * 0.018f
                        swayAmp[i] = 0.028f + rng.nextFloat() * 0.020f
                        swayFreq[i] = 0.78f + rng.nextFloat() * 0.40f
                        spinDegPerSec[i] = spinDir * (10f + rng.nextFloat() * 14f)
                        alphaDark[i] = 0.72f + rng.nextFloat() * 0.20f
                        alphaLight[i] = 0.56f + rng.nextFloat() * 0.18f
                    }
                }
            }

            return CrystalSnowField(
                count = count,
                baseX = baseX,
                x = x,
                y = y,
                radiusDp = radiusDp,
                speedY = speedY,
                swayAmp = swayAmp,
                swayFreq = swayFreq,
                phase = phase,
                angleDeg = angleDeg,
                spinDegPerSec = spinDegPerSec,
                alphaDark = alphaDark,
                alphaLight = alphaLight,
                colorIdx = colorIdx
            )
        }
    }
}
