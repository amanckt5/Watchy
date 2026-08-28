package com.watchy.permission

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Centralized, API-aware permission manager supporting Android 9 (API 28) through Android 17 (API 37).
 *
 * Designed to provide querying and verification without triggering unsolicited permission requests.
 */
object WatchyPermissionManager {

    /**
     * Checks if all underlying permissions for a given [WatchyPermission] are granted on this device.
     */
    fun isPermissionGranted(context: Context, permission: WatchyPermission): Boolean {
        // For notifications on Android 9-12, runtime permission does not exist; check NotificationManager
        if (permission == WatchyPermission.NOTIFICATIONS) {
            return NotificationPermissionHelper.areNotificationsEnabled(context)
        }

        val requiredPermissions = permission.permissions
        if (requiredPermissions.isEmpty()) return true

        return requiredPermissions.all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Checks if a specific Android string permission is granted.
     */
    fun isPermissionGranted(context: Context, permissionString: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permissionString) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Determines whether UI should show an educational rationale before asking for permission.
     */
    fun shouldShowRationale(activity: Activity, permission: WatchyPermission): Boolean {
        return permission.permissions.any { perm ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
        }
    }

    /**
     * Creates an Intent to navigate the user directly to Watchy's system Application Details Settings screen.
     * Used when permissions are permanently denied or require manual enabling by the user.
     */
    fun createAppSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
