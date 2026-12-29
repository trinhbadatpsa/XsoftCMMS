package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppCheckException
import com.example.data.catalog.OperationFormsCatalog
import com.google.firebase.ai.type.Schema
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VisionScannerServiceTest {

    private fun sampleBitmap(): Bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)

    @Test
    fun `primary success returns CLOUD_PRIMARY without calling fallback`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var fallbackCalls = 0
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String = "42.5"
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                fallbackCalls++
                return "0"
            }
        }
        val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
        val result = service.analyzeWithSource("Read gauge", sampleBitmap())
        assertTrue(result.isSuccess)
        assertEquals(VisionSource.CLOUD_PRIMARY, result.getOrThrow().source)
        assertEquals(42.5, result.getOrThrow().gaugeValue!!, 0.001)
        assertEquals(0, fallbackCalls)
    }

    @Test
    fun `primary transient failure falls back once to secondary model with CLOUD_FALLBACK`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var primaryCalls = 0
        var fallbackCalls = 0
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                primaryCalls++
                throw RuntimeException("HTTP 503 Service Unavailable")
            }
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                fallbackCalls++
                return "7.4"
            }
        }
        val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
        val result = service.analyzeWithSource("Read gauge", sampleBitmap())
        assertTrue(result.isSuccess)
        assertEquals(VisionSource.CLOUD_FALLBACK, result.getOrThrow().source)
        assertEquals(7.4, result.getOrThrow().gaugeValue!!, 0.001)
        assertEquals(1, primaryCalls)
        assertEquals(1, fallbackCalls)
    }

    @Test
    fun `primary RESOURCE_EXHAUSTED triggers fallback`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var fallbackCalled = false
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String =
                throw RuntimeException("RESOURCE_EXHAUSTED: quota exceeded")
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                fallbackCalled = true
                return "12.0"
            }
        }
        val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
        val result = service.analyzeWithSource("Read meter", sampleBitmap())
        assertTrue(result.isSuccess)
        assertTrue(fallbackCalled)
        assertEquals(VisionSource.CLOUD_FALLBACK, result.getOrThrow().source)
    }

    @Test
    fun `primary DEADLINE_EXCEEDED triggers fallback`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var fallbackCalled = false
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String =
                throw RuntimeException("DEADLINE_EXCEEDED")
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                fallbackCalled = true
                return "5.5"
            }
        }
        val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
        val result = service.analyzeWithSource("Read meter", sampleBitmap())
        assertTrue(result.isSuccess)
        assertTrue(fallbackCalled)
        assertEquals(VisionSource.CLOUD_FALLBACK, result.getOrThrow().source)
    }

    @Test
    fun `primary non-transient 403 error does not call fallback`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var fallbackCalled = false
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String =
                throw RuntimeException("HTTP 403 PERMISSION_DENIED")
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                fallbackCalled = true
                return "1.0"
            }
        }
        val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
        val result = service.analyzeWithSource("Read meter", sampleBitmap())
        assertTrue(result.isFailure)
        assertFalse(fallbackCalled)
    }

    @Test
    fun `primary and fallback both failing returns failure result`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String =
                throw RuntimeException("HTTP 429 rate limit")
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String =
                throw RuntimeException("HTTP 504 gateway timeout")
        }
        val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
        val result = service.analyzeWithSource("Read meter", sampleBitmap())
        assertTrue(result.isFailure)
    }

    @Test
    fun `offline mode skips cloud calls and returns LOCAL result`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var cloudCalled = false
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                cloudCalled = true
                return "1.0"
            }
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                cloudCalled = true
                return "1.0"
            }
        }
        val service = VisionScannerService(context, isOnlineProvider = { false }, appCheckTokenProvider = { "unused" }, aiRunner = runner)
        val result = service.analyzeWithSource("Inspect defect", sampleBitmap())
        assertTrue(result.isSuccess)
        assertEquals(VisionSource.LOCAL, result.getOrThrow().source)
        assertFalse(cloudCalled)
    }

    @Test
    fun `missing App Check token fails explicitly with AppCheckException and never calls cloud model`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var cloudCalled = false
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                cloudCalled = true
                return "9.9"
            }
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                cloudCalled = true
                return "9.9"
            }
        }
        val service = VisionScannerService(
            context = context,
            isOnlineProvider = { true },
            appCheckTokenProvider = { throw AppCheckException("App Check token missing") },
            aiRunner = runner,
        )
        val result = service.analyzeWithSource("Read pressure", sampleBitmap())
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppCheckException)
        assertFalse(cloudCalled)
    }

    @Test
    fun `inspectEquipmentDefect with no input returns failure and offline returns local result`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val service = VisionScannerService(context, isOnlineProvider = { false })

        assertTrue(service.inspectEquipmentDefect(imageUri = null, bitmapOverride = null).isFailure)
        val ok = service.inspectEquipmentDefect(bitmapOverride = sampleBitmap(), useCloudGemini = true)
        assertTrue(ok.isSuccess)
        assertEquals("OFFLINE_TFLITE_LOCAL", ok.getOrThrow().engineMode)
    }

    @Test
    fun `scanImagesForForm with empty input returns failure`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val service = VisionScannerService(context, isOnlineProvider = { false })
        val form = OperationFormsCatalog.allForms.first()
        val result = service.scanImagesForForm(form = form, imageUris = emptyList(), sampleDrawableResId = null)
        assertTrue(result.isFailure)
    }

    @Test
    fun `generic token provider exception wraps as AppCheckException`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val service = VisionScannerService(
            context = context,
            isOnlineProvider = { true },
            appCheckTokenProvider = { throw IllegalStateException("Token unavailable") },
        )
        val result = service.analyzeWithSource("Read", sampleBitmap())
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppCheckException)
    }
}
