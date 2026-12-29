package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage { VI, EN }

enum class AssetStatus(val labelVi: String, val labelEn: String) {
    OPERATIONAL("Vận hành tốt", "Operational"),
    ATTENTION("Cần theo dõi", "Attention"),
    FAULT("Sự cố / Bảo trì", "Fault");

    companion object {
        fun fromRaw(raw: String): AssetStatus =
            entries.firstOrNull { it.name == raw } ?: OPERATIONAL
    }
}

enum class WorkOrderType(val labelVi: String, val labelEn: String) {
    PM("Bảo trì định kỳ", "Preventive"),
    CM("Sửa chữa sự cố", "Corrective"),
    INSPECTION("Kiểm tra kỹ thuật", "Inspection");

    companion object {
        fun fromRaw(raw: String): WorkOrderType =
            entries.firstOrNull { it.name == raw } ?: PM
    }
}

enum class WorkOrderPriority(val labelVi: String, val labelEn: String) {
    LOW("Thấp", "Low"),
    MEDIUM("Trung bình", "Medium"),
    HIGH("Cao", "High"),
    CRITICAL("Khẩn cấp", "Critical");

    companion object {
        fun fromRaw(raw: String): WorkOrderPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class WorkOrderStatus(val labelVi: String, val labelEn: String) {
    OPEN("Mở mới", "Open"),
    IN_PROGRESS("Đang xử lý", "In Progress"),
    COMPLETED("Hoàn thành", "Completed"),
    CANCELLED("Đã hủy", "Cancelled");

    companion object {
        fun fromRaw(raw: String): WorkOrderStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class TechnicalAsset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assetCode: String = "",
    val name: String = "",
    val displayCode: String = "",
    val systemIndex: Long = 1L,
    val systemName: String = "",
    val location: String = "",
    val model: String = "",
    val serial: String = "",
    val manufactureYear: String = "",
    val cycleDays: Long = 90L,
    val maintenanceCount: Long = 0L,
    val repairCount: Long = 0L,
    val lastMaintainedDate: String = "",
    val nextDueDate: String = "",
    val status: String = AssetStatus.OPERATIONAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OperationLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val formId: String = "",
    val formCode: String = "",
    val formTitle: String = "",
    val systemName: String = "",
    val logDate: String = "",
    val logTime: String = "",
    val checkedBy: String = "",
    val readings: Map<String, String> = emptyMap(),
    val aiSuggestedKeys: List<String> = emptyList(),
    val abnormalFlag: Boolean = false,
    val abnormalSummary: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WorkOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assetId: String = "",
    val assetName: String = "",
    val systemName: String = "",
    val title: String = "",
    val woType: String = WorkOrderType.PM.name,
    val priority: String = WorkOrderPriority.MEDIUM.name,
    val status: String = WorkOrderStatus.OPEN.name,
    val assigneeName: String = "",
    val dueDate: String = "",
    val checklistItems: List<String> = emptyList(),
    val completedChecklistItems: List<String> = emptyList(),
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class OpFieldKind { NUMBER, CHECK, CHOICE, TEXT }

data class OpField(
    val key: String,
    val label: String,
    val unit: String = "",
    val kind: OpFieldKind,
    val options: List<String> = emptyList(),
    val minNormal: Double? = null,
    val maxNormal: Double? = null,
)

data class OperationFormTemplate(
    val id: String,
    val code: String,
    val title: String,
    val systemName: String,
    val issuedDate: String = "29/4/2026",
    val chillerNumber: Int? = null,
    val fields: List<OpField>,
)

data class TechnicalSystemInfo(
    val index: Int,
    val name: String,
    val shortName: String,
    val expectedRegisterCount: Int,
)

enum class AnchorType(val labelVi: String) {
    PLANE_HORIZONTAL("Mặt phẳng ngang"),
    PLANE_VERTICAL("Mặt phẳng đứng"),
    IMAGE_MARKER("Nhãn thiết bị"),
    WORLD_OFFSET("Tọa độ 3D"),
}

data class Vec3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
)

data class RepairStep(
    val id: String = "",
    val order: Int,
    val title: String,
    val description: String,
    val anchorType: AnchorType = AnchorType.PLANE_VERTICAL,
    val markerOffset: Vec3 = Vec3(),
    val mediaUrl: String? = null,
    val checklistItemId: String? = null,
    val componentTag: String = "",
    val torqueOrSpec: String = "",
    val safetyWarningVi: String = "",
    val completed: Boolean = false,
)

object ScheduleUtils {
    private val vnTz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

    fun todayDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = vnTz
        return sdf.format(Calendar.getInstance(vnTz).time)
    }

    fun currentMonthKey(): String = todayDateKey().substring(0, 7)

    fun currentTimeKey(): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        sdf.timeZone = vnTz
        return sdf.format(Calendar.getInstance(vnTz).time)
    }

    fun addDaysToDateKey(dateKey: String, days: Int): String {
        if (dateKey.length != 10) return ""
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.timeZone = vnTz
            val parsed = sdf.parse(dateKey) ?: return ""
            val cal = Calendar.getInstance(vnTz)
            cal.time = parsed
            cal.add(Calendar.DAY_OF_YEAR, days)
            sdf.format(cal.time)
        } catch (_: Exception) {
            ""
        }
    }

    fun daysInMonth(monthKey: String): Int {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.set(y, m - 1, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun shiftMonth(monthKey: String, delta: Int): String {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val total = y * 12 + (m - 1) + delta
        val ny = total / 12
        val nm = (total % 12) + 1
        return String.format(Locale.US, "%04d-%02d", ny, nm)
    }
}

object AnomalyEvaluator {
    const val CHECK_OK = "ü"
    const val CHECK_NG = "û"

    fun evaluate(form: OperationFormTemplate, readings: Map<String, String>): List<String> {
        val warnings = mutableListOf<String>()
        for (field in form.fields) {
            val raw = readings[field.key]?.trim().orEmpty()
            if (raw.isEmpty()) continue
            when (field.kind) {
                OpFieldKind.CHECK -> {
                    if (raw == CHECK_NG) {
                        warnings.add("${field.label}: Không đảm bảo ($CHECK_NG)")
                    }
                }
                OpFieldKind.CHOICE -> {
                    if (raw.equals("FAULT", ignoreCase = true) ||
                        raw.equals("F", ignoreCase = true) ||
                        raw.equals("TRIP", ignoreCase = true)
                    ) {
                        warnings.add("${field.label}: Trạng thái lỗi ($raw)")
                    }
                }
                OpFieldKind.NUMBER -> {
                    val num = raw.replace(",", ".").toDoubleOrNull()
                    if (num == null) {
                        warnings.add("${field.label}: Giá trị số không hợp lệ ($raw)")
                    } else {
                        if (field.minNormal != null && num < field.minNormal) {
                            warnings.add("${field.label}: Thấp hơn ngưỡng (${num} < ${field.minNormal} ${field.unit})")
                        }
                        if (field.maxNormal != null && num > field.maxNormal) {
                            warnings.add("${field.label}: Vượt ngưỡng (${num} > ${field.maxNormal} ${field.unit})")
                        }
                    }
                }
                OpFieldKind.TEXT -> Unit
            }
        }
        return warnings
    }
}
