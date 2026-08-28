package com.watchy.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Microphone runtime permission helper for voice chat and audio reactions in watch parties.
 * Strictly requested contextually when user activates voice features.
 */
object MicrophonePermissionHelper {

    const val PERMISSION_RECORD_AUDIO = Manifest.permission.RECORD_AUDIO

    /**
     * Checks if microphone hardware exists on the device.
     */
    fun hasMicrophoneHardware(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
    }

    /**
     * Checks if microphone/audio recording permission is currently granted.
     */
    fun isMicrophonePermissionGranted(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            PERMISSION_RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }
}
