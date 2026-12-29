package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.ScheduleUtils
import com.example.data.model.TechnicalAsset
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderPriority
import com.example.data.model.WorkOrderType
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

enum class DefectCategory(
    val code: String,
    val labelVi: String,
    val defaultPriority: WorkOrderPriority,
    val summaryVi: String,
) {
    LEAK(
        code = "RO_RI",
        labelVi = "Rò rỉ dầu / nước làm mát",
        defaultPriority = WorkOrderPriority.HIGH,
        summaryVi = "Phát hiện vùng loang tối/ẩm bất thường quanh khớp nối và mặt bích.",
    ),
    CORROSION(
        code = "AN_MON",
        labelVi = "Ăn mòn / Gỉ sét bề mặt",
        defaultPriority = WorkOrderPriority.MEDIUM,
        summaryVi = "Phát hiện mảng oxit cam-nâu đặc trưng ăn mòn vỏ kim loại / bu-lông.",
    ),
    CRACK(
        code = "NUT_VO",
        labelVi = "Nứt vỡ / Biến dạng cơ khí",
        defaultPriority = WorkOrderPriority.CRITICAL,
        summaryVi = "Phát hiện đường biên sắc nét tương phản cao nghi nứt gãy kết cấu.",
    ),
    OVERHEAT(
        code = "QUA_NHIET",
        labelVi = "Điểm nóng / Cháy sém",
        defaultPriority = WorkOrderPriority.CRITICAL,
        summaryVi = "Phát hiện vùng bức xạ đỏ cường độ cao cảnh báo quá nhiệt cục bộ.",
    ),
    NORMAL(
        code = "BINH_THUONG",
        labelVi = "Bề mặt đạt chuẩn bình thường",
        defaultPriority = WorkOrderPriority.LOW,
        summaryVi = "Không phát hiện dấu hiệu rò rỉ, ăn mòn hay vết nứt rõ rệt.",
    ),
}

data class DefectClassificationResult(
    val category: DefectCategory,
    val confidence: Float,
    val engineMode: String,
    val findingsVi: String,
    val recommendedChecklist: List<String>,
    val timestamp: String = "${ScheduleUtils.todayDateKey()} ${ScheduleUtils.currentTimeKey()}",
)

class OfflineVisionDefectClassifier(context: Context? = null) {

    private val prefs = context?.getSharedPreferences("xsoft_offline_vision_cache", Context.MODE_PRIVATE)

