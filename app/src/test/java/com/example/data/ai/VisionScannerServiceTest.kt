package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppCheckException
import com.example.data.catalog.OperationFormsCatalog
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VisionScannerServiceTest {

    private fun sampleBitmap(width: Int = 32, height: Int = 32): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    private fun writeTempPng(context: Context, name: String, width: Int = 64, height: Int = 64): Uri {
        val file = File(context.cacheDir, name)
        val bmp = sampleBitmap(width, height)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return Uri.fromFile(file)
    }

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
    fun `primary non-numeric text returns null gaugeValue`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String = "OK normal"
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String = "0"
        }
        val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
        val result = service.analyzeWithSource("Read status", sampleBitmap())
        assertTrue(result.isSuccess)
        assertNull(result.getOrThrow().gaugeValue)
        assertEquals("OK normal", result.getOrThrow().raw)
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
                return "-7.4"
            }
        }
        val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
        val result = service.analyzeWithSource("Read gauge", sampleBitmap())
        assertTrue(result.isSuccess)
        assertEquals(VisionSource.CLOUD_FALLBACK, result.getOrThrow().source)
        assertEquals(-7.4, result.getOrThrow().gaugeValue!!, 0.001)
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
    fun `primary RequestTimeoutException and QuotaExceededException trigger fallback`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val reqTimeout = mockk<com.google.firebase.ai.type.RequestTimeoutException>(relaxed = true)
        val quotaEx = mockk<com.google.firebase.ai.type.QuotaExceededException>(relaxed = true)

        for (ex in listOf<Exception>(reqTimeout, quotaEx)) {
            var fallbackCalled = false
            val runner = object : VisionAiRunner {
                override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String = throw ex
                override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                    fallbackCalled = true
                    return "8.8"
                }
            }
            val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
            val result = service.analyzeWithSource("Read", sampleBitmap())
            assertTrue(result.isSuccess)
            assertTrue(fallbackCalled)
            assertEquals(VisionSource.CLOUD_FALLBACK, result.getOrThrow().source)
        }
    }

    @Test
    fun `primary ServerException transient vs non-transient handled accurately`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val transientServer = mockk<com.google.firebase.ai.type.ServerException>(relaxed = true) {
            io.mockk.every { message } returns "Model overloaded temporarily"
        }
        val nonTransientServer = mockk<com.google.firebase.ai.type.ServerException>(relaxed = true) {
            io.mockk.every { message } returns "Internal malformed request"
        }

        var fallbackCalled = false
        val runnerOk = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String = throw transientServer
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                fallbackCalled = true
                return "3.3"
            }
        }
        val okRes = VisionScannerService(context, { true }, { "tok" }, runnerOk).analyzeWithSource("Read", sampleBitmap())
        assertTrue(okRes.isSuccess)
        assertTrue(fallbackCalled)

        var badFallbackCalled = false
        val runnerFail = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String = throw nonTransientServer
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                badFallbackCalled = true
                return "0"
            }
        }
        val failRes = VisionScannerService(context, { true }, { "tok" }, runnerFail).analyzeWithSource("Read", sampleBitmap())
        assertTrue(failRes.isFailure)
        assertFalse(badFallbackCalled)
    }

    @Test
    fun `primary non-transient 400 401 403 and app check errors do not call fallback`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val errors = listOf(
            RuntimeException("HTTP 400 BAD_REQUEST"),
            RuntimeException("HTTP 401 UNAUTHENTICATED"),
            RuntimeException("HTTP 403 PERMISSION_DENIED"),
            RuntimeException("invalid app check token"),
            AppCheckException("App Check failed"),
        )
        for (err in errors) {
            var fallbackCalled = false
            val runner = object : VisionAiRunner {
                override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String = throw err
                override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String {
                    fallbackCalled = true
                    return "1.0"
                }
            }
            val service = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = runner)
            val result = service.analyzeWithSource("Read meter", sampleBitmap())
            assertTrue("Expected failure for ${err.message}", result.isFailure)
            assertFalse("Fallback should not run for ${err.message}", fallbackCalled)
        }
    }

    @Test
    fun `primary 429 and fallback 503 returns failure result`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val runner = object : VisionAiRunner {
            override suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String =
                throw RuntimeException("HTTP 429 rate limit")
            override suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String =
                throw RuntimeException("HTTP 503 unavailable")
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
    fun `inspectEquipmentDefect handles null input, URI decode, AppCheck failure, and cloud fallback to local`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val offlineService = VisionScannerService(context, isOnlineProvider = { false })

        assertTrue(offlineService.inspectEquipmentDefect(imageUri = null, bitmapOverride = null).isFailure)
        val uri = writeTempPng(context, "defect_test.png")
        val uriOk = offlineService.inspectEquipmentDefect(imageUri = uri, useCloudGemini = false)
        assertTrue(uriOk.isSuccess)

        val neutralBmp = sampleBitmap(48, 48).apply { eraseColor(android.graphics.Color.rgb(150, 155, 160)) }
        val appCheckFailService = VisionScannerService(
            context = context,
            isOnlineProvider = { true },
            appCheckTokenProvider = { throw AppCheckException("No App Check") },
        )
        val appCheckRes = appCheckFailService.inspectEquipmentDefect(bitmapOverride = neutralBmp, useCloudGemini = true)
        assertTrue(appCheckRes.isFailure)
        assertTrue(appCheckRes.exceptionOrNull() is AppCheckException)

        val genericFailService = VisionScannerService(
            context = context,
            isOnlineProvider = { true },
            appCheckTokenProvider = { throw RuntimeException("Network down") },
        )
        val fallbackLocal = genericFailService.inspectEquipmentDefect(bitmapOverride = neutralBmp, useCloudGemini = true)
        assertTrue(fallbackLocal.isSuccess)
        assertEquals("OFFLINE_TFLITE_LOCAL", fallbackLocal.getOrThrow().engineMode)
    }

    @Test
    fun `scanImagesForForm decodes URI and drawable, builds schema, handles offline and auth errors`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val form = OperationFormsCatalog.allForms.first()
        val offlineService = VisionScannerService(context, isOnlineProvider = { false })

        // Empty input fails
        assertTrue(offlineService.scanImagesForForm(form = form, imageUris = emptyList(), sampleDrawableResId = null).isFailure)

        // Valid URI offline builds schema and returns offline IllegalStateException
        val uri = writeTempPng(context, "form_scan.png", width = 160, height = 160)
        val offlineRes = offlineService.scanImagesForForm(form = form, imageUris = listOf(uri), sampleDrawableResId = null)
        assertTrue(offlineRes.isFailure)
        assertTrue(offlineRes.exceptionOrNull() is IllegalStateException)

        // Online + AppCheck failure returns AppCheckException
        val appCheckFail = VisionScannerService(
            context = context,
            isOnlineProvider = { true },
            appCheckTokenProvider = { throw AppCheckException("Missing AppCheck") },
        )
        val acRes = appCheckFail.scanImagesForForm(form = form, imageUris = listOf(uri))
        assertTrue(acRes.isFailure)
        assertTrue(acRes.exceptionOrNull() is AppCheckException)

        // Online + generic failure wraps Exception
        val genericFail = VisionScannerService(
            context = context,
            isOnlineProvider = { true },
            appCheckTokenProvider = { throw RuntimeException("Boom") },
        )
        val genRes = genericFail.scanImagesForForm(form = form, imageUris = listOf(uri))
        assertTrue(genRes.isFailure)
        assertEquals("Boom", genRes.exceptionOrNull()?.message)

        // Drawable fallback path
        val drawableRes = offlineService.scanImagesForForm(
            form = form,
            imageUris = emptyList(),
            sampleDrawableResId = android.R.drawable.ic_menu_camera,
        )
        assertTrue(drawableRes.isFailure)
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

    @Test
    fun `VisionScanResult data class preserves fields and equality`() {
        val a = VisionScanResult(mapOf("f3" to "ON"), listOf("warn"), VisionSource.CLOUD_FALLBACK)
        val b = a.copy(warnings = listOf("warn"))
        assertEquals(a, b)
        assertEquals(VisionSource.CLOUD_FALLBACK, a.source)
    }

    @Test
    fun `firebase ai streaming primary success, fallback on 429, and non-transient error in runWithFallback`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val firebaseAi = mockk<com.google.firebase.ai.FirebaseAI>()
        val primaryModel = mockk<com.google.firebase.ai.GenerativeModel>()
        val fallbackModel = mockk<com.google.firebase.ai.GenerativeModel>()

        io.mockk.mockkStatic("com.google.firebase.ai.FirebaseAIKt")
        io.mockk.every { com.google.firebase.Firebase.ai } returns firebaseAi
        io.mockk.every { firebaseAi.generativeModel(modelName = PRIMARY_VISION_MODEL, generationConfig = any(), safetySettings = any(), tools = any(), toolConfig = any(), systemInstruction = any(), requestOptions = any()) } returns primaryModel
        io.mockk.every { firebaseAi.generativeModel(modelName = FALLBACK_VISION_MODEL, generationConfig = any(), safetySettings = any(), tools = any(), toolConfig = any(), systemInstruction = any(), requestOptions = any()) } returns fallbackModel

        val chunkPrimary = mockk<com.google.firebase.ai.type.GenerateContentResponse> {
            io.mockk.every { text } returns "7.2 bar"
        }
        val chunkFallback = mockk<com.google.firebase.ai.type.GenerateContentResponse> {
            io.mockk.every { text } returns "Rò rỉ dầu nhẹ ở mặt bích."
        }

        try {
            // 1. analyzeWithSource without aiRunner -> CLOUD_PRIMARY
            io.mockk.every { primaryModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flowOf(chunkPrimary)
            val svc = VisionScannerService(context, isOnlineProvider = { true }, appCheckTokenProvider = { "tok" }, aiRunner = null)
            val primaryRes = svc.analyzeWithSource("Read pressure", sampleBitmap())
            assertTrue("primaryRes failed: ${primaryRes.exceptionOrNull()}", primaryRes.isSuccess)
            assertEquals(VisionSource.CLOUD_PRIMARY, primaryRes.getOrThrow().source)
            assertEquals(7.2, primaryRes.getOrThrow().gaugeValue!!, 0.001)

            // 2. inspectEquipmentDefect cloud hybrid -> primary 429 triggers fallback -> HYBRID_CLOUD_FALLBACK
            io.mockk.every { primaryModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flow {
                throw RuntimeException("HTTP 429 rate limit")
            }
            io.mockk.every { fallbackModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flowOf(chunkFallback)
            val neutralBmp = sampleBitmap(48, 48).apply { eraseColor(android.graphics.Color.rgb(150, 155, 160)) }
            val hybridRes = svc.inspectEquipmentDefect(bitmapOverride = neutralBmp, useCloudGemini = true)
            assertTrue(hybridRes.isSuccess)
            assertEquals("HYBRID_CLOUD_FALLBACK", hybridRes.getOrThrow().engineMode)
            assertEquals("Rò rỉ dầu nhẹ ở mặt bích.", hybridRes.getOrThrow().findingsVi)

            // 3. inspectEquipmentDefect empty cloud response preserves local result
            val emptyChunk = mockk<com.google.firebase.ai.type.GenerateContentResponse> {
                io.mockk.every { text } returns "   "
            }
            io.mockk.every { primaryModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flowOf(emptyChunk)
            val emptyRes = svc.inspectEquipmentDefect(bitmapOverride = neutralBmp, useCloudGemini = true)
            assertTrue(emptyRes.isSuccess)
            assertEquals("OFFLINE_TFLITE_LOCAL", emptyRes.getOrThrow().engineMode)

            // 4. Non-transient 403 in runWithFallback propagates inside analyzeWithSource
            io.mockk.every { primaryModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flow {
                throw RuntimeException("HTTP 403 forbidden")
            }
            val failRes = svc.analyzeWithSource("Read", sampleBitmap())
            assertTrue(failRes.isFailure)

            // 5. scanImagesForForm end-to-end with chiller form (hits buildPrompt chillerHint + normalizeReadings)
            val chillerForm = OperationFormsCatalog.allForms.firstOrNull { it.chillerNumber != null } ?: OperationFormsCatalog.allForms.first()
            val numField = chillerForm.fields.firstOrNull { it.kind == com.example.data.model.OpFieldKind.NUMBER }?.key
            val chkField = chillerForm.fields.firstOrNull { it.kind == com.example.data.model.OpFieldKind.CHECK }?.key
            val choiceField = chillerForm.fields.firstOrNull { it.kind == com.example.data.model.OpFieldKind.CHOICE }
            val textField = chillerForm.fields.firstOrNull { it.kind == com.example.data.model.OpFieldKind.TEXT }?.key
            val readingsJson = org.json.JSONObject().apply {
                if (numField != null) put(numField, "12.50")
                if (chkField != null) put(chkField, "OK")
                if (choiceField != null) put(choiceField.key, choiceField.options.firstOrNull() ?: "ON")
                if (textField != null) put(textField, "A".repeat(120))
            }
            val payload = org.json.JSONObject().apply {
                put("readings", readingsJson)
                put("warnings", org.json.JSONArray().put("Slightly blurry gauge").put("  "))
            }.toString()
            val jsonChunk = mockk<com.google.firebase.ai.type.GenerateContentResponse> {
                io.mockk.every { text } returns payload
            }
            io.mockk.every { primaryModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flowOf(jsonChunk)
            val uriGood = writeTempPng(context, "good_scan.png", width = 100, height = 100)
            val uriBad = Uri.fromFile(File(context.cacheDir, "does_not_exist.png"))
            val formRes = svc.scanImagesForForm(chillerForm, listOf(uriGood, uriBad))
            assertTrue("Expected success: ${formRes.exceptionOrNull()}", formRes.isSuccess)
            assertEquals(VisionSource.CLOUD_PRIMARY, formRes.getOrThrow().source)
            assertEquals(listOf("Slightly blurry gauge"), formRes.getOrThrow().warnings)
            if (numField != null) assertEquals("12.5", formRes.getOrThrow().readings[numField])
            if (chkField != null) assertEquals(com.example.data.model.AnomalyEvaluator.CHECK_OK, formRes.getOrThrow().readings[chkField])
            if (textField != null) assertEquals(100, formRes.getOrThrow().readings[textField]?.length)

            // 6. Blank JSON fails explicitly
            io.mockk.every { primaryModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flowOf(emptyChunk)
            val blankRes = svc.scanImagesForForm(chillerForm, listOf(uriGood))
            assertTrue(blankRes.isFailure)

            // 7. Malformed JSON fails explicitly
            val badJsonChunk = mockk<com.google.firebase.ai.type.GenerateContentResponse> {
                io.mockk.every { text } returns "{not-json"
            }
            io.mockk.every { primaryModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flowOf(badJsonChunk)
            val badJsonRes = svc.scanImagesForForm(chillerForm, listOf(uriGood))
            assertTrue(badJsonRes.isFailure)

            // 8. Large image sampling (> 1440px) succeeds
            val largeUri = writeTempPng(context, "large_scan.png", width = 3000, height = 2000)
            io.mockk.every { primaryModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flowOf(jsonChunk)
            val largeRes = svc.scanImagesForForm(OperationFormsCatalog.allForms.first(), listOf(largeUri))
            assertTrue(largeRes.isSuccess)

            // 9. Corrupt/integer/NG normalization coverage
            val secondForm = OperationFormsCatalog.allForms.first()
            val num2 = secondForm.fields.firstOrNull { it.kind == com.example.data.model.OpFieldKind.NUMBER }?.key
            val chk2 = secondForm.fields.firstOrNull { it.kind == com.example.data.model.OpFieldKind.CHECK }?.key
            val mixedPayload = org.json.JSONObject().apply {
                put(
                    "readings",
                    org.json.JSONObject().apply {
                        if (num2 != null) put(num2, "42.0")
                        if (chk2 != null) put(chk2, "NG")
                    },
                )
            }.toString()
            val mixedChunk = mockk<com.google.firebase.ai.type.GenerateContentResponse> {
                io.mockk.every { text } returns mixedPayload
            }
            io.mockk.every { primaryModel.generateContentStream(any<com.google.firebase.ai.type.Content>()) } returns kotlinx.coroutines.flow.flowOf(mixedChunk)
            val mixedRes = svc.scanImagesForForm(secondForm, listOf(uriGood))
            assertTrue(mixedRes.isSuccess)
            if (num2 != null) assertEquals("42", mixedRes.getOrThrow().readings[num2])
            if (chk2 != null) assertEquals(com.example.data.model.AnomalyEvaluator.CHECK_NG, mixedRes.getOrThrow().readings[chk2])
        } finally {
            io.mockk.unmockkStatic("com.google.firebase.ai.FirebaseAIKt")
        }
    }
}

