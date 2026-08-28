package com.watchy.permission

import android.content.Context
import android.os.Build
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Architecture helper for modern photo & video selection.
 *
 * Employs AndroidX ActivityResultContracts.PickVisualMedia:
 * - Requires ZERO broad storage permissions on Android 13+ (API 33+) and backported via Google Play Services to Android 9-12 (API 28-32).
 * - Avoids READ_EXTERNAL_STORAGE, READ_MEDIA_IMAGES, and MANAGE_EXTERNAL_STORAGE.
 * - Ready for integration once Party Room UI, DM UI, and Global Chat UI are finalized.
 */
object MediaPickerHelper {

    /**
     * Creates a PickVisualMediaRequest for images only (avatars, party cover art).
     */
    fun createImageOnlyRequest(): PickVisualMediaRequest {
        return PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    }

    /**
     * Creates a PickVisualMediaRequest for video files only.
     */
    fun createVideoOnlyRequest(): PickVisualMediaRequest {
        return PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
    }

    /**
     * Creates a PickVisualMediaRequest for both images and video media.
     */
    fun createImageAndVideoRequest(): PickVisualMediaRequest {
        return PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
    }

    /**
     * Returns true if the device supports the system Photo Picker (Android 13+ or backported to API 28+).
     */
    fun isPhotoPickerAvailable(context: Context): Boolean {
        return ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)
    }
}
