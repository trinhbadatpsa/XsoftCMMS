package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.core.AppCheckException
import com.example.core.ensureAppCheckToken
import com.example.data.model.AnomalyEvaluator
import com.example.data.model.OpField
import com.example.data.model.OpFieldKind
import com.example.data.model.OperationFormTemplate
import com.example.util.ConnectivityMonitor
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "VisionScannerService"
const val PRIMARY_VISION_MODEL = "gemini-4-hydrogen"
const val FALLBACK_VISION_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "deadline_exceeded",
)

data class VisionScanResult(
    val readings: Map<String, String>,
    val warnings: List<String>,
    val source: VisionSource = VisionSource.CLOUD_PRIMARY,
)

/**
 * Abstraction over primary/fallback cloud inference so JVM unit tests can
 * deterministically verify failover, offline LOCAL fallback, and App Check enforcement.
 */
interface VisionAiRunner {
    suspend fun runPrimary(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String
    suspend fun runFallback(promptText: String, bitmaps: List<Bitmap>, schema: Schema?): String
}

class VisionScannerService(
    private val context: Context,
    private val isOnlineProvider: () -> Boolean = { ConnectivityMonitor(context.applicationContext).isCurrentlyOnline() },
    private val appCheckTokenProvider: suspend () -> String = { ensureAppCheckToken(false) },
    private val aiRunner: VisionAiRunner? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    private val offlineClassifier = OfflineVisionDefectClassifier(context)

    private val defectPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_VISION_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevelCompat.LOW.toFirebaseThinkingLevel()
                }
            },
        )
    }

    private val defectFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_VISION_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is AppCheckException) return false
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        val message = e.message.orEmpty().lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): Pair<T, VisionSource> {
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            Log.d(TAG, "Vision AI served by $PRIMARY_VISION_MODEL (CLOUD_PRIMARY)")
            return result to VisionSource.CLOUD_PRIMARY
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_VISION_MODEL", e)
        }
        val fallbackResult = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        Log.d(TAG, "Vision AI served by $FALLBACK_VISION_MODEL (CLOUD_FALLBACK)")
        return fallbackResult to VisionSource.CLOUD_FALLBACK
    }

    suspend fun analyzeWithSource(
        promptText: String,
        bitmap: Bitmap,
        schema: Schema? = null,
    ): Result<VisionResult> = withContext(Dispatchers.IO) {
        if (!isOnlineProvider()) {
            val local = offlineClassifier.classifyBitmap(bitmap)
            return@withContext Result.success(
                VisionResult(
                    source = VisionSource.LOCAL,
                    gaugeValue = null,
                    defectClass = local.category.name,
                    raw = local.findingsVi,
                ),
            )
        }

        // Enforce App Check token prior to cloud call (never swallow AppCheckException)
        try {
            appCheckTokenProvider()
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppCheckException) {
            return@withContext Result.failure(e)
        } catch (e: Exception) {
            return@withContext Result.failure(AppCheckException("Cần xác thực thiết bị trước khi gọi AI.", e))
        }

        try {
            val runner = aiRunner
            val (rawText, source) = if (runner != null) {
                try {
                    withTimeout(PRIMARY_TIMEOUT_MS) { runner.runPrimary(promptText, listOf(bitmap), schema) } to
                        VisionSource.CLOUD_PRIMARY
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    withTimeout(FALLBACK_TIMEOUT_MS) { runner.runFallback(promptText, listOf(bitmap), schema) } to
                        VisionSource.CLOUD_FALLBACK
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isTransientAiFailure(e)) throw e
                    withTimeout(FALLBACK_TIMEOUT_MS) { runner.runFallback(promptText, listOf(bitmap), schema) } to
                        VisionSource.CLOUD_FALLBACK
                }
            } else {
                val prompt = content {
                    text(promptText)
                    image(bitmap)
                }
                runWithFallback(defectPrimaryModel, defectFallbackModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buffer.append(delta)
                    }
                    buffer.toString()
                }
            }

            runCatching {
                FirebaseCrashlytics.getInstance().setCustomKey("vision_source", source.name)
            }
            val parsedGauge = Regex("-?\\d+(?:\\.\\d+)?").find(rawText)?.value?.toDoubleOrNull()
            Result.success(
                VisionResult(
                    source = source,
                    gaugeValue = parsedGauge,
                    defectClass = null,
                    raw = rawText.trim(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun inspectEquipmentDefect(
        imageUri: Uri? = null,
        bitmapOverride: Bitmap? = null,
        useCloudGemini: Boolean = false,
    ): Result<DefectClassificationResult> = withContext(ioDispatcher) {
        val bmp = bitmapOverride ?: imageUri?.let { decodeScaledBitmapFromUri(it, maxSide = 640) }
            ?: return@withContext Result.failure(IllegalArgumentException("Không có ảnh đầu vào để phân tích lỗi."))

        val localResult = offlineClassifier.classifyBitmap(bmp)
        if (!useCloudGemini || localResult.category != DefectCategory.NORMAL || !isOnlineProvider()) {
            return@withContext Result.success(localResult)
        }

        return@withContext try {
            appCheckTokenProvider()
            val prompt = content {
                text("Kiểm tra ngắn gọn ảnh thiết bị công nghiệp xem có rò rỉ, ăn mòn hoặc vết nứt bất thường không. Trả lời bằng 1 câu tiếng Việt.")
                image(bmp)
            }
            val (cloudTextRaw, source) = runWithFallback(defectPrimaryModel, defectFallbackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }
            val cloudText = cloudTextRaw.trim()
            if (cloudText.isNotEmpty()) {
                Result.success(
                    localResult.copy(
                        engineMode = "HYBRID_${source.name}",
                        findingsVi = cloudText,
                    ),
                )
            } else {
                Result.success(localResult)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppCheckException) {
            Log.e(TAG, "App Check verification failed for defect inspection", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.w(TAG, "Cloud defect check unavailable, keeping offline result", e)
            Result.success(localResult)
        }
    }

    suspend fun scanImagesForForm(
        form: OperationFormTemplate,
        imageUris: List<Uri>,
        sampleDrawableResId: Int? = null,
    ): Result<VisionScanResult> = withContext(Dispatchers.IO) {
        val bitmaps = mutableListOf<Bitmap>()
        try {
            for (uri in imageUris.take(4)) {
                decodeScaledBitmapFromUri(uri)?.let { bitmaps.add(it) }
            }
            if (bitmaps.isEmpty() && sampleDrawableResId != null) {
                decodeScaledBitmapFromDrawable(sampleDrawableResId)?.let { bitmaps.add(it) }
            }
            if (bitmaps.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Không đọc được dữ liệu ảnh đầu vào."))
            }

            val readingsProperties = mutableMapOf<String, Schema>()
            val allFieldKeys = mutableListOf<String>()
            for (field in form.fields) {
                allFieldKeys.add(field.key)
                readingsProperties[field.key] = when (field.kind) {
                    OpFieldKind.NUMBER -> Schema.double(
                        description = "${field.label} (${field.unit})",
                        nullable = true,
                    )
                    OpFieldKind.CHECK -> Schema.string(
                        description = "${field.label}. Return 'ü' for OK/Normal/Run or 'û' for Fault/NG/Abnormal, or null if unclear.",
                        nullable = true,
                    )
                    OpFieldKind.CHOICE -> Schema.string(
                        description = "${field.label}. Allowed exact values: ${field.options.joinToString(", ")}, or null if unclear.",
                        nullable = true,
                    )
                    OpFieldKind.TEXT -> Schema.string(
                        description = field.label,
                        nullable = true,
                    )
                }
            }

            val responseSchema = Schema.obj(
                properties = mapOf(
                    "readings" to Schema.obj(
                        properties = readingsProperties,
                        optionalProperties = allFieldKeys,
                    ),
                    "warnings" to Schema.array(
                        items = Schema.string(),
                        description = "List of blurry/unreadable parameters or immediate engineering anomalies visible in the photo.",
                    ),
                ),
            )

            fun buildConfig(level: ThinkingLevel) = generationConfig {
                temperature = 0.0f
                responseMimeType = "application/json"
                this.responseSchema = responseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }

            if (!isOnlineProvider()) {
                return@withContext Result.failure(IllegalStateException("Thiết bị đang ngoại tuyến. Vui lòng bật mạng để quét biểu mẫu AI."))
            }
            appCheckTokenProvider()

            val primaryModel by lazy {
                Firebase.ai.generativeModel(
                    modelName = PRIMARY_VISION_MODEL,
                    generationConfig = buildConfig(ThinkingLevelCompat.LOW.toFirebaseThinkingLevel()),
                )
            }
            val fallbackModel by lazy {
                Firebase.ai.generativeModel(
                    modelName = FALLBACK_VISION_MODEL,
                    generationConfig = buildConfig(ThinkingLevel.MINIMAL),
                )
            }

            val promptText = buildPrompt(form)
            val multimodalPrompt = content {
                text(promptText)
                for (bmp in bitmaps) {
                    image(bmp)
                }
            }
            val (rawJson, source) = runWithFallback(primaryModel, fallbackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(multimodalPrompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                return@withContext Result.failure(IllegalStateException("AI không trả về dữ liệu JSON."))
            }

            val root = JSONObject(rawJson)
            val readingsJson = root.optJSONObject("readings") ?: JSONObject()
            val normalized = normalizeReadings(form, readingsJson)

            val warningsJson = root.optJSONArray("warnings")
            val warnings = buildList {
                if (warningsJson != null) {
                    for (i in 0 until warningsJson.length()) {
                        val item = warningsJson.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }

            Result.success(VisionScanResult(readings = normalized, warnings = warnings, source = source))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Vision timed out after fallback attempt", e)
            Result.failure(Exception("Quét ảnh quá thời gian (60 giây). Vui lòng kiểm tra mạng và thử lại."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppCheckException) {
            Log.e(TAG, "App Check failed for form vision scan", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "AI Vision scan failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Không thể phân tích ảnh bằng AI."))
        } finally {
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    private fun buildPrompt(form: OperationFormTemplate): String {
        val fieldSpec = form.fields.joinToString("\n") { f ->
            val unit = if (f.unit.isNotBlank()) " | Đơn vị: ${f.unit}" else ""
            val opts = if (f.options.isNotEmpty()) " | Chỉ nhận: ${f.options.joinToString(", ")}" else ""
            "- ${f.key}: ${f.label} (${f.kind.name}$unit$opts)"
        }
        val chillerHint = if (form.chillerNumber != null) {
            """
            Quy tắc chuyên biệt cho Chiller ${form.chillerNumber} (Daikin/REM/Benshaw):
            - Chỉ lấy Compressor #1 Hours cho số giờ chạy (f2).
            - Trạng thái (f3): ON / OFF / FAULT (ưu tiên FAULT nếu có cảnh báo).
            - Điện áp nguồn (f11): ưu tiên đọc nhãn 0119 Used supply volt trên REM.
            - Bể bù inox (f16): trả null nếu không chụp trực tiếp bể bù.
            """.trimIndent()
        } else {
            ""
        }

        return """
            Bạn là trợ lý thị giác kỹ thuật tòa nhà đọc thông số từ ảnh chụp đồng hồ, màn hình HMI, tủ điện MSB, biến tần, bơm, quạt, hoặc sổ vận hành.
            Biểu mẫu đang đọc: ${form.title} (${form.code}).

            NGUYÊN TẮC BẮT BUỘC:
            1. Chỉ trích xuất ký tự và số THỰC SỰ NHÌN THẤY trong ảnh. Tuyệt đối không suy đoán hay bịa số.
            2. Nếu thông số bị mờ, lóa sáng, hoặc không xuất hiện trong ảnh thì trả null cho key đó.
            3. Với CHECK: Đạt/RUN/READY/Bình thường => "${AnomalyEvaluator.CHECK_OK}"; Lỗi/STOP/FAULT/TRIP/Bất thường => "${AnomalyEvaluator.CHECK_NG}"; không rõ => null.
            4. Với CHOICE: khớp chính xác một trong các giá trị cho phép.
            5. Với NUMBER: trả số thập phân thuần (ví dụ 7.2 hoặc 384.5), không kèm đơn vị.
            $chillerHint

            DANH SÁCH TRƯỜNG CẦN ĐỌC:
            $fieldSpec
        """.trimIndent()
    }

    private fun normalizeReadings(
        form: OperationFormTemplate,
        readingsJson: JSONObject,
    ): Map<String, String> {
        val out = linkedMapOf<String, String>()
        for (field in form.fields) {
            if (!readingsJson.has(field.key) || readingsJson.isNull(field.key)) continue
            val raw = readingsJson.opt(field.key)?.toString()?.trim().orEmpty()
            if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) continue

            when (field.kind) {
                OpFieldKind.NUMBER -> {
                    val num = raw.replace(",", ".").toDoubleOrNull() ?: continue
                    val formatted = if (num % 1.0 == 0.0) {
                        num.toLong().toString()
                    } else {
                        String.format(Locale.US, "%.2f", num).trimEnd('0').trimEnd('.')
                    }
                    out[field.key] = formatted
                }
                OpFieldKind.CHECK -> {
                    val normalized = when {
                        raw == AnomalyEvaluator.CHECK_OK || raw.equals("OK", true) || raw.equals("true", true) -> AnomalyEvaluator.CHECK_OK
                        raw == AnomalyEvaluator.CHECK_NG || raw.equals("NG", true) || raw.equals("false", true) -> AnomalyEvaluator.CHECK_NG
                        else -> null
                    }
                    if (normalized != null) out[field.key] = normalized
                }
                OpFieldKind.CHOICE -> {
                    val match = field.options.firstOrNull { it.equals(raw, ignoreCase = true) }
                    if (match != null) out[field.key] = match
                }
                OpFieldKind.TEXT -> {
                    out[field.key] = raw.take(100)
                }
            }
        }
        return out
    }

    private fun decodeScaledBitmapFromUri(uri: Uri, maxSide: Int = 1440): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode URI bitmap: $uri", e)
            null
        }
    }

    private fun decodeScaledBitmapFromDrawable(resId: Int, maxSide: Int = 1440): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode drawable bitmap", e)
            null
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxSide: Int): Int {
        var inSampleSize = 1
        val maxDim = maxOf(width, height)
        if (maxDim > maxSide) {
            var half = maxDim / 2
            while (half / inSampleSize >= maxSide) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
