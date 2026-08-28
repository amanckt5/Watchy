package com.watchy.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Camera runtime permission helper for profile avatar photos and live party video reactions.
 */
object CameraPermissionHelper {

    const val PERMISSION_CAMERA = Manifest.permission.CAMERA

    /**
     * Checks if camera hardware exists on the device.
     */
    fun hasCameraHardware(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    /**
     * Checks if camera permission is currently granted.
     */
    fun isCameraPermissionGranted(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            PERMISSION_CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }
}
