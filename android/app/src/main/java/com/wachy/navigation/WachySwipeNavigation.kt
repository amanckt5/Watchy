package com.wachy.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Primary bottom-navigation swipe order (strictly excludes the central '+' Create Room action).
 */
val PRIMARY_NAV_ROUTES: List<String> = listOf(
    Screen.Home.route,
    Screen.Chat.route,
    Screen.GlobalChat.route,
    Screen.RecentPeople.route
)

/**
 * Smooth finger-following horizontal swipe modifier for primary navigation tabs.
 * - Gives immediate, silky visual feedback following the finger via graphicsLayer translation.
 * - Supports quick flicks (velocity-aware) and short drags (~48.dp) with rubber-band edge resistance.
 * - Yields cleanly to vertical scrolling and child horizontal scrollables (category chips, carousels).
 */
fun Modifier.wachyHorizontalTabSwipe(
    currentRoute: String,
    onNavigateToRoute: (String) -> Unit
): Modifier = composed {
    val currentRouteState by rememberUpdatedState(currentRoute)
    val navigateState by rememberUpdatedState(onNavigateToRoute)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val triggerDistancePx = remember(density) { with(density) { 48.dp.toPx() } }
    val flickDistancePx = remember(density) { with(density) { 22.dp.toPx() } }
    val flickVelocityPx = remember(density) { with(density) { 360.dp.toPx() } }
    val touchSlopPx = remember(density) { with(density) { 10.dp.toPx() } }
    val maxPreviewShiftPx = remember(density) { with(density) { 84.dp.toPx() } }

    val dragOffset = remember { Animatable(0f) }

    this
        .graphicsLayer {
            translationX = dragOffset.value
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                val velocityTracker = VelocityTracker()
                velocityTracker.addPosition(down.uptimeMillis, down.position)

                var totalDx = 0f
                var totalDy = 0f
                var prevX = down.position.x
                var prevY = down.position.y
                var axisLocked: Int = 0 // 0 = undecided, 1 = horizontal, 2 = vertical
                var abortedByChild = false

                val idx = PRIMARY_NAV_ROUTES.indexOf(currentRouteState)
                val hasPrev = idx > 0
                val hasNext = idx in 0 until PRIMARY_NAV_ROUTES.lastIndex

                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    velocityTracker.addPosition(change.uptimeMillis, change.position)

                    if (!change.pressed) {
                        break
                    }

                    val dx = change.position.x - prevX
                    val dy = change.position.y - prevY
                    prevX = change.position.x
                    prevY = change.position.y

                    // Yield to child horizontal scrollables if they actually consumed horizontal movement
                    if (axisLocked == 0 && change.isConsumed && abs(dx) > abs(dy)) {
                        abortedByChild = true
                        break
                    }

                    totalDx += dx
                    totalDy += dy

                    if (axisLocked == 0 && (abs(totalDx) > touchSlopPx || abs(totalDy) > touchSlopPx)) {
                        axisLocked = if (abs(totalDx) > abs(totalDy) * 1.15f) 1 else 2
                        if (axisLocked == 2) {
                            break
                        }
                    }

                    if (axisLocked == 1) {
                        change.consume()
                        val allowed = (totalDx > 0f && hasPrev) || (totalDx < 0f && hasNext)
                        val resistance = if (allowed) 0.38f else 0.12f
                        val clamped = (totalDx * resistance).coerceIn(-maxPreviewShiftPx, maxPreviewShiftPx)
                        scope.launch {
                            dragOffset.snapTo(clamped)
                        }
                    }
                }

                val velocityX = velocityTracker.calculateVelocity().x
                val shouldNavigate = !abortedByChild && axisLocked == 1 && (
                    abs(totalDx) >= triggerDistancePx ||
                        (abs(totalDx) >= flickDistancePx && abs(velocityX) >= flickVelocityPx &&
                            (totalDx * velocityX) > 0f)
                    )

                if (shouldNavigate && idx != -1) {
                    val targetRoute = if (totalDx < 0f) {
                        PRIMARY_NAV_ROUTES.getOrNull(idx + 1)
                    } else {
                        PRIMARY_NAV_ROUTES.getOrNull(idx - 1)
                    }
                    if (targetRoute != null && targetRoute != currentRouteState) {
                        scope.launch {
                            dragOffset.snapTo(0f)
                        }
                        navigateState(targetRoute)
                    } else {
                        scope.launch {
                            dragOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                } else if (dragOffset.value != 0f) {
                    scope.launch {
                        dragOffset.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                }
            }
        }
}
