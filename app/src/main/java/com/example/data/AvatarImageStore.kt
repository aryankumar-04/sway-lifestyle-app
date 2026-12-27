package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.min

/**
 * Manages the user's profile photo inside app-private storage (no storage permissions needed).
 * Decodes, applies EXIF orientation, center-crops square, and downscales off the main thread.
 */
class AvatarImageStore(private val context: Context) {

    private val avatarDir: File
        get() = File(context.filesDir, "avatars").apply {
            if (!exists()) mkdirs()
        }

    internal val previewDir: File
        get() = File(context.cacheDir, "avatar_preview").apply {
            if (!exists()) mkdirs()
        }

    suspend fun importFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            readStreamWithLimit(stream, MAX_SOURCE_BYTES)
        } ?: throw IllegalStateException("Could not open selected image")
        processAndSave(rawBytes)
    }

    suspend fun importFromBytes(rawBytes: ByteArray): String = withContext(Dispatchers.IO) {
        if (rawBytes.isEmpty() || rawBytes.size > MAX_SOURCE_BYTES) {
            throw IllegalArgumentException("Invalid avatar image data")
        }
        processAndSave(rawBytes)
    }

    suspend fun readBytes(path: String?): ByteArray? = withContext(Dispatchers.IO) {
        val file = safeAvatarFile(path) ?: return@withContext null
        if (!file.exists() || !file.isFile) return@withContext null
        runCatching { file.readBytes() }.getOrNull()
    }

    suspend fun deleteFile(path: String?) = withContext(Dispatchers.IO) {
        val file = safeAvatarFile(path) ?: return@withContext
        runCatching { if (file.exists()) file.delete() }
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "avatars")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    suspend fun commitTempPreview(tempPath: String): String = withContext(Dispatchers.IO) {
        val tempFile = safePreviewFile(tempPath)
            ?: throw IllegalArgumentException("Preview photo is missing")
        if (!tempFile.exists() || !tempFile.isFile) {
            throw IllegalArgumentException("Preview photo is no longer available")
        }
        val outputFile = File(avatarDir, "avatar_${System.currentTimeMillis()}_${System.nanoTime() and 0xFFFF}.jpg")
        tempFile.copyTo(outputFile, overwrite = true)
        runCatching { tempFile.delete() }
        outputFile.absolutePath
    }

    suspend fun deleteTempPreview(tempPath: String?) = withContext(Dispatchers.IO) {
        val file = safePreviewFile(tempPath) ?: return@withContext
        runCatching { if (file.exists()) file.delete() }
    }

    suspend fun clearTempPreviews() = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "avatar_preview")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    suspend fun decodeForCropEditor(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            readStreamWithLimit(stream, MAX_SOURCE_BYTES)
        } ?: throw IllegalStateException("Could not open selected image")
        val orientation = readExifOrientation(rawBytes)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("Selected file is not a valid image")
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_EDITOR_DIM)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
            ?: throw IllegalArgumentException("Could not decode image")
        val oriented = applyExifOrientation(decoded, orientation)
        val maxSide = maxOf(oriented.width, oriented.height)
        if (maxSide > MAX_EDITOR_DIM) {
            val ratio = MAX_EDITOR_DIM.toFloat() / maxSide.toFloat()
            val targetW = (oriented.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (oriented.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }
    }

    suspend fun saveCroppedTempPreview(
        source: Bitmap,
        rotationDeg: Int,
        zoom: Float,
        panXNorm: Float,
        panYNorm: Float,
    ): String = withContext(Dispatchers.IO) {
        val outPx = TARGET_AVATAR_PX
        val outF = outPx.toFloat()
        val safeZoom = zoom.coerceIn(com.example.ui.screens.PhotoCropMath.MIN_ZOOM, com.example.ui.screens.PhotoCropMath.MAX_ZOOM)
        val normRot = com.example.ui.screens.PhotoCropMath.normalizeRotation(rotationDeg)
        val (clampedPanX, clampedPanY) = com.example.ui.screens.PhotoCropMath.clampPan(
            panXNorm = panXNorm,
            panYNorm = panYNorm,
            srcWidth = source.width,
            srcHeight = source.height,
            rotationDeg = normRot,
            zoom = safeZoom,
        )
        val scale = com.example.ui.screens.PhotoCropMath.unitCoverScale(source.width, source.height, normRot) * safeZoom * outF

        val outputBitmap = Bitmap.createBitmap(outPx, outPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(outputBitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        val matrix = Matrix().apply {
            // Exact same transform order as PhotoCropEditorScreen preview.
            postTranslate(-source.width / 2f, -source.height / 2f)
            postScale(scale, scale)
            postRotate(normRot.toFloat())
            postTranslate(outF / 2f + clampedPanX * outF, outF / 2f + clampedPanY * outF)
        }
        canvas.drawBitmap(source, matrix, paint)

        val outputFile = File(previewDir, "preview_${System.currentTimeMillis()}_${System.nanoTime() and 0xFFFF}.jpg")
        try {
            FileOutputStream(outputFile).use { fos ->
                if (!outputBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)) {
                    throw IllegalStateException("Could not save cropped photo")
                }
                fos.flush()
            }
        } finally {
            outputBitmap.recycle()
        }
        outputFile.absolutePath
    }

    private fun safeAvatarFile(path: String?): File? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        val canonicalDir = avatarDir.canonicalPath
        val canonicalFile = runCatching { file.canonicalPath }.getOrNull() ?: return null
        return if (canonicalFile.startsWith(canonicalDir + File.separator)) file else null
    }

    private fun safePreviewFile(path: String?): File? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        val canonicalDir = previewDir.canonicalPath
        val canonicalFile = runCatching { file.canonicalPath }.getOrNull() ?: return null
        return if (canonicalFile.startsWith(canonicalDir + File.separator)) file else null
    }

    private fun processAndSave(rawBytes: ByteArray): String {
        val orientation = readExifOrientation(rawBytes)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("Selected file is not a valid image")
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_DIM)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
            ?: throw IllegalArgumentException("Could not decode image")

        val oriented = applyExifOrientation(decoded, orientation)
        val cropped = centerCropSquare(oriented)
        val finalBitmap = if (cropped.width != TARGET_AVATAR_PX || cropped.height != TARGET_AVATAR_PX) {
            Bitmap.createScaledBitmap(cropped, TARGET_AVATAR_PX, TARGET_AVATAR_PX, true).also {
                if (it !== cropped) cropped.recycle()
            }
        } else {
            cropped
        }

        val outputFile = File(avatarDir, "avatar_${System.currentTimeMillis()}_${System.nanoTime() and 0xFFFF}.jpg")
        try {
            FileOutputStream(outputFile).use { fos ->
                if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)) {
                    throw IllegalStateException("Could not save profile photo")
                }
                fos.flush()
            }
        } finally {
            finalBitmap.recycle()
        }
        return outputFile.absolutePath
    }

    private fun readExifOrientation(bytes: ByteArray): Int {
        return runCatching {
            ByteArrayInputStream(bytes).use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun applyExifOrientation(source: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return source
        }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (rotated !== source) source.recycle()
        return rotated
    }

    private fun centerCropSquare(source: Bitmap): Bitmap {
        val side = min(source.width, source.height)
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, x, y, side, side)
        if (cropped !== source) source.recycle()
        return cropped
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (w > maxDim * 2 || h > maxDim * 2) {
            w /= 2
            h /= 2
            sample *= 2
        }
        return sample
    }

    private fun readStreamWithLimit(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Image is too large (max 20 MB)")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    companion object {
        private const val MAX_SOURCE_BYTES = 20 * 1024 * 1024
        private const val MAX_DECODE_DIM = 1024
        private const val MAX_EDITOR_DIM = 1440
        private const val TARGET_AVATAR_PX = 512
        private const val JPEG_QUALITY = 88
    }
}
