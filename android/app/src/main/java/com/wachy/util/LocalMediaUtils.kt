package com.wachy.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Lightweight, memory-bounded local media helper for Wachy.
 * - Performs WhatsApp-style client-side image compression (max 1600px edge + JPEG 80%/68% pass)
 *   before storing in bounded cacheDir/wachy_media/.
 * - Provides safe Gallery export via MediaStore (Pictures/Wachy) with zero broad storage permissions
 *   on Android 10+.
 * - Uses a strictly bounded LruCache so scrolling chat lists never leaks memory.
 */
object LocalMediaUtils {
    private const val MEDIA_CACHE_DIR = "wachy_media"
    private const val MAX_CACHED_FILES = 30
    private const val MAX_BITMAP_CACHE_ENTRIES = 20

    // WhatsApp Standard quality-inspired client-side compression limits
    private const val WHATSAPP_MAX_EDGE_PX = 1600
    private const val WHATSAPP_JPEG_QUALITY = 80
    private const val WHATSAPP_FALLBACK_QUALITY = 68
    private const val WHATSAPP_SOFT_MAX_BYTES = 1_100_000 // ~1.1 MB

    private val bitmapCache = object : LruCache<String, ImageBitmap>(MAX_BITMAP_CACHE_ENTRIES) {}

    data class CompressedImageResult(
        val uriString: String,
        val compressedBytes: Long,
        val width: Int,
        val height: Int
    )

    suspend fun copyPickedImageToCache(context: Context, uri: Uri): String? {
        return compressAndCacheImage(context, uri)?.uriString
    }

    suspend fun compressAndCacheImage(context: Context, uri: Uri): CompressedImageResult? =
        withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext
                val mediaDir = File(appContext.cacheDir, MEDIA_CACHE_DIR).apply { mkdirs() }
                pruneOldFiles(mediaDir, MAX_CACHED_FILES - 1)

                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                    return@withContext null
                }

                val sampleSize = computeInSampleSize(
                    boundsOpts.outWidth,
                    boundsOpts.outHeight,
                    WHATSAPP_MAX_EDGE_PX
                )
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val oriented = applyExifOrientation(appContext, uri, rawBitmap)
                val resized = scaleDownIfNeeded(oriented, WHATSAPP_MAX_EDGE_PX)

                val jpegBytes = ByteArrayOutputStream().use { out ->
                    resized.compress(Bitmap.CompressFormat.JPEG, WHATSAPP_JPEG_QUALITY, out)
                    if (out.size() > WHATSAPP_SOFT_MAX_BYTES) {
                        out.reset()
                        resized.compress(Bitmap.CompressFormat.JPEG, WHATSAPP_FALLBACK_QUALITY, out)
                    }
                    out.toByteArray()
                }

                val finalWidth = resized.width
                val finalHeight = resized.height
                resized.recycle()

                val outFile = File(mediaDir, "img_${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    fos.write(jpegBytes)
                }

                if (outFile.exists() && outFile.length() > 0L) {
                    CompressedImageResult(
                        uriString = Uri.fromFile(outFile).toString(),
                        compressedBytes = outFile.length(),
                        width = finalWidth,
                        height = finalHeight
                    )
                } else {
                    outFile.delete()
                    null
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun saveImageToGallery(context: Context, uriString: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext
                val sourceUri = Uri.parse(uriString)
                val displayName = "Wachy_${System.currentTimeMillis()}.jpg"
                val resolver = appContext.contentResolver

                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/Wachy"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }

                val targetUri = resolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return@withContext false

                val copied = resolver.openInputStream(sourceUri)?.use { input ->
                    resolver.openOutputStream(targetUri)?.use { output ->
                        input.copyTo(output)
                        true
                    } ?: false
                } ?: false

                if (!copied) {
                    resolver.delete(targetUri, null, null)
                    return@withContext false
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(targetUri, values, null, null)
                }
                true
            } catch (_: Exception) {
                false
            }
        }

    fun resolveDisplayName(context: Context, uri: Uri, fallback: String): String {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else null
            } ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    suspend fun decodeSampledImageBitmap(
        context: Context,
        uriString: String,
        maxDimensionPx: Int = 960
    ): ImageBitmap? {
        val cacheKey = "${uriString}_$maxDimensionPx"
        bitmapCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext
                val uri = Uri.parse(uriString)

                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }

                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                    return@withContext null
                }

                val sampleSize = computeInSampleSize(
                    boundsOpts.outWidth,
                    boundsOpts.outHeight,
                    maxDimensionPx
                )
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val oriented = applyExifOrientation(appContext, uri, rawBitmap)
                val imageBitmap = oriented.asImageBitmap()
                bitmapCache.put(cacheKey, imageBitmap)
                imageBitmap
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
        val maxCurrent = maxOf(bitmap.width, bitmap.height)
        if (maxCurrent <= maxEdgePx) return bitmap
        val ratio = maxEdgePx.toFloat() / maxCurrent.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(width, height)
        while ((largest / inSampleSize) > maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }

        return try {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun pruneOldFiles(dir: File, keepCount: Int) {
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        if (files.size <= keepCount) return
        files.drop(keepCount).forEach { it.delete() }
    }
}

@Composable
fun rememberLocalImageBitmap(
    uriString: String?,
    maxDimensionPx: Int = 960
): ImageBitmap? {
    val context = androidx.compose.ui.platform.LocalContext.current
    var imageBitmap by remember(uriString, maxDimensionPx) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(uriString, maxDimensionPx) {
        imageBitmap = if (uriString.isNullOrBlank()) {
            null
        } else {
            LocalMediaUtils.decodeSampledImageBitmap(context, uriString, maxDimensionPx)
        }
    }
    return imageBitmap
}
