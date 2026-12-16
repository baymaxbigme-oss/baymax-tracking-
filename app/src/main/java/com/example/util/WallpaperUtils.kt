package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ExtractedWallpaperTheme(
    val accentColorHex: Long,
    val isDark: Boolean
)

data class ImageInspection(
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val isLarge: Boolean
)

object WallpaperUtils {

    suspend fun inspectImage(context: Context, uri: Uri): ImageInspection? = withContext(Dispatchers.IO) {
        try {
            var sizeBytes = 0L
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) sizeBytes = cursor.getLong(idx)
                }
            }
            if (sizeBytes <= 0L) {
                sizeBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes().size.toLong() } ?: 0L
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val w = bounds.outWidth.coerceAtLeast(0)
            val h = bounds.outHeight.coerceAtLeast(0)
            val isLarge = sizeBytes > 800L * 1024L || w > 1920 || h > 1920
            ImageInspection(sizeBytes, w, h, isLarge)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun savePickedImage(
        context: Context,
        uri: Uri,
        prefix: String,
        maxDim: Int = 1920,
        quality: Int = 85,
        optimize: Boolean = true
    ): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "custom_media").apply { mkdirs() }
            if (!optimize && maxDim > 256) {
                val outFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { fos -> input.copyTo(fos) }
                } ?: return@withContext null
                return@withContext outFile.absolutePath
            }
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val scaled = scaleBitmapIfNeeded(original, maxDim)
            val ext = if (maxDim <= 256) "png" else "jpg"
            val outFile = File(dir, "${prefix}_${System.currentTimeMillis()}.$ext")
            FileOutputStream(outFile).use { fos ->
                if (ext == "png") {
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
                } else {
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, fos)
                }
            }
            if (scaled != original) original.recycle()
            scaled.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun extractThemeFromFile(path: String): ExtractedWallpaperTheme = withContext(Dispatchers.IO) {
        try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            val bmp = BitmapFactory.decodeFile(path, opts) ?: return@withContext ExtractedWallpaperTheme(0xFF4F46E5, false)
            val small = Bitmap.createScaledBitmap(bmp, 24, 24, true)
            if (small != bmp) bmp.recycle()
            val result = extractThemeFromBitmap(small)
            small.recycle()
            result
        } catch (_: Exception) {
            ExtractedWallpaperTheme(0xFF4F46E5, false)
        }
    }

    private fun extractThemeFromBitmap(bitmap: Bitmap): ExtractedWallpaperTheme {
        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0
        var lumSum = 0.0
        var count = 0
        var bestScore = -1.0
        var bestR = 79
        var bestG = 70
        var bestB = 229

        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val lum = 0.299 * r + 0.587 * g + 0.114 * b
                lumSum += lum
                rSum += r
                gSum += g
                bSum += b
                count++

                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                val sat = if (maxC == 0) 0.0 else (maxC - minC).toDouble() / maxC.toDouble()
                if (lum in 45.0..200.0) {
                    val score = sat * (1.0 - abs(lum - 120.0) / 140.0)
                    if (score > bestScore) {
                        bestScore = score
                        bestR = r
                        bestG = g
                        bestB = b
                    }
                }
            }
        }
        val avgLum = lumSum / max(1, count)
        val targetR = if (bestScore > 0.1) bestR else (rSum / max(1, count)).roundToInt()
        val targetG = if (bestScore > 0.1) bestG else (gSum / max(1, count)).roundToInt()
        val targetB = if (bestScore > 0.1) bestB else (bSum / max(1, count)).roundToInt()
        val colorInt = (0xFF shl 24) or ((targetR and 0xFF) shl 16) or ((targetG and 0xFF) shl 8) or (targetB and 0xFF)
        return ExtractedWallpaperTheme(colorInt.toLong() and 0xFFFFFFFFL, avgLum < 135.0)
    }

    private fun scaleBitmapIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = min(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val newW = max(1, (w * ratio).roundToInt())
        val newH = max(1, (h * ratio).roundToInt())
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }

    fun fileToDataUri(path: String): String {
        if (path.isBlank()) return ""
        return try {
            val file = File(path)
            if (!file.exists()) return ""
            val bytes = file.readBytes()
            val mime = if (path.endsWith(".png", true)) "image/png" else "image/jpeg"
            "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
        } catch (_: Exception) {
            ""
        }
    }

    fun saveDataUriToFile(context: Context, dataUri: String, prefix: String): String {
        if (!dataUri.startsWith("data:image")) return ""
        return try {
            val comma = dataUri.indexOf(',')
            if (comma == -1) return ""
            val header = dataUri.substring(0, comma)
            val b64 = dataUri.substring(comma + 1)
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            val ext = if (header.contains("png", true)) "png" else "jpg"
            val dir = File(context.filesDir, "custom_media").apply { mkdirs() }
            val file = File(dir, "${prefix}_${System.currentTimeMillis()}.$ext")
            file.writeBytes(bytes)
            file.absolutePath
        } catch (_: Exception) {
            ""
        }
    }
}
