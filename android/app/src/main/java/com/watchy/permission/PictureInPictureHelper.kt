package com.watchy.permission

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational

/**
 * Picture-in-Picture (PiP) helper for Watchy video playback supporting Android 9 (API 28) through Android 17 (API 37).
 *
 * Adheres strictly to native PiP APIs; does NOT use SYSTEM_ALERT_WINDOW or overlay permissions.
 */
object PictureInPictureHelper {

    // Standard aspect ratio for 16:9 video watch parties
    val ASPECT_RATIO_16_9 = Rational(16, 9)
    val ASPECT_RATIO_SQUARE = Rational(1, 1)

    /**
     * Checks if the device physically and structurally supports Picture-in-Picture mode.
     */
    fun supportsPictureInPicture(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    /**
     * Builds PictureInPictureParams with API-level guards (API 28 through API 37).
     *
     * @param aspectRatio Aspect ratio for the PiP window (default 16:9).
     * @param autoEnterEnabled Android 12+ (API 31+) automatic PiP transition when user gestures to Home.
     */
    fun buildPiPParams(
        aspectRatio: Rational = ASPECT_RATIO_16_9,
        autoEnterEnabled: Boolean = false
    ): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(aspectRatio)

        // Android 12+ (API 31+) auto-enter and seamless resizing capabilities
        if (Build.VERSION.SDK_INT >= 31) {
            builder.setAutoEnterEnabled(autoEnterEnabled)
            builder.setSeamlessResizeEnabled(true)
        }

        return builder.build()
    }

    /**
     * Attempts to enter Picture-in-Picture mode on the given Activity.
     * Returns true if PiP entry succeeded, false otherwise.
     */
    fun enterPiPMode(
        activity: Activity,
        aspectRatio: Rational = ASPECT_RATIO_16_9
    ): Boolean {
        if (!supportsPictureInPicture(activity)) {
            return false
        }

        return try {
            val params = buildPiPParams(aspectRatio = aspectRatio, autoEnterEnabled = false)
            activity.enterPictureInPictureMode(params)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Updates the PictureInPictureParams for an activity already in or preparing for PiP (API 26+).
     */
    fun setPictureInPictureParams(
        activity: Activity,
        aspectRatio: Rational = ASPECT_RATIO_16_9,
        autoEnterEnabled: Boolean = true
    ) {
        if (!supportsPictureInPicture(activity)) return

        try {
            val params = buildPiPParams(aspectRatio = aspectRatio, autoEnterEnabled = autoEnterEnabled)
            activity.setPictureInPictureParams(params)
        } catch (_: Exception) {
            // Ignored on unsupported devices
        }
    }
}
