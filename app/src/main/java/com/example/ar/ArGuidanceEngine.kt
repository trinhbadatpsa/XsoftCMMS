package com.example.ar

import android.content.Context
import com.example.data.model.WorkOrder
import com.google.ar.core.ArCoreApk

enum class ArTrackingMode(val labelVi: String) {
    ARCORE_LIVE("ARCore 3D Tracking"),
    FALLBACK_3D_OVERLAY("Camera + 3D Wireframe AR"),
}

data class ArGuidanceStep(
    val stepNumber: Int,
    val titleVi: String,
    val instructionVi: String,
    val componentTag: String,
    val anchorXFraction: Float,
    val anchorYFraction: Float,
    val torqueOrSpec: String = "",
    val safetyWarningVi: String = "",
    val linkedChecklistItem: String? = null,
)

class ArGuidanceSessionState(
    val workOrder: WorkOrder,
    val steps: List<ArGuidanceStep>,
    val trackingMode: ArTrackingMode,
    val currentIndex: Int = 0,
) {
    val currentStep: ArGuidanceStep
        get() = steps[currentIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))]

    val isFirstStep: Boolean get() = currentIndex <= 0
    val isLastStep: Boolean get() = currentIndex >= steps.lastIndex

    fun nextStep(): ArGuidanceSessionState =
        if (isLastStep) this
        else ArGuidanceSessionState(workOrder, steps, trackingMode, currentIndex + 1)

    fun previousStep(): ArGuidanceSessionState =
        if (isFirstStep) this
        else ArGuidanceSessionState(workOrder, steps, trackingMode, currentIndex - 1)
}

object ArGuidanceEngine {

    fun detectTrackingMode(context: Context): ArTrackingMode {
        return try {
            val availability = ArCoreApk.getInstance().checkAvailability(context)
            if (availability.isSupported) {
                ArTrackingMode.ARCORE_LIVE
            } else {
                ArTrackingMode.FALLBACK_3D_OVERLAY
            }
        } catch (_: Throwable) {
            ArTrackingMode.FALLBACK_3D_OVERLAY
        }
    }

