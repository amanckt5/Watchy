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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Charming, lightweight multi-design snowflake overlay for the Wachy Home Screen ONLY.
 *
 * - Draws 4 distinct recognizable snowflake crystal designs directly on Canvas:
 *   0: Classic 6-point dendrite crystal with delicate chevron branches
 *   1: Diamond-tipped 6-arm star crystal with glowing center dot
 *   2: Soft lacy 6-petal winter rosette flake
 *   3: Delicate 8-point twinkle sparkle star for distant shimmer depth
 * - Individual sizes, clockwise/counter-clockwise rotation speeds, parallax fall speeds,
 *   gentle sine sway, and soft colour grading tailored for both Light and Dark themes.
 * - Uses pre-allocated primitive arrays & trig tables (zero per-frame object allocations).
 * - Automatically pauses when off-tab ([isActive] == false) or app lifecycle < STARTED.
 */
@Composable
fun HomeSnowfallOverlay(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme(),
    isActive: Boolean = true
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    // 32 rich recognizable flakes — airy, charming, never cluttered, battery-efficient
    val field = remember { CrystalSnowField.create(count = 32) }

    // Monotonic tick read strictly inside Canvas.onDraw (avoids recomposing HomeScreen)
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
            // Soft winter jewel-frost grading on dark obsidian canvas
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
            val angleDeg = field.angleDeg[i]
            val alpha = if (isDark) field.alphaDark[i] else field.alphaLight[i]
            val color = palette[field.colorIdx[i] % palette.size].copy(alpha = alpha)
            val center = Offset(cx, cy)

            rotate(degrees = angleDeg, pivot = center) {
                when (field.design[i]) {
                    0 -> drawDendriteCrystal(center, r, color)
                    1 -> drawDiamondStarFlake(center, r, color)
                    2 -> drawLacyRosetteFlake(center, r, color)
                    else -> drawSparkleStarFlake(center, r, color)
                }
            }
        }
    }
}

// Precomputed unit vectors for 6-fold (60°) and 8-fold (45°) symmetry (zero trig in onDraw!)
private val HEX_COS = FloatArray(6) { k -> cos(k * PI / 3.0).toFloat() }
private val HEX_SIN = FloatArray(6) { k -> sin(k * PI / 3.0).toFloat() }
private val OCT_COS = FloatArray(8) { k -> cos(k * PI / 4.0).toFloat() }
private val OCT_SIN = FloatArray(8) { k -> sin(k * PI / 4.0).toFloat() }

/**
 * Design 0: Classic 6-point crystal snowflake with delicate V-shaped side branches.
 */
