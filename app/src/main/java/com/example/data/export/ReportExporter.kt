package com.example.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.catalog.TechnicalCatalog
import com.example.data.model.AnomalyEvaluator
import com.example.data.model.OpFieldKind
import com.example.data.model.OperationFormTemplate
import com.example.data.model.OperationLog
import com.example.data.model.ScheduleUtils
import com.example.data.model.TechnicalAsset
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReportExporter {

    private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    private const val CSV_MIME = "text/csv"

    fun shareAssetRegisterXlsx(context: Context, assets: List<TechnicalAsset>): Result<Intent> = runCatching {
        val bytes = buildAssetRegisterXlsx(assets)
        val file = writeTempReportFile(context, "Ly-lich-thiet-bi-${ScheduleUtils.todayDateKey()}.xlsx", bytes)
        createShareIntent(context, file, XLSX_MIME, "Báo cáo Lý lịch Thiết bị Xsoft CMMS")
    }

    fun shareAssetRegisterCsv(context: Context, assets: List<TechnicalAsset>): Result<Intent> = runCatching {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine("STT,Hệ thống,Tên thiết bị,Mã số,Nơi sử dụng,Model,Serial,Năm SX,Số lần bảo trì,Số lần sửa chữa,Hạn bảo trì kế tiếp,Trạng thái")
        assets.sortedBy { it.systemIndex }.forEach { a ->
            sb.appendLine(
                listOf(
                    a.assetCode,
                    a.systemName,
                    a.name,
                    a.displayCode,
                    a.location,
                    a.model,
                    a.serial,
                    a.manufactureYear,
                    a.maintenanceCount.toString(),
                    a.repairCount.toString(),
                    a.nextDueDate.ifBlank { "Chưa có mốc" },
                    a.status,
                ).joinToString(",") { csvEscape(it) },
            )
        }
        val file = writeTempReportFile(context, "Ly-lich-thiet-bi-${ScheduleUtils.todayDateKey()}.csv", sb.toString().toByteArray(Charsets.UTF_8))
        createShareIntent(context, file, CSV_MIME, "CSV Lý lịch Thiết bị Xsoft CMMS")
    }

    fun shareOperationMonthXlsx(
        context: Context,
        form: OperationFormTemplate,
        logs: List<OperationLog>,
        monthKey: String,
    ): Result<Intent> = runCatching {
        val bytes = buildOperationMonthXlsx(form, logs, monthKey)
        val safeCode = form.code.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = writeTempReportFile(context, "$safeCode-$monthKey.xlsx", bytes)
        createShareIntent(context, file, XLSX_MIME, "Sổ vận hành ${form.code} ($monthKey)")
    }

    fun shareOperationMonthCsv(
        context: Context,
        form: OperationFormTemplate,
        logs: List<OperationLog>,
        monthKey: String,
    ): Result<Intent> = runCatching {
        val sb = StringBuilder("\uFEFF")
        val headers = listOf("Ngày", "Giờ") + form.fields.map {
            if (it.unit.isNotBlank()) "${it.label} (${it.unit})" else it.label
        } + listOf("Người kiểm tra", "Bất thường", "Ghi chú")
        sb.appendLine(headers.joinToString(",") { csvEscape(it) })
        logs.filter { it.logDate.startsWith(monthKey) }
            .sortedWith(compareBy({ it.logDate }, { it.logTime }))
            .forEach { log ->
                val row = listOf(log.logDate, log.logTime) + form.fields.map { f ->
                    when (val v = log.readings[f.key].orEmpty()) {
                        AnomalyEvaluator.CHECK_OK -> "Đạt"
                        AnomalyEvaluator.CHECK_NG -> "Không đạt"
                        else -> v
                    }
                } + listOf(log.checkedBy, if (log.abnormalFlag) "BẤT THƯỜNG" else "Bình thường", log.note)
                sb.appendLine(row.joinToString(",") { csvEscape(it) })
            }
        val safeCode = form.code.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = writeTempReportFile(context, "$safeCode-$monthKey.csv", sb.toString().toByteArray(Charsets.UTF_8))
        createShareIntent(context, file, CSV_MIME, "CSV ${form.code} ($monthKey)")
    }

    private fun buildAssetRegisterXlsx(assets: List<TechnicalAsset>): ByteArray {
        val sheet1Rows = mutableListOf<List<XlsxCell>>()
        sheet1Rows.add(listOf(XlsxCell.text("DANH MỤC LÝ LỊCH HỆ THỐNG / THIẾT BỊ KỸ THUẬT — XSOFT CMMS", style = 1)))
        sheet1Rows.add(listOf(XlsxCell.text("Tổng số ${assets.size} thiết bị thuộc ${TechnicalCatalog.systems.size} hệ thống kỹ thuật", style = 3)))
        sheet1Rows.add(emptyList())
        sheet1Rows.add(
            listOf("STT", "Tên thiết bị", "Mã số", "Nơi sử dụng", "Nhãn hiệu / Model", "Số Serial", "Năm SX", "Số lần BT", "Số lần SC", "Hạn BT kế tiếp")
                .map { XlsxCell.text(it, style = 2) },
        )

        TechnicalCatalog.systems.forEach { sys ->
            val list = assets.filter { it.systemIndex.toInt() == sys.index || it.systemName == sys.name }
            if (list.isNotEmpty()) {
                sheet1Rows.add(
                    listOf(
                        XlsxCell.text("${sys.index}. ${sys.name} (${list.size} thiết bị)", style = 4),
                        XlsxCell.text("", style = 4),
                        XlsxCell.text("", style = 4),
                        XlsxCell.text("", style = 4),
                        XlsxCell.text("", style = 4),
                        XlsxCell.text("", style = 4),
                        XlsxCell.text("", style = 4),
                        XlsxCell.number(list.sumOf { it.maintenanceCount }.toDouble(), style = 4),
                        XlsxCell.number(list.sumOf { it.repairCount }.toDouble(), style = 4),
                        XlsxCell.text("", style = 4),
                    ),
                )
                list.forEach { a ->
                    val due = if (a.nextDueDate.length == 10) a.nextDueDate.split("-").reversed().joinToString("/") else "Chưa có mốc"
                    sheet1Rows.add(
                        listOf(
                            XlsxCell.text(a.assetCode),
                            XlsxCell.text(a.name),
                            XlsxCell.text(a.displayCode),
                            XlsxCell.text(a.location),
                            XlsxCell.text(a.model),
                            XlsxCell.text(a.serial),
                            XlsxCell.text(a.manufactureYear),
                            XlsxCell.number(a.maintenanceCount.toDouble()),
                            XlsxCell.number(a.repairCount.toDouble()),
                            XlsxCell.text(due),
                        ),
                    )
                }
            }
        }

        val sheet2Rows = mutableListOf<List<XlsxCell>>()
        sheet2Rows.add(listOf("STT", "Hệ thống kỹ thuật", "Số thiết bị thực tế", "Số lần bảo trì", "Số lần sửa chữa").map { XlsxCell.text(it, style = 2) })
        TechnicalCatalog.systems.forEach { sys ->
            val list = assets.filter { it.systemIndex.toInt() == sys.index || it.systemName == sys.name }
            sheet2Rows.add(
                listOf(
                    XlsxCell.number(sys.index.toDouble()),
                    XlsxCell.text(sys.name),
                    XlsxCell.number(list.size.toDouble()),
                    XlsxCell.number(list.sumOf { it.maintenanceCount }.toDouble()),
                    XlsxCell.number(list.sumOf { it.repairCount }.toDouble()),
                ),
            )
        }

        return packageXlsxWorkbook(
            listOf(
                XlsxSheet("DANH MUC THIET BI", sheet1Rows, mergeA1Cols = 10, freezeRow = 4),
                XlsxSheet("TONG HOP HE THONG", sheet2Rows, mergeA1Cols = 0, freezeRow = 1),
            ),
        )
    }

    private fun buildOperationMonthXlsx(
        form: OperationFormTemplate,
        logs: List<OperationLog>,
        monthKey: String,
    ): ByteArray {
        val totalCols = maxOf(6, form.fields.size + 5)
        val rows = mutableListOf<List<XlsxCell>>()
        rows.add(listOf(XlsxCell.text("SỔ VẬN HÀNH HỆ THỐNG KỸ THUẬT — ${form.title}", style = 1)))
        rows.add(listOf(XlsxCell.text("Mã biểu mẫu: ${form.code} | Ban hành: ${form.issuedDate} | Tháng ${monthKey.substring(5)}/${monthKey.substring(0, 4)}", style = 3)))
        rows.add(emptyList())

        val headers = listOf("Ngày", "Giờ") + form.fields.map { f ->
            if (f.unit.isNotBlank()) "${f.label} (${f.unit})" else f.label
        } + listOf("Người kiểm tra", "Đánh giá", "Ghi chú")
        rows.add(headers.map { XlsxCell.text(it, style = 2) })

        val byDay = logs.filter { it.logDate.startsWith(monthKey) }.groupBy { it.logDate }
        val daysCount = ScheduleUtils.daysInMonth(monthKey)
        val ymParts = monthKey.split("-")
        val monthStr = ymParts.getOrNull(1) ?: "01"
        val yearStr = ymParts.getOrNull(0) ?: "2026"

        for (day in 1..daysCount) {
            val dayKey = "$monthKey-${day.toString().padStart(2, '0')}"
            val displayDate = "${day.toString().padStart(2, '0')}/$monthStr/$yearStr"
            val dayLogs = byDay[dayKey]
            if (dayLogs.isNullOrEmpty()) {
                rows.add(listOf(XlsxCell.text(displayDate)))
            } else {
                for (log in dayLogs.sortedBy { it.logTime }) {
                    val rowStyle = if (log.abnormalFlag) 5 else 0
                    val cells = mutableListOf(
                        XlsxCell.text(displayDate, style = rowStyle),
                        XlsxCell.text(log.logTime, style = rowStyle),
                    )
                    for (f in form.fields) {
                        val raw = log.readings[f.key]?.trim().orEmpty()
                        if (raw.isEmpty()) {
                            cells.add(XlsxCell.text("", style = rowStyle))
                        } else if (f.kind == OpFieldKind.NUMBER) {
                            val num = raw.replace(",", ".").toDoubleOrNull()
                            if (num != null) cells.add(XlsxCell.number(num, style = rowStyle))
                            else cells.add(XlsxCell.text(raw, style = rowStyle))
                        } else {
                            cells.add(XlsxCell.text(raw, style = rowStyle))
                        }
                    }
                    cells.add(XlsxCell.text(log.checkedBy, style = rowStyle))
                    cells.add(XlsxCell.text(if (log.abnormalFlag) "BẤT THƯỜNG" else "Đạt", style = rowStyle))
                    cells.add(XlsxCell.text(log.note, style = rowStyle))
                    rows.add(cells)
                }
            }
        }

        rows.add(emptyList())
        rows.add(listOf(XlsxCell.text("Ký hiệu quy ước: ON/OFF (Mở/Tắt) | A/O/M (Tự động/Tắt/Bằng tay) | R/S/F (Chạy/Dừng/Lỗi) | ü/û (Đảm bảo/Không đảm bảo)", style = 3)))

        return packageXlsxWorkbook(
            listOf(XlsxSheet(form.code.take(31), rows, mergeA1Cols = totalCols, freezeRow = 4)),
        )
    }

    private fun writeTempReportFile(context: Context, filename: String, bytes: ByteArray): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, filename)
        file.writeBytes(bytes)
        return file
    }

    private fun createShareIntent(context: Context, file: File, mime: String, subject: String): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, subject)
    }

    private fun csvEscape(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private data class XlsxCell(
        val value: String,
        val isNumber: Boolean = false,
        val style: Int = 0,
    ) {
        companion object {
            fun text(v: String, style: Int = 0) = XlsxCell(v, false, style)
            fun number(v: Double, style: Int = 0) = XlsxCell(v.toString(), true, style)
        }
    }

    private data class XlsxSheet(
        val name: String,
        val rows: List<List<XlsxCell>>,
        val mergeA1Cols: Int,
        val freezeRow: Int,
    )

    private fun packageXlsxWorkbook(sheets: List<XlsxSheet>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun addEntry(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val sheetOverrides = sheets.indices.joinToString("") { idx ->
                """<Override PartName="/xl/worksheets/sheet${idx + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            addEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>$sheetOverrides</Types>""",
            )
            addEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            )
            val wbSheets = sheets.mapIndexed { idx, s ->
                """<sheet name="${xmlEscape(s.name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
            }.joinToString("")
            addEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>$wbSheets</sheets></workbook>""",
            )
            val wbRels = sheets.indices.joinToString("") { idx ->
                """<Relationship Id="rId${idx + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${idx + 1}.xml"/>"""
            } + """<Relationship Id="rId${sheets.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>"""
            addEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$wbRels</Relationships>""",
            )
            addEntry(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="4"><font><sz val="11"/><name val="Arial"/></font><font><b/><sz val="13"/><color rgb="FFFFFFFF"/><name val="Arial"/></font><font><b/><sz val="10"/><color rgb="FF111216"/><name val="Arial"/></font><font><b/><sz val="10"/><color rgb="FFB91C1C"/><name val="Arial"/></font></fonts><fills count="6"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF8C1D18"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFF3C65F"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFF3F4F6"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFFEE2E2"/></patternFill></fill></fills><borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border><border><left style="thin"><color rgb="FFD4D4D8"/></left><right style="thin"><color rgb="FFD4D4D8"/></right><top style="thin"><color rgb="FFD4D4D8"/></top><bottom style="thin"><color rgb="FFD4D4D8"/></bottom><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="6"><xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1"/><xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1"/><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="2" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1"/><xf numFmtId="0" fontId="3" fillId="5" borderId="1" xfId="0" applyFont="1" applyFill="1"/></cellXfs></styleSheet>""",
            )

            sheets.forEachIndexed { idx, sheet ->
                val rowsXml = sheet.rows.mapIndexed { rIdx, rowCells ->
                    if (rowCells.isEmpty()) return@mapIndexed ""
                    val rNum = rIdx + 1
                    val cellsXml = rowCells.mapIndexed { cIdx, cell ->
                        val ref = "${colLetter(cIdx)}$rNum"
                        if (cell.isNumber) {
                            """<c r="$ref" s="${cell.style}"><v>${cell.value}</v></c>"""
                        } else {
                            """<c r="$ref" s="${cell.style}" t="inlineStr"><is><t>${xmlEscape(cell.value)}</t></is></c>"""
                        }
                    }.joinToString("")
                    """<row r="$rNum">$cellsXml</row>"""
                }.joinToString("")

                val sheetViews = if (sheet.freezeRow > 0) {
                    """<sheetViews><sheetView workbookViewId="0"><pane ySplit="${sheet.freezeRow}" topLeftCell="A${sheet.freezeRow + 1}" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>"""
                } else {
                    ""
                }
                val mergeXml = if (sheet.mergeA1Cols > 1) {
                    val lastCol = colLetter(sheet.mergeA1Cols - 1)
                    """<mergeCells count="2"><mergeCell ref="A1:${lastCol}1"/><mergeCell ref="A2:${lastCol}2"/></mergeCells>"""
                } else {
                    ""
                }
                addEntry(
                    "xl/worksheets/sheet${idx + 1}.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">$sheetViews<cols><col min="1" max="1" width="14" customWidth="1"/><col min="2" max="20" width="20" customWidth="1"/></cols><sheetData>$rowsXml</sheetData>$mergeXml</worksheet>""",
                )
            }
        }
        return baos.toByteArray()
    }

    private fun colLetter(zeroBased: Int): String {
        var n = zeroBased
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