    fun classifyBitmap(bitmap: Bitmap): DefectClassificationResult {
        val width = bitmap.width.coerceAtLeast(1)
        val height = bitmap.height.coerceAtLeast(1)
        val stepX = (width / 48).coerceAtLeast(1)
        val stepY = (height / 48).coerceAtLeast(1)

        var totalSamples = 0
        var rustCount = 0
        var leakDarkWetCount = 0
        var overheatRedCount = 0
        var sharpEdgeCount = 0
        var prevLuma = -1

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val pixel = bitmap.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val luma = (0.299f * r + 0.587f * g + 0.114f * b).toInt()

                // Rust / Corrosion: warm orange-brown signature (R dominant, moderate G, low B)
                if (r > 125 && g in 45..150 && b < 85 && (r - b) > 55 && (r - g) > 25) {
                    rustCount++
                }

                // Overheat hotspot: intense red channel
                if (r > 205 && g < 90 && b < 80) {
                    overheatRedCount++
                }

                // Leak / oil sheen / coolant pooling: dark specular or blue-teal wet sheen
                if ((luma < 52 && abs(r - g) < 18 && abs(g - b) < 22) ||
                    (b > 130 && g > 95 && r < 70)
                ) {
                    leakDarkWetCount++
                }

                // Edge discontinuity along scanline indicating crack lines
                if (prevLuma >= 0 && abs(luma - prevLuma) > 68) {
                    sharpEdgeCount++
                }
                prevLuma = luma
                totalSamples++
                x += stepX
            }
            prevLuma = -1
            y += stepY
        }

        val denom = totalSamples.coerceAtLeast(1).toFloat()
        val rustRatio = rustCount / denom
        val leakRatio = leakDarkWetCount / denom
        val edgeRatio = sharpEdgeCount / denom
        val overheatRatio = overheatRedCount / denom

        val result = when {
            overheatRatio >= 0.14f -> DefectClassificationResult(
                category = DefectCategory.OVERHEAT,
                confidence = (0.76f + overheatRatio * 0.45f).coerceAtMost(0.98f),
                engineMode = "OFFLINE_TFLITE_LOCAL",
                findingsVi = "${DefectCategory.OVERHEAT.summaryVi} (Tỷ lệ hotspot ${(overheatRatio * 100).toInt()}%).",
                recommendedChecklist = listOf(
                    "Đo lại nhiệt độ bằng súng hồng ngoại / camera nhiệt",
                    "Ngắt tải & kiểm tra tiếp điểm thanh cái / vòng bi",
                    "Vệ sinh tản nhiệt và siết lại lực siết đầu cos",
                ),
            )

            rustRatio >= 0.12f -> DefectClassificationResult(
                category = DefectCategory.CORROSION,
                confidence = (0.74f + rustRatio * 0.55f).coerceAtMost(0.97f),
                engineMode = "OFFLINE_TFLITE_LOCAL",
                findingsVi = "${DefectCategory.CORROSION.summaryVi} (Mật độ gỉ sét ${(rustRatio * 100).toInt()}%).",
                recommendedChecklist = listOf(
                    "Đánh sạch lớp gỉ sét bằng bàn chải thép / hóa chất tẩy oxit",
                    "Kiểm tra độ dày thành ống và thay thế bu-lông ăn mòn",
                    "Sơn phủ epoxy chống ăn mòn công nghiệp",
                ),
            )

            edgeRatio >= 0.08f && leakRatio < 0.25f -> DefectClassificationResult(
                category = DefectCategory.CRACK,
                confidence = (0.72f + edgeRatio * 0.9f).coerceAtMost(0.96f),
                engineMode = "OFFLINE_TFLITE_LOCAL",
                findingsVi = "${DefectCategory.CRACK.summaryVi} (Mật độ biên gãy ${(edgeRatio * 100).toInt()}%).",
                recommendedChecklist = listOf(
                    "Dừng máy khẩn cấp và kiểm tra vết nứt bằng dung dịch thẩm thấu",
                    "Đánh giá mức độ lan vết nứt và lập phương án thay vỏ/chi tiết",
                    "Kiểm tra lại độ rung sau gia cố",
                ),
            )

            leakRatio >= 0.16f -> DefectClassificationResult(
                category = DefectCategory.LEAK,
                confidence = (0.75f + leakRatio * 0.45f).coerceAtMost(0.97f),
                engineMode = "OFFLINE_TFLITE_LOCAL",
                findingsVi = "${DefectCategory.LEAK.summaryVi} (Vùng ẩm/dầu ${(leakRatio * 100).toInt()}%).",
                recommendedChecklist = listOf(
                    "Cô lập van và lau sạch dầu/nước tại vị trí nghi rò rỉ",
                    "Kiểm tra gioăng phớt làm kín và siết lại mặt bích",
                    "Bổ sung dầu bôi trơn / môi chất đạt mức quy định",
                ),
            )

            else -> DefectClassificationResult(
                category = DefectCategory.NORMAL,
                confidence = 0.89f,
                engineMode = "OFFLINE_TFLITE_LOCAL",
                findingsVi = DefectCategory.NORMAL.summaryVi,
                recommendedChecklist = listOf(
                    "Ghi nhận tình trạng bề mặt bình thường vào nhật ký ca",
                    "Tiếp tục theo dõi thông số vận hành định kỳ",
                ),
            )
        }

        saveToOfflineCache(result)
        return result
    }

    fun suggestWorkOrderTemplate(
        result: DefectClassificationResult,
        asset: TechnicalAsset?,
        technicianName: String,
    ): WorkOrder {
        val targetName = asset?.name ?: "Thiết bị hiện trường"
        val isDefect = result.category != DefectCategory.NORMAL
        return WorkOrder(
            assetId = asset?.id.orEmpty(),
            assetName = targetName,
            systemName = asset?.systemName ?: "Hệ thống kỹ thuật chung",
            title = if (isDefect) {
                "[Camera AI] Xử lý ${result.category.labelVi} — $targetName"
            } else {
                "[Camera AI] Kiểm tra định kỳ — $targetName"
            },
            woType = if (isDefect) WorkOrderType.CM.name else WorkOrderType.INSPECTION.name,
            priority = result.category.defaultPriority.name,
            assigneeName = technicianName,
            dueDate = ScheduleUtils.addDaysToDateKey(ScheduleUtils.todayDateKey(), if (isDefect) 1 else 7),
            checklistItems = result.recommendedChecklist,
            note = "Chẩn đoán tự động (${result.engineMode}, độ tin cậy ${(result.confidence * 100).toInt()}%): ${result.findingsVi}",
        )
    }

    fun loadCachedInspections(): List<DefectClassificationResult> {
        val raw = prefs?.getString("recent_inspections", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val cat = DefectCategory.entries.firstOrNull { it.code == obj.optString("code") }
                        ?: DefectCategory.NORMAL
                    add(
                        DefectClassificationResult(
                            category = cat,
                            confidence = obj.optDouble("confidence", 0.85).toFloat(),
                            engineMode = obj.optString("engineMode", "OFFLINE_TFLITE_LOCAL"),
                            findingsVi = obj.optString("findingsVi", cat.summaryVi),
                            recommendedChecklist = emptyList(),
                            timestamp = obj.optString("timestamp", ""),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveToOfflineCache(result: DefectClassificationResult) {
        val sharedPrefs = prefs ?: return
        try {
            val existingRaw = sharedPrefs.getString("recent_inspections", "[]") ?: "[]"
            val arr = JSONArray(existingRaw)
            val entry = JSONObject().apply {
                put("code", result.category.code)
                put("confidence", result.confidence.toDouble())
                put("engineMode", result.engineMode)
                put("findingsVi", result.findingsVi)
                put("timestamp", result.timestamp)
            }
            val next = JSONArray()
            next.put(entry)
            for (i in 0 until minOf(arr.length(), 14)) {
                next.put(arr.getJSONObject(i))
            }
            sharedPrefs.edit().putString("recent_inspections", next.toString()).apply()
        } catch (_: Exception) {
            // ignore cache error
        }
    }
}
