package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.TechnicalAsset
import com.example.data.model.WorkOrderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineVisionDefectClassifierTest {

    private fun solidBitmap(color: Int, size: Int = 48): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        return bmp
    }

    @Test
    fun classifyBitmap_detectsOverheatForIntenseRed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classifier = OfflineVisionDefectClassifier(context)
        val result = classifier.classifyBitmap(solidBitmap(Color.rgb(240, 30, 20)))
        assertEquals(DefectCategory.OVERHEAT, result.category)
        assertEquals("OFFLINE_TFLITE_LOCAL", result.engineMode)
    }

    @Test
    fun classifyBitmap_detectsCorrosionForRustTone() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classifier = OfflineVisionDefectClassifier(context)
        val result = classifier.classifyBitmap(solidBitmap(Color.rgb(180, 95, 35)))
        assertEquals(DefectCategory.CORROSION, result.category)
    }

    @Test
    fun classifyBitmap_detectsLeakForDarkWetPooling() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classifier = OfflineVisionDefectClassifier(context)
        val result = classifier.classifyBitmap(solidBitmap(Color.rgb(20, 22, 24)))
        assertEquals(DefectCategory.LEAK, result.category)
    }

    @Test
    fun classifyBitmap_detectsCrackForHighContrastStripes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classifier = OfflineVisionDefectClassifier(context)
        val bmp = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
        for (y in 0 until 48) {
            for (x in 0 until 48) {
                bmp.setPixel(x, y, if (x % 2 == 0) Color.rgb(230, 230, 230) else Color.rgb(110, 110, 110))
            }
        }
        val result = classifier.classifyBitmap(bmp)
        assertEquals(DefectCategory.CRACK, result.category)
    }

    @Test
    fun classifyBitmap_mixedOverheatAndRust_prioritizesOverheat() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classifier = OfflineVisionDefectClassifier(context)
        val bmp = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
        for (y in 0 until 48) {
            for (x in 0 until 48) {
                bmp.setPixel(x, y, if (y < 24) Color.rgb(240, 30, 20) else Color.rgb(180, 95, 35))
            }
        }
        val result = classifier.classifyBitmap(bmp)
        assertEquals(DefectCategory.OVERHEAT, result.category)
    }

    @Test
    fun classifyBitmap_mixedOverheatAndLeak_prioritizesOverheat() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classifier = OfflineVisionDefectClassifier(context)
        val bmp = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
        for (y in 0 until 48) {
            for (x in 0 until 48) {
                bmp.setPixel(x, y, if (y < 24) Color.rgb(240, 25, 20) else Color.rgb(18, 20, 22))
            }
        }
        val result = classifier.classifyBitmap(bmp)
        assertEquals(DefectCategory.OVERHEAT, result.category)
    }

    @Test
    fun classifyBitmap_tiny1x1NeutralBitmap_returnsNormal() {
        val classifier = OfflineVisionDefectClassifier(null)
        val result = classifier.classifyBitmap(solidBitmap(Color.rgb(150, 155, 160), size = 1))
        assertEquals(DefectCategory.NORMAL, result.category)
        assertTrue(classifier.loadCachedInspections().isEmpty())
    }

    @Test
    fun classifyBitmap_neutralInputFallsBackToNormalAndPersistsCache() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classifier = OfflineVisionDefectClassifier(context)
        val result = classifier.classifyBitmap(solidBitmap(Color.rgb(150, 155, 160)))
        assertEquals(DefectCategory.NORMAL, result.category)
        assertTrue(classifier.loadCachedInspections().isNotEmpty())
    }

    @Test
    fun loadCachedInspections_capsAt15AndHandlesUnknownCodeAndCorruptJson() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("xsoft_offline_vision_cache", Context.MODE_PRIVATE)
        val classifier = OfflineVisionDefectClassifier(context)
        repeat(17) {
            classifier.classifyBitmap(solidBitmap(Color.rgb(150, 155, 160)))
        }
        assertEquals(15, classifier.loadCachedInspections().size)

        // Unknown category code falls back to NORMAL
        prefs.edit().putString(
            "recent_inspections",
            """[{"code":"NON_EXISTENT","confidence":0.5,"engineMode":"OFFLINE_TFLITE_LOCAL","findingsVi":"Unknown"}]""",
        ).apply()
        val parsed = classifier.loadCachedInspections()
        assertEquals(1, parsed.size)
        assertEquals(DefectCategory.NORMAL, parsed.first().category)

        // Partially corrupt JSON array (valid object followed by malformed string) returns empty safely
        prefs.edit().putString(
            "recent_inspections",
            """[{"code":"OVERHEAT","confidence":0.9},"not-an-object"]""",
        ).apply()
        assertTrue(classifier.loadCachedInspections().isEmpty())

        // Corrupt JSON when saving does not crash caller
        prefs.edit().putString("recent_inspections", "{corrupt json").apply()
        val safeResult = classifier.classifyBitmap(solidBitmap(Color.rgb(150, 155, 160)))
        assertEquals(DefectCategory.NORMAL, safeResult.category)
        assertTrue(classifier.loadCachedInspections().isEmpty())
    }

    @Test
    fun suggestWorkOrderTemplate_mapsDefectToCmAndNormalToInspection() {
        val classifier = OfflineVisionDefectClassifier(null)
        val asset = TechnicalAsset(id = "a1", name = "Chiller #1", systemName = "CHILLER")

        val leakResult = DefectClassificationResult(
            category = DefectCategory.LEAK,
            confidence = 0.88f,
            engineMode = "OFFLINE_TFLITE_LOCAL",
            findingsVi = "Rò rỉ dầu",
            recommendedChecklist = listOf("Lau sạch dầu"),
        )
        val cmWo = classifier.suggestWorkOrderTemplate(leakResult, asset, "Tech A")
        assertEquals(WorkOrderType.CM.name, cmWo.woType)

        val normalResult = leakResult.copy(category = DefectCategory.NORMAL)
        val inspWo = classifier.suggestWorkOrderTemplate(normalResult, null, "Tech A")
        assertEquals(WorkOrderType.INSPECTION.name, inspWo.woType)
    }
}