    fun buildGuidanceSteps(workOrder: WorkOrder): List<ArGuidanceStep> {
        val systemUpper = workOrder.systemName.uppercase()
        val checklist = workOrder.checklistItems

        val baseSteps = when {
            systemUpper.contains("CHILLER") || systemUpper.contains("HVAC") -> listOf(
                ArGuidanceStep(
                    stepNumber = 1,
                    titleVi = "Cô lập nguồn & van chặn",
                    instructionVi = "Khóa aptomat MCC cấp nguồn Chiller và đóng van bướm đường hút/đẩy trước khi tháo nắp.",
                    componentTag = "VALVE-ISO-01",
                    anchorXFraction = 0.34f,
                    anchorYFraction = 0.48f,
                    torqueOrSpec = "Lockout/Tagout 380V",
                    safetyWarningVi = "Đo không điện trước khi mở tủ điều khiển",
                    linkedChecklistItem = checklist.getOrNull(0),
                ),
                ArGuidanceStep(
                    stepNumber = 2,
                    titleVi = "Kiểm tra đầu nén & cảm biến áp suất",
                    instructionVi = "Quét điểm neo 3D vào cụm đồng hồ cao/thấp áp và siết kiểm tra khớp nối ống dẫn gas.",
                    componentTag = "COMP-HEAD-A",
                    anchorXFraction = 0.56f,
                    anchorYFraction = 0.42f,
                    torqueOrSpec = "Áp suất tĩnh 8.5–12.0 bar",
                    safetyWarningVi = "Mang găng tay chống bỏng lạnh khi kiểm tra đường hồi",
                    linkedChecklistItem = checklist.getOrNull(1),
                ),
                ArGuidanceStep(
                    stepNumber = 3,
                    titleVi = "Vệ sinh bầu ngưng / thay phin lọc",
                    instructionVi = "Tháo 6 bu-lông mặt bích theo thứ tự chéo góc để làm sạch ống trao đổi nhiệt.",
                    componentTag = "CONDENSER-CAP",
                    anchorXFraction = 0.50f,
                    anchorYFraction = 0.62f,
                    torqueOrSpec = "Lực siết 42 N·m",
                    safetyWarningVi = "Kiểm tra gioăng EPDM mới trước khi lắp lại",
                    linkedChecklistItem = checklist.getOrNull(2),
                ),
                ArGuidanceStep(
                    stepNumber = 4,
                    titleVi = "Chạy thử & kiểm rung đa trục",
                    instructionVi = "Mở van tuần hoàn, cấp nguồn chạy không tải 5 phút và xác nhận độ rung < 2.8 mm/s.",
                    componentTag = "HMI-REM-01",
                    anchorXFraction = 0.68f,
                    anchorYFraction = 0.35f,
                    torqueOrSpec = "Rung < 2.8 mm/s | ΔT > 4.5°C",
                    linkedChecklistItem = checklist.getOrNull(3),
                ),
            )

            systemUpper.contains("ĐIỆN") || systemUpper.contains("MSB") || systemUpper.contains("ELECTRIC") -> listOf(
                ArGuidanceStep(
                    stepNumber = 1,
                    titleVi = "Xác nhận cắt máy cắt tổng (LOTO)",
                    instructionVi = "Đưa ACB về vị trí TEST/DISCONNECTED, kiểm tra đèn báo pha bằng bút thử trung thế.",
                    componentTag = "ACB-MAIN-01",
                    anchorXFraction = 0.42f,
                    anchorYFraction = 0.50f,
                    torqueOrSpec = "0 V AC Verified",
                    safetyWarningVi = "Bắt buộc đeo găng cách điện 1000V và thảm cách điện",
                    linkedChecklistItem = checklist.getOrNull(0),
                ),
                ArGuidanceStep(
                    stepNumber = 2,
                    titleVi = "Quét nhiệt thanh cái đồng (Busbar)",
                    instructionVi = "Căn khung 3D vào đầu cos đấu nối cáp tổng để đo nhiệt độ điểm tiếp xúc.",
                    componentTag = "BUSBAR-L1-L2-L3",
                    anchorXFraction = 0.55f,
                    anchorYFraction = 0.38f,
                    torqueOrSpec = "Nhiệt độ < 65°C | Lực siết 55 N·m",
                    linkedChecklistItem = checklist.getOrNull(1),
                ),
                ArGuidanceStep(
                    stepNumber = 3,
                    titleVi = "Vệ sinh & siết lại đầu cos",
                    instructionVi = "Dùng cờ-lê lực chuẩn 55 N·m siết lại các thanh cái pha và trung tính.",
                    componentTag = "TERMINAL-BLOCK",
                    anchorXFraction = 0.48f,
                    anchorYFraction = 0.64f,
                    torqueOrSpec = "55 N·m ± 5%",
                    linkedChecklistItem = checklist.getOrNull(2),
                ),
            )

            else -> listOf(
                ArGuidanceStep(
                    stepNumber = 1,
                    titleVi = "Khoanh vùng an toàn thiết bị",
                    instructionVi = "Xác định vị trí khóa cách ly năng lượng và đặt biển cảnh báo đang bảo trì.",
                    componentTag = "LOTO-TAG",
                    anchorXFraction = 0.35f,
                    anchorYFraction = 0.45f,
                    torqueOrSpec = "An toàn LOTO",
                    safetyWarningVi = "Đảm bảo áp suất/nhiệt độ đã xả về mức an toàn",
                    linkedChecklistItem = checklist.getOrNull(0),
                ),
                ArGuidanceStep(
                    stepNumber = 2,
                    titleVi = "Kiểm tra cụm truyền động & cảm biến",
                    instructionVi = "Hướng khung AR vào ổ bi, phớt làm kín và giắc cảm biến để kiểm tra rò rỉ/ăn mòn.",
                    componentTag = "BEARING-HOUSING",
                    anchorXFraction = 0.54f,
                    anchorYFraction = 0.50f,
                    torqueOrSpec = "Độ rung < 3.0 mm/s",
                    linkedChecklistItem = checklist.getOrNull(1),
                ),
                ArGuidanceStep(
                    stepNumber = 3,
                    titleVi = "Thay thế linh kiện theo định mức",
                    instructionVi = "Tháo mặt bích theo thứ tự đối xứng, lắp phụ tùng chuẩn và cân chỉnh đồng tâm trục.",
                    componentTag = "FLANGE-ASSY",
                    anchorXFraction = 0.50f,
                    anchorYFraction = 0.60f,
                    torqueOrSpec = "Sai lệch đồng tâm < 0.05 mm",
                    linkedChecklistItem = checklist.getOrNull(2),
                ),
                ArGuidanceStep(
                    stepNumber = 4,
                    titleVi = "Vận hành thử & nghiệm thu",
                    instructionVi = "Khởi động lại thiết bị, kiểm tra thông số ổn định trong 3 phút và ký xác nhận.",
                    componentTag = "ACCEPTANCE-OK",
                    anchorXFraction = 0.64f,
                    anchorYFraction = 0.38f,
                    torqueOrSpec = "Đạt chuẩn vận hành",
                    linkedChecklistItem = checklist.getOrNull(3),
                ),
            )
        }

        return baseSteps
    }

    fun startSession(context: Context, workOrder: WorkOrder): ArGuidanceSessionState {
        return ArGuidanceSessionState(
            workOrder = workOrder,
            steps = buildGuidanceSteps(workOrder),
            trackingMode = detectTrackingMode(context),
            currentIndex = 0,
        )
    }
}
