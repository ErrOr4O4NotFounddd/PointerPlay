package com.pointerplay.music.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Result of persisting a picked wallpaper into app-private storage.
 */
data class SavedBackgroundResult(
    val path: String,
    val updatedAt: Long
)

/**
 * Copies, EXIF-orients, and safely downscales user-selected images into private app storage
 * so backgrounds never break after reboot due to expired temporary URI grants and avoid OOMs.
 */
class BackgroundImageManager(
    context: Context
) {
    private val appContext = context.applicationContext
    private val backgroundsDir: File
        get() = File(appContext.filesDir, BACKGROUNDS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    suspend fun saveGlobalBackground(sourceUri: Uri): SavedBackgroundResult? =
        saveBackground(sourceUri = sourceUri, fileName = GLOBAL_BACKGROUND_FILE_NAME)

    suspend fun saveTrackBackground(trackId: Long, sourceUri: Uri): SavedBackgroundResult? =
        saveBackground(sourceUri = sourceUri, fileName = trackFileName(trackId))

    suspend fun deleteGlobalBackground(storedPath: String? = null): Unit = withContext(Dispatchers.IO) {
        val defaultFile = File(backgroundsDir, GLOBAL_BACKGROUND_FILE_NAME)
        if (defaultFile.exists()) {
            defaultFile.delete()
        }
        if (!storedPath.isNullOrBlank() && storedPath != defaultFile.absolutePath) {
            runCatching { File(storedPath).takeIf { it.exists() }?.delete() }
        }
    }

    suspend fun deleteTrackBackground(trackId: Long, storedPath: String? = null): Unit =
        withContext(Dispatchers.IO) {
            val target = File(backgroundsDir, trackFileName(trackId))
            if (target.exists()) {
                target.delete()
            }
            if (!storedPath.isNullOrBlank() && storedPath != target.absolutePath) {
                runCatching { File(storedPath).takeIf { it.exists() }?.delete() }
            }
        }

    suspend fun migrateTrackBackgroundFile(
        oldTrackId: Long,
        newTrackId: Long,
        storedPath: String?
    ): String? = withContext(Dispatchers.IO) {
        if (oldTrackId == newTrackId) return@withContext storedPath
        val source = when {
            !storedPath.isNullOrBlank() && File(storedPath).exists() -> File(storedPath)
            else -> File(backgroundsDir, trackFileName(oldTrackId)).takeIf { it.exists() }
        } ?: return@withContext null

        val destination = File(backgroundsDir, trackFileName(newTrackId))
        return@withContext runCatching {
            if (destination.exists()) destination.delete()
            if (!source.renameTo(destination)) {
                source.copyTo(destination, overwrite = true)
                source.delete()
            }
            destination.setLastModified(System.currentTimeMillis())
            destination.absolutePath
        }.getOrNull()
    }

    suspend fun clearAllTrackBackgrounds(storedPaths: List<String> = emptyList()): Unit =
        withContext(Dispatchers.IO) {
            backgroundsDir.listFiles()?.forEach { file ->
                if (file.name.startsWith(TRACK_FILE_PREFIX) && file.isFile) {
                    runCatching { file.delete() }
                }
            }
            storedPaths.forEach { path ->
                runCatching {
                    val file = File(path)
                    if (file.exists() && file.name != GLOBAL_BACKGROUND_FILE_NAME) {
                        file.delete()
                    }
                }
            }
        }

    private suspend fun saveBackground(sourceUri: Uri, fileName: String): SavedBackgroundResult? =
        withContext(Dispatchers.IO) {
            val decoded = decodeOrientedDownscaledBitmap(sourceUri, MAX_DIMENSION_PX) ?: return@withContext null
            val targetFile = File(backgroundsDir, fileName)
            val tempFile = File(backgroundsDir, "$fileName.tmp")
            return@withContext try {
                if (tempFile.exists()) tempFile.delete()
                FileOutputStream(tempFile).use { out ->
                    val ok = decoded.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    out.flush()
                    if (!ok) {
                        tempFile.delete()
                        return@withContext null
                    }
                }
                if (targetFile.exists()) {
                    targetFile.delete()
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                val now = System.currentTimeMillis()
                // Bump lastModified cleanly so downstream cache keys always advance.
                targetFile.setLastModified(now)
                SavedBackgroundResult(path = targetFile.absolutePath, updatedAt = now)
            } catch (_: Exception) {
                runCatching { tempFile.delete() }
                null
            } finally {
                if (!decoded.isRecycled) {
                    decoded.recycle()
                }
            }
        }

    private fun decodeOrientedDownscaledBitmap(uri: Uri, maxSidePx: Int): Bitmap? {
        val resolver = appContext.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val readBoundsOk = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
                true
            } ?: false
        }.getOrDefault(false)

        if (!readBoundsOk || bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null
        }

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxSidePx)
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val sampled = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        }.getOrNull() ?: return null

        val oriented = applyExifOrientation(sampled, orientation)
        if (oriented !== sampled && !sampled.isRecycled) {
            sampled.recycle()
        }

        val longest = max(oriented.width, oriented.height)
        if (longest <= maxSidePx) {
            return oriented
        }

        val scale = maxSidePx.toFloat() / longest.toFloat()
        val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(oriented, targetW, targetH, true)
        if (scaled !== oriented && !oriented.isRecycled) {
            oriented.recycle()
        }
        return scaled
    }

    private fun computeInSampleSize(width: Int, height: Int, maxSidePx: Int): Int {
        var sample = 1
        var longest = max(width, height)
        while (longest / 2 >= maxSidePx) {
            sample *= 2
            longest /= 2
        }
        return sample.coerceAtLeast(1)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    companion object {
        private const val BACKGROUNDS_DIR_NAME = "backgrounds"
        private const val GLOBAL_BACKGROUND_FILE_NAME = "app_background.jpg"
        private const val TRACK_FILE_PREFIX = "track_"
        private const val MAX_DIMENSION_PX = 1920
        private const val JPEG_QUALITY = 88

        private fun trackFileName(trackId: Long): String = "${TRACK_FILE_PREFIX}${trackId}.jpg"
    }
}
