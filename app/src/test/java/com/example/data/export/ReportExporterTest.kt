package com.example.data.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.OperationFormsCatalog
import com.example.data.model.AnomalyEvaluator
import com.example.data.model.OpFieldKind
import com.example.data.model.OperationLog
import com.example.data.model.TechnicalAsset
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReportExporterTest {

    @Before
    fun setUp() {
        mockkStatic(FileProvider::class)
        every { FileProvider.getUriForFile(any(), any(), any()) } answers {
            val file = thirdArg<File>()
            Uri.parse("content://com.aistudio.xsoftcmms.q7v2nm.fileprovider/reports/${file.name}")
        }
    }

    @After
    fun tearDown() {
        unmockkStatic(FileProvider::class)
    }

    private fun sampleAssets() = listOf(
        TechnicalAsset(
            id = "a1",
            assetCode = "6.1",
            name = "Chiller \"1\"",
            displayCode = "CH-01",
            systemIndex = 6L,
            systemName = "HỆ THỐNG CHILLER",
            location = "Hầm B1",
            model = "Daikin",
            serial = "SN-01",
            manufactureYear = "2022",
            maintenanceCount = 3L,
            repairCount = 1L,
            nextDueDate = "2026-12-30",
            status = "OPERATIONAL",
        ),
    )

    @Test
    fun shareAssetRegisterCsvAndXlsx_createValidFilesAndReturnChooserIntent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val csvRes = ReportExporter.shareAssetRegisterCsv(context, sampleAssets())
        assertTrue("CSV export failed: ${csvRes.exceptionOrNull()}", csvRes.isSuccess)
        assertEquals(Intent.ACTION_CHOOSER, csvRes.getOrThrow().action)

        val reportsDir = File(context.cacheDir, "reports")
        val csvFile = reportsDir.listFiles { _, name -> name.endsWith(".csv") }?.maxByOrNull { it.lastModified() }
        assertTrue(csvFile != null && csvFile.exists())
        val csvText = csvFile!!.readText(Charsets.UTF_8)
        assertTrue(csvText.startsWith("\uFEFF"))
        assertTrue(csvText.contains("\"Chiller \"\"1\"\"\""))

        val xlsxRes = ReportExporter.shareAssetRegisterXlsx(context, sampleAssets())
        assertTrue("XLSX export failed: ${xlsxRes.exceptionOrNull()}", xlsxRes.isSuccess)
        val xlsxFile = reportsDir.listFiles { _, name -> name.endsWith(".xlsx") }?.maxByOrNull { it.lastModified() }
        assertTrue(xlsxFile != null && xlsxFile.exists())
        ZipFile(xlsxFile!!).use { zip ->
            assertTrue(zip.getEntry("[Content_Types].xml") != null)
            assertTrue(zip.getEntry("xl/workbook.xml") != null)
            assertTrue(zip.getEntry("xl/worksheets/sheet1.xml") != null)
            assertTrue(zip.getEntry("xl/worksheets/sheet2.xml") != null)
        }
    }

    @Test
    fun shareOperationMonthCsvAndXlsx_includeBmQtKt0403ReadingsAndFlags() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val form = OperationFormsCatalog.allForms.first()
        val numberKey = form.fields.firstOrNull { it.kind == OpFieldKind.NUMBER }?.key
        val checkKeys = form.fields.filter { it.kind == OpFieldKind.CHECK }.map { it.key }
        val readings = buildMap {
            if (numberKey != null) put(numberKey, "1250")
            if (checkKeys.isNotEmpty()) put(checkKeys[0], AnomalyEvaluator.CHECK_OK)
            if (checkKeys.size >= 2) put(checkKeys[1], AnomalyEvaluator.CHECK_NG)
        }
        val logs = listOf(
            OperationLog(
                id = "l1",
                formId = form.id,
                formCode = form.code,
                formTitle = form.title,
                systemName = form.systemName,
                logDate = "2026-12-05",
                logTime = "08:30",
                checkedBy = "Kỹ sư A",
                readings = readings,
                abnormalFlag = true,
                note = "Cần kiểm tra bể bù",
            ),
        )

        val csvRes = ReportExporter.shareOperationMonthCsv(context, form, logs, "2026-12")
        assertTrue(csvRes.isSuccess)
        val reportsDir = File(context.cacheDir, "reports")
        val csvFile = reportsDir.listFiles { _, name -> name.contains("2026-12.csv") }?.maxByOrNull { it.lastModified() }
        val csvContent = csvFile!!.readText(Charsets.UTF_8)
        if (checkKeys.isNotEmpty()) assertTrue(csvContent.contains("Đạt"))
        if (checkKeys.size >= 2) assertTrue(csvContent.contains("Không đạt"))
        assertTrue(csvContent.contains("BẤT THƯỜNG"))

        val xlsxRes = ReportExporter.shareOperationMonthXlsx(context, form, logs, "2026-12")
        assertTrue(xlsxRes.isSuccess)
        val xlsxFile = reportsDir.listFiles { _, name -> name.contains("2026-12.xlsx") }?.maxByOrNull { it.lastModified() }
        ZipFile(xlsxFile!!).use { zip ->
            val sheetXml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).bufferedReader().readText()
            assertTrue(sheetXml.contains(form.code))
            assertTrue(sheetXml.contains("BẤT THƯỜNG"))
        }
    }

    @Test
    fun shareAssetRegisterCsv_fileProviderFailureReturnsFailureResult() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        mockkStatic(FileProvider::class)
        every { FileProvider.getUriForFile(any(), any(), any()) } throws IllegalStateException("FileProvider IO error")
        val res = ReportExporter.shareAssetRegisterCsv(context, sampleAssets())
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is IllegalStateException)
    }
}
