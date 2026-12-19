package com.wachy.navigation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
 * Lightweight horizontal swipe detector for primary navigation screens.
 * - Runs on [PointerEventPass.Main] so child horizontal scrollables (category chips, carousels)
 *   and buttons naturally consume drags first.
 * - Requires clear horizontal dominance (|dx| > |dy| * 1.6) and minimum distance (72.dp).
 * - Zero heavy third-party dependencies or continuous animation allocations.
 */
fun Modifier.wachyHorizontalTabSwipe(
    currentRoute: String,
    onNavigateToRoute: (String) -> Unit
): Modifier = composed {
    val currentRouteState by rememberUpdatedState(currentRoute)
    val navigateState by rememberUpdatedState(onNavigateToRoute)
    val thresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    val touchSlopPx = with(LocalDensity.current) { 12.dp.toPx() }

    this.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
            var totalDx = 0f
            var totalDy = 0f
            var prevX = down.position.x
            var prevY = down.position.y
            var cancelled = false
            var axisLockedVertical = false

            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) {
                    cancelled = true
                    break
                }
                if (!change.pressed) {
                    break
                }
                val dx = change.position.x - prevX
                val dy = change.position.y - prevY
                prevX = change.position.x
                prevY = change.position.y
                totalDx += dx
                totalDy += dy

                if (!axisLockedVertical && abs(totalDy) > touchSlopPx && abs(totalDy) > abs(totalDx) * 1.2f) {
                    axisLockedVertical = true
                    cancelled = true
                    break
                }
            }

            if (cancelled || axisLockedVertical) return@awaitEachGesture
            if (abs(totalDx) < thresholdPx) return@awaitEachGesture
            if (abs(totalDx) <= abs(totalDy) * 1.6f) return@awaitEachGesture

            val idx = PRIMARY_NAV_ROUTES.indexOf(currentRouteState)
            if (idx == -1) return@awaitEachGesture

            val targetRoute = if (totalDx < 0f) {
                // Swipe left -> next destination
                PRIMARY_NAV_ROUTES.getOrNull(idx + 1)
            } else {
                // Swipe right -> previous destination
                PRIMARY_NAV_ROUTES.getOrNull(idx - 1)
            }
            if (targetRoute != null && targetRoute != currentRouteState) {
                navigateState(targetRoute)
            }
        }
    }
}
