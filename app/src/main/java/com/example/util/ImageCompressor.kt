package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class CompressedImageResult(
    val file: File,
    val bytes: Int,
    val width: Int,
    val height: Int,
    val sha256: String,
)

object ImageCompressor {

    private const val MAX_DIMENSION = 1920
    private const val MAX_BYTES = 1_500_000

    suspend fun compressUriToFile(
        context: Context,
        sourceUri: Uri,
        targetName: String,
    ): CompressedImageResult = withContext(Dispatchers.IO) {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOpts)
        }

        val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, MAX_DIMENSION)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }

        val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: throw IllegalArgumentException("Không đọc được dữ liệu ảnh từ URI")

        val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION)
        var quality = 88
        var compressedBytes: ByteArray
        do {
            compressedBytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                out.toByteArray()
            }
            quality -= 10
        } while (compressedBytes.size > MAX_BYTES && quality >= 40)

        val outDir = File(context.cacheDir, "compressed_evidence").apply { mkdirs() }
        val outFile = File(outDir, "$targetName.jpg")
        FileOutputStream(outFile).use { fos -> fos.write(compressedBytes) }

        val resultWidth = scaled.width
        val resultHeight = scaled.height
        if (scaled != decoded) decoded.recycle()
        scaled.recycle()

        CompressedImageResult(
            file = outFile,
            bytes = compressedBytes.size,
            width = resultWidth,
            height = resultHeight,
            sha256 = sha256Hex(compressedBytes),
        )
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        if (height > maxDim || width > maxDim) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= maxDim && (halfW / inSampleSize) >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
        if (ratio >= 1f) return bitmap
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun sha256Hex(data: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(data)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
