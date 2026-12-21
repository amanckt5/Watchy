package com.wachy.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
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
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Lightweight, memory-bounded local media helper for UI preview / local-only attachments.
 * Uses Android's built-in BitmapFactory + ExifInterface with a strictly bounded LruCache
 * so no extra image-loading dependencies are required and memory cannot grow unbounded.
 */
object LocalMediaUtils {
    private const val MEDIA_CACHE_DIR = "wachy_media"
    private const val MAX_CACHED_FILES = 30
    private const val MAX_BITMAP_CACHE_ENTRIES = 20

    private val bitmapCache = object : LruCache<String, ImageBitmap>(MAX_BITMAP_CACHE_ENTRIES) {}

    suspend fun copyPickedImageToCache(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext
                val mediaDir = File(appContext.cacheDir, MEDIA_CACHE_DIR).apply { mkdirs() }
                pruneOldFiles(mediaDir, MAX_CACHED_FILES - 1)

                val outFile = File(mediaDir, "img_${UUID.randomUUID()}.jpg")
                val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                    true
                } ?: false

                if (copied && outFile.exists() && outFile.length() > 0L) {
                    Uri.fromFile(outFile).toString()
                } else {
                    outFile.delete()
                    null
                }
            } catch (_: Exception) {
                null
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
