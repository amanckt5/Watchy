package com.watchy.permission

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Architectural contract and configuration definitions for future Media3 background playback.
 *
 * Encapsulates Android 9 through Android 17 foreground-service and playback lifecycle requirements:
 * - FOREGROUND_SERVICE & FOREGROUND_SERVICE_MEDIA_PLAYBACK compliance
 * - Separation between UI and long-lived playback session
 * - Audio-Only vs Video+Audio stream representations
 */
object BackgroundMediaContract {

    const val FOREGROUND_SERVICE_MEDIA_PLAYBACK = "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"

    /**
     * Confirms that all necessary manifest permissions for media playback foreground services
     * are granted according to the current platform API level.
     */
    fun hasForegroundServicePlaybackPermission(context: Context): Boolean {
        // Basic FOREGROUND_SERVICE permission check
        val hasBaseFs = ContextCompat.checkSelfPermission(
            context,
            "android.permission.FOREGROUND_SERVICE"
        ) == PackageManager.PERMISSION_GRANTED

        // Android 14+ (API 34+) specific media playback foreground service permission
        val hasMediaFs = if (Build.VERSION.SDK_INT >= 34) {
            ContextCompat.checkSelfPermission(
                context,
                FOREGROUND_SERVICE_MEDIA_PLAYBACK
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        return hasBaseFs && hasMediaFs
    }

    /**
     * Playback render modes supported by Watchy's architecture.
     */
    enum class PlaybackMode {
        /** Normal playback with full video rendering and synchronized audio */
        FOREGROUND_VIDEO,

        /** App minimized / backgrounded: Video rendering gracefully suspended, audio continues */
        BACKGROUND_AUDIO,

        /** User-selected dedicated Audio Only mode (saves data and battery, selects audio stream) */
        AUDIO_ONLY
    }
}
