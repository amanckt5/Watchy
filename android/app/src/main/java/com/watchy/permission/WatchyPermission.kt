package com.watchy.permission

import android.Manifest
import android.os.Build

/**
 * Enumeration of all Watchy permissions and their underlying Android platform permissions,
 * mapped according to Android 9 (API 28) through Android 17 (API 37) compatibility rules.
 */
enum class WatchyPermission(
    val title: String,
    val description: String,
    val requiredApiLevel: Int = Build.VERSION_CODES.P,
    val permissions: List<String>
) {
    /**
     * Push Notifications / FCM:
     * - Android 13+ (API 33+): Requires POST_NOTIFICATIONS runtime permission.
     * - Android 9-12 (API 28-32): Granted by default at install time.
     */
    NOTIFICATIONS(
        title = "Notifications",
        description = "Party invites, room mentions, and watch party starting alerts.",
        requiredApiLevel = 33, // Build.VERSION_CODES.TIRAMISU
        permissions = if (Build.VERSION.SDK_INT >= 33) {
            listOf("android.permission.POST_NOTIFICATIONS")
        } else {
            emptyList()
        }
    ),

    /**
     * Foreground Location for Global Chat:
     * - Coarse + Fine location for local community and nearby watch party discovery.
     * - Strictly foreground only. No background location.
     */
    FOREGROUND_LOCATION(
        title = "Location",
        description = "Connect with nearby watch parties and local community chat.",
        requiredApiLevel = Build.VERSION_CODES.P,
        permissions = listOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    ),

    /**
     * Live camera access for profile avatar capture and video reactions.
     */
    CAMERA(
        title = "Camera",
        description = "Live photo capture for profile avatars and video reactions.",
        requiredApiLevel = Build.VERSION_CODES.P,
        permissions = listOf(Manifest.permission.CAMERA)
    ),

    /**
     * Microphone access for real-time voice chat in watch parties.
     */
    MICROPHONE(
        title = "Microphone",
        description = "Voice chat and live audio commentary during watch parties.",
        requiredApiLevel = Build.VERSION_CODES.P,
        permissions = listOf(Manifest.permission.RECORD_AUDIO)
    )
}