private fun DrawScope.drawDendriteCrystal(center: Offset, radius: Float, color: Color) {
    val stroke = (radius * 0.145f).coerceAtLeast(1.1f)
    val branchPos = radius * 0.56f
    val branchLen = radius * 0.36f
    val cx = center.x
    val cy = center.y

    for (k in 0 until 6) {
        val ux = HEX_COS[k]
        val uy = HEX_SIN[k]
        val endX = cx + ux * radius
        val endY = cy + uy * radius
        drawLine(
            color = color,
            start = center,
            end = Offset(endX, endY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Two angled side barbs per arm (rotated ±45° from arm direction)
        val bx = cx + ux * branchPos
        val by = cy + uy * branchPos
        val bStart = Offset(bx, by)
        val c45 = 0.70710677f
        val s45 = 0.70710677f

        val lx = ux * c45 - uy * s45
        val ly = ux * s45 + uy * c45
        drawLine(
            color = color,
            start = bStart,
            end = Offset(bx + lx * branchLen, by + ly * branchLen),
            strokeWidth = stroke * 0.82f,
            cap = StrokeCap.Round
        )

        val rx = ux * c45 + uy * s45
        val ry = -ux * s45 + uy * c45
        drawLine(
            color = color,
            start = bStart,
            end = Offset(bx + rx * branchLen, by + ry * branchLen),
            strokeWidth = stroke * 0.82f,
            cap = StrokeCap.Round
        )
    }

    drawCircle(
        color = color.copy(alpha = (color.alpha * 0.9f).coerceAtMost(1f)),
        radius = stroke * 1.15f,
        center = center
    )
}

/**
 * Design 1: Adorable 6-arm star flake with tiny round crystal beads at each tip and soft glow center.
 */
private fun DrawScope.drawDiamondStarFlake(center: Offset, radius: Float, color: Color) {
    val stroke = (radius * 0.15f).coerceAtLeast(1.1f)
    val cx = center.x
    val cy = center.y
    val tipDotR = radius * 0.17f
    val midInner = radius * 0.42f

    // Soft center halo for charming sparkle depth
    drawCircle(
        color = color.copy(alpha = color.alpha * 0.28f),
        radius = radius * 0.50f,
        center = center
    )

    for (k in 0 until 6) {
        val ux = HEX_COS[k]
        val uy = HEX_SIN[k]
        val tip = Offset(cx + ux * (radius * 0.88f), cy + uy * (radius * 0.88f))
        drawLine(
            color = color,
            start = center,
            end = tip,
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = color,
            radius = tipDotR,
            center = tip
        )

        // Short delicate inner spur between main arms
        val nk = (k + 1) % 6
        val mx = (ux + HEX_COS[nk]) * 0.57735026f
        val my = (uy + HEX_SIN[nk]) * 0.57735026f
        drawLine(
            color = color.copy(alpha = color.alpha * 0.78f),
            start = center,
            end = Offset(cx + mx * midInner, cy + my * midInner),
            strokeWidth = stroke * 0.78f,
            cap = StrokeCap.Round
        )
    }

    drawCircle(
        color = color,
        radius = radius * 0.20f,
        center = center
    )
}

/**
 * Design 2: Cute lacy 6-petal rosette flake with delicate outer dewdrop dots.
 */
private fun DrawScope.drawLacyRosetteFlake(center: Offset, radius: Float, color: Color) {
    val cx = center.x
    val cy = center.y
    val petalDist = radius * 0.46f
    val petalR = radius * 0.24f
    val outerDotDist = radius * 0.88f
    val outerDotR = radius * 0.12f

    for (k in 0 until 6) {
        val ux = HEX_COS[k]
        val uy = HEX_SIN[k]
        drawCircle(
            color = color.copy(alpha = color.alpha * 0.72f),
            radius = petalR,
            center = Offset(cx + ux * petalDist, cy + uy * petalDist)
        )
        drawCircle(
            color = color,
            radius = outerDotR,
            center = Offset(cx + ux * outerDotDist, cy + uy * outerDotDist)
        )
    }

    drawCircle(
        color = color.copy(alpha = (color.alpha * 0.95f).coerceAtMost(1f)),
        radius = radius * 0.22f,
        center = center
    )
}

/**
 * Design 3: Crisp 8-point winter twinkle crystal for gentle depth shimmer.
 */
private fun DrawScope.drawSparkleStarFlake(center: Offset, radius: Float, color: Color) {
    val stroke = (radius * 0.16f).coerceAtLeast(1.0f)
    val cx = center.x
    val cy = center.y

    for (k in 0 until 8) {
        val armScale = if (k % 2 == 0) 1.0f else 0.56f
        val end = Offset(cx + OCT_COS[k] * (radius * armScale), cy + OCT_SIN[k] * (radius * armScale))
        drawLine(
            color = if (k % 2 == 0) color else color.copy(alpha = color.alpha * 0.72f),
            start = center,
            end = end,
            strokeWidth = if (k % 2 == 0) stroke else stroke * 0.75f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        color = color,
        radius = radius * 0.16f,
        center = center
    )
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
    val design: IntArray,
    val colorIdx: IntArray
) {
    fun step(dt: Float, simTime: Float) {
        val breeze = sin(simTime * 0.30f) * 0.015f
        for (i in 0 until count) {
            var nextY = y[i] + speedY[i] * dt
            if (nextY > 1.08f) {
                nextY = -0.08f - (nextY - 1.08f).coerceAtMost(0.05f)
                baseX[i] = Random.nextFloat()
                phase[i] = Random.nextFloat() * (2f * PI.toFloat())
            }
            y[i] = nextY

            val sway = sin(simTime * swayFreq[i] + phase[i]) * swayAmp[i]
            val layerFactor = 0.5f + (radiusDp[i] / 12f)
            var nextX = baseX[i] + sway + breeze * layerFactor
            if (nextX < -0.06f) nextX += 1.12f
            if (nextX > 1.06f) nextX -= 1.12f
            x[i] = nextX

            angleDeg[i] = (angleDeg[i] + spinDegPerSec[i] * dt) % 360f
        }
    }

    companion object {
        fun create(count: Int): CrystalSnowField {
            val rng = Random(System.nanoTime())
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
            val design = IntArray(count)
            val colorIdx = IntArray(count)

            for (i in 0 until count) {
                val bx = rng.nextFloat()
                baseX[i] = bx
                x[i] = bx
                y[i] = rng.nextFloat() * 1.14f - 0.07f
                phase[i] = rng.nextFloat() * (2f * PI.toFloat())
                angleDeg[i] = rng.nextFloat() * 360f
                val spinDir = if (i % 2 == 0) 1f else -1f
                design[i] = i % 4
                colorIdx[i] = rng.nextInt(4)

                // Varied parallax tiers so shapes are clearly recognizable & charming
                when {
                    i < 10 -> {
                        // Far tier (smaller dainty crystals)
                        radiusDp[i] = 4.6f + rng.nextFloat() * 1.4f
                        speedY[i] = 0.032f + rng.nextFloat() * 0.015f
                        swayAmp[i] = 0.012f + rng.nextFloat() * 0.010f
                        swayFreq[i] = 0.55f + rng.nextFloat() * 0.35f
                        spinDegPerSec[i] = spinDir * (14f + rng.nextFloat() * 14f)
                        alphaDark[i] = 0.45f + rng.nextFloat() * 0.18f
                        alphaLight[i] = 0.38f + rng.nextFloat() * 0.16f
                    }

                    i < 24 -> {
                        // Mid tier (balanced signature snowflakes)
                        radiusDp[i] = 6.6f + rng.nextFloat() * 2.0f
                        speedY[i] = 0.056f + rng.nextFloat() * 0.022f
                        swayAmp[i] = 0.020f + rng.nextFloat() * 0.016f
                        swayFreq[i] = 0.72f + rng.nextFloat() * 0.42f
                        spinDegPerSec[i] = spinDir * (20f + rng.nextFloat() * 18f)
                        alphaDark[i] = 0.62f + rng.nextFloat() * 0.22f
                        alphaLight[i] = 0.48f + rng.nextFloat() * 0.18f
                    }

                    else -> {
                        // Near tier (adorable hero snowflakes)
                        radiusDp[i] = 9.0f + rng.nextFloat() * 2.5f
                        speedY[i] = 0.084f + rng.nextFloat() * 0.026f
                        swayAmp[i] = 0.028f + rng.nextFloat() * 0.020f
                        swayFreq[i] = 0.85f + rng.nextFloat() * 0.45f
                        spinDegPerSec[i] = spinDir * (12f + rng.nextFloat() * 16f)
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
                design = design,
                colorIdx = colorIdx
            )
        }
    }
}
