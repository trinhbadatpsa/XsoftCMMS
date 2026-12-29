package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImageCompressorTest {

    private fun writeTempBitmap(context: Context, name: String, width: Int, height: Int, color: Int): Uri {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        val file = File(context.cacheDir, name)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return Uri.fromFile(file)
    }

    @Test
    fun compressUriToFile_smallBitmap_doesNotUpscaleAndWritesJpeg() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uri = writeTempBitmap(context, "small_src.png", 640, 480, Color.rgb(120, 140, 160))

        val result = ImageCompressor.compressUriToFile(context, uri, "small_out")
        assertTrue(result.file.exists())
        assertTrue(result.bytes > 0)
        assertTrue(result.width <= 640)
        assertTrue(result.height <= 480)
        assertEquals(64, result.sha256.length)
    }

    @Test
    fun compressUriToFile_largeBitmap_scalesDownToMaxDimension() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uri = writeTempBitmap(context, "large_src.png", 2600, 1950, Color.rgb(40, 80, 120))

        val result = ImageCompressor.compressUriToFile(context, uri, "large_out")
        assertTrue(result.file.exists())
        assertTrue(result.width <= 1920)
        assertTrue(result.height <= 1920)
        assertTrue(result.bytes < 1_500_000)
    }

    @Test
    fun compressUriToFile_deterministicSha256Hex() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uri = writeTempBitmap(context, "hash_src.png", 200, 200, Color.rgb(200, 50, 50))

        val r1 = ImageCompressor.compressUriToFile(context, uri, "hash_out_1")
        val r2 = ImageCompressor.compressUriToFile(context, uri, "hash_out_2")
        assertEquals(r1.sha256, r2.sha256)
        assertTrue(r1.sha256.matches(Regex("^[0-9a-f]{64}$")))
    }

    @Test(expected = Exception::class)
    fun compressUriToFile_missingFile_throwsException() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val missingFile = File(context.cacheDir, "does_not_exist_${System.nanoTime()}.jpg")
        ImageCompressor.compressUriToFile(context, Uri.fromFile(missingFile), "invalid_out")
    }
}
