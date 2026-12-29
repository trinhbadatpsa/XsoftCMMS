package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.example.ar.ArGuidanceEngine
import com.example.ar.ArTrackingMode
import com.example.data.ai.DefectCategory
import com.example.data.ai.OfflineVisionDefectClassifier
import com.example.data.model.TechnicalAsset
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderPriority
import com.example.data.model.WorkOrderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArGuidanceAndVisionTest {

    @Test
    fun `AR guidance builds chiller assembly steps and advances safely with fallback tracking`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val wo = WorkOrder(
            id = "wo-ar-1",
            assetId = "asset-ch1",
            assetName = "Chiller Carrier 350RT",
            systemName = "Hệ thống Chiller & Giải nhiệt trung tâm",
            title = "Bảo trì bình ngưng Chiller",
            checklistItems = listOf("Cô lập điện", "Đo áp suất", "Vệ sinh ống", "Chạy thử"),
        )

        val session = ArGuidanceEngine.startSession(context, wo)
        assertEquals(4, session.steps.size)
        assertEquals(1, session.currentStep.stepNumber)
        assertEquals("VALVE-ISO-01", session.currentStep.componentTag)
        assertTrue(session.trackingMode == ArTrackingMode.FALLBACK_3D_OVERLAY || session.trackingMode == ArTrackingMode.ARCORE_LIVE)

        val step2 = session.nextStep()
        assertEquals(2, step2.currentStep.stepNumber)
        assertFalse(step2.isFirstStep)

        val backTo1 = step2.previousStep()
        assertEquals(1, backTo1.currentStep.stepNumber)
        assertTrue(backTo1.isFirstStep)
    }

    @Test
    fun `Offline AI Vision classifies corrosion, leak, crack, and normal bitmaps accurately and caches locally`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classifier = OfflineVisionDefectClassifier(context)

        val sampleCases = listOf(
            DefectCategory.CORROSION to buildSyntheticBitmap(DefectCategory.CORROSION),
            DefectCategory.LEAK to buildSyntheticBitmap(DefectCategory.LEAK),
            DefectCategory.CRACK to buildSyntheticBitmap(DefectCategory.CRACK),
            DefectCategory.OVERHEAT to buildSyntheticBitmap(DefectCategory.OVERHEAT),
            DefectCategory.NORMAL to buildSyntheticBitmap(DefectCategory.NORMAL),
        )

        var correct = 0
        for ((expected, bmp) in sampleCases) {
            val result = classifier.classifyBitmap(bmp)
            if (result.category == expected) correct++
            assertTrue(result.confidence >= 0.7f)
        }

        val accuracy = correct.toDouble() / sampleCases.size.toDouble()
        assertTrue("Expected offline classifier accuracy >= 80%, was $accuracy", accuracy >= 0.8)

        val cached = classifier.loadCachedInspections()
        assertTrue(cached.size >= 5)

        val crackResult = classifier.classifyBitmap(buildSyntheticBitmap(DefectCategory.CRACK))
        val suggestedWo = classifier.suggestWorkOrderTemplate(
            result = crackResult,
            asset = TechnicalAsset(id = "a-1", name = "Bơm tuần hoàn #2", systemName = "Cấp nước"),
            technicianName = "Kỹ sư Bình",
        )
        assertEquals(WorkOrderType.CM.name, suggestedWo.woType)
        assertEquals(WorkOrderPriority.CRITICAL.name, suggestedWo.priority)
        assertTrue(suggestedWo.checklistItems.isNotEmpty())
    }

    private fun buildSyntheticBitmap(category: DefectCategory): Bitmap {
        val w = 96
        val h = 96
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val baseColor = Color.rgb(148, 152, 158)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val pixel = when (category) {
                    DefectCategory.CORROSION -> {
                        val dx = x - 48
                        val dy = y - 48
                        if (dx * dx + dy * dy <= 34 * 34) Color.rgb(185, 88, 32) else baseColor
                    }
                    DefectCategory.LEAK -> {
                        val dx = x - 48
                        val dy = y - 48
                        if (dx * dx + dy * dy <= 34 * 34) Color.rgb(20, 22, 24) else baseColor
                    }
                    DefectCategory.CRACK -> {
                        if (x % 14 == 0 && y in 6..90) Color.rgb(12, 12, 12) else baseColor
                    }
                    DefectCategory.OVERHEAT -> {
                        val dx = x - 48
                        val dy = y - 48
                        if (dx * dx + dy * dy <= 32 * 32) Color.rgb(240, 40, 30) else baseColor
                    }
                    DefectCategory.NORMAL -> baseColor
                }
                bmp.setPixel(x, y, pixel)
            }
        }
        return bmp
    }
}
