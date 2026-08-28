package com.watchy.permission

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

/**
 * Battery optimization helper for optional background reliability troubleshooting.
 *
 * Requirements:
 * - NOT requested automatically on first launch or during onboarding.
 * - NOT required for standard Watchy operation.
 * - Remains OFF by default.
 * - Accessible only when explicitly triggered by the user via future Settings screen.
 * - Routes user through the official Android system settings flow.
 */
object BatteryOptimizationHelper {

    /**
     * Checks if the app is currently exempt from Android battery optimization / Doze mode restrictions.
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Creates an Intent to open Android's system Battery Optimization settings page.
     */
    fun createBatteryOptimizationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Creates an Intent to request ignoring battery optimization specifically for Watchy.
     * Note: Should only be invoked upon explicit user click in Settings.
     */
    fun createRequestIgnoreBatteryOptimizationIntent(context: Context): Intent {
        return Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
