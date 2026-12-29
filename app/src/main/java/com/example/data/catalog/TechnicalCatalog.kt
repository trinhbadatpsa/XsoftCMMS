package com.example.data.catalog

import com.example.data.model.AssetStatus
import com.example.data.model.ScheduleUtils
import com.example.data.model.TechnicalAsset
import com.example.data.model.TechnicalSystemInfo

object TechnicalCatalog {
    val systems: List<TechnicalSystemInfo> = listOf(
        TechnicalSystemInfo(1, "HỆ THỐNG CẤP THOÁT NƯỚC", "Cấp thoát nước", 2),
        TechnicalSystemInfo(2, "HỆ THỐNG XỬ LÝ NƯỚC THẢI", "Xử lý nước thải", 10),
        TechnicalSystemInfo(3, "HỆ THỐNG PCCC", "Hệ thống PCCC", 6),
        TechnicalSystemInfo(4, "HỆ THỐNG QUẠT TĂNG ÁP HÚT KHÓI", "Tăng áp hút khói", 34),
        TechnicalSystemInfo(5, "HỆ THỐNG CẤP KHÍ TƯƠI", "Cấp khí tươi", 4),
        TechnicalSystemInfo(6, "HỆ THỐNG CHILLER", "Hệ thống Chiller", 25),
        TechnicalSystemInfo(7, "HỆ THỐNG CẤP GIÓ TƯƠI", "Cấp gió tươi", 6),
        TechnicalSystemInfo(8, "THIẾT BỊ HỘI TRƯỜNG", "Thiết bị hội trường", 5),
        TechnicalSystemInfo(9, "HỆ THỐNG ĐIỆN", "Hệ thống điện", 4),
        TechnicalSystemInfo(10, "HỆ THỐNG BƠM THOÁT SÀN HẦM", "Bơm thoát sàn hầm", 4),
        TechnicalSystemInfo(11, "THIẾT BỊ PHÒNG SEVER", "Phòng Server", 4),
        TechnicalSystemInfo(12, "HỆ THỐNG THANG MÁY", "Thang máy", 9),
    )

    fun starterAssetsForUser(userId: String): List<TechnicalAsset> {
        val today = ScheduleUtils.todayDateKey()
        val lastMonth = ScheduleUtils.addDaysToDateKey(today, -35)
        val dueSoon = ScheduleUtils.addDaysToDateKey(lastMonth, 90)
        val lastQuarter = ScheduleUtils.addDaysToDateKey(today, -82)
        val dueUrgent = ScheduleUtils.addDaysToDateKey(lastQuarter, 90)

        fun asset(
            code: String,
            name: String,
            displayCode: String,
            sysIdx: Int,
            location: String,
            model: String,
            serial: String,
            year: String,
            cycleDays: Long = 90L,
            mCount: Long = 2L,
            rCount: Long = 0L,
            lastDate: String = lastMonth,
            nextDue: String = dueSoon,
            status: AssetStatus = AssetStatus.OPERATIONAL,
        ): TechnicalAsset {
            val sysName = systems.first { it.index == sysIdx }.name
            return TechnicalAsset(
                userId = userId,
                assetCode = code,
                name = name,
                displayCode = displayCode,
                systemIndex = sysIdx.toLong(),
                systemName = sysName,
                location = location,
                model = model,
                serial = serial,
                manufactureYear = year,
                cycleDays = cycleDays,
                maintenanceCount = mCount,
                repairCount = rCount,
                lastMaintainedDate = lastDate,
                nextDueDate = nextDue,
                status = status.name,
            )
        }

        return listOf(
            asset("1.1", "Bơm cấp nước sinh hoạt 1", "BCN-01", 1, "Hầm B2 - Phòng Bơm", "Pentax CM50-200A", "PTX-2022-01", "2022", 90L, 4L, 1L),
            asset("1.2", "Bơm cấp nước sinh hoạt 2", "BCN-02", 1, "Hầm B2 - Phòng Bơm", "Pentax CM50-200A", "PTX-2022-02", "2022", 90L, 4L, 0L),
            asset("2.1", "Bơm chìm nước thải hố thu 1", "BNT-01", 2, "Trạm XLNT Hầm B2", "Ebara 80DL53.7", "EB-XLNT-01", "2022", 60L, 6L, 1L),
            asset("2.2", "Máy thổi khí bể điều hòa", "MTK-01", 2, "Trạm XLNT Hầm B2", "Anlet BS65", "ANL-2022-11", "2022", 90L, 3L, 0L),
            asset("3.1", "Bơm chữa cháy điện chính", "PCCC-E01", 3, "Phòng Bơm PCCC B2", "Ebara 150x100FSKA", "EBR-FP-01", "2022", 30L, 10L, 0L),
            asset("3.2", "Bơm chữa cháy Diesel dự phòng", "PCCC-D01", 3, "Phòng Bơm PCCC B2", "Cummins / Clarke", "CLD-FP-02", "2022", 30L, 10L, 1L, lastQuarter, dueUrgent, AssetStatus.ATTENTION),
            asset("3.3", "Bơm bù áp PCCC", "PCCC-J01", 3, "Phòng Bơm PCCC B2", "Grundfos CR10-16", "GF-JK-03", "2022", 30L, 9L, 0L),
            asset("4.1", "Quạt tăng áp thang bộ 1", "QTA-01", 4, "Sân thượng Tầng Mái", "Kruger FSA 900", "KRG-TA-01", "2022", 90L, 3L, 0L),
            asset("4.2", "Quạt hút khói hành lang trục A", "QHK-01", 4, "Sân thượng Tầng Mái", "Kruger FSE 1000", "KRG-HK-01", "2022", 90L, 3L, 1L),
            asset("5.1", "Quạt cấp khí tươi tầng hầm B1", "QKT-B1", 5, "Hầm B1", "Fantech AXC-800", "FT-B1-01", "2022", 90L, 3L, 0L),
            asset("6.1", "Máy làm lạnh nước Chiller 1", "CH-01", 6, "Phòng Máy Chiller B1", "Daikin EWAD-TZ", "DK-CH-1001", "2022", 90L, 5L, 1L),
            asset("6.2", "Máy làm lạnh nước Chiller 2", "CH-02", 6, "Phòng Máy Chiller B1", "Daikin EWAD-TZ", "DK-CH-1002", "2022", 90L, 5L, 0L),
            asset("6.3", "Bơm nước lạnh sơ cấp 1 (CHWP-1)", "CHWP-01", 6, "Phòng Máy Chiller B1", "Grundfos TP150", "GF-CHW-01", "2022", 90L, 4L, 0L),
            asset("6.4", "Bơm nước giải nhiệt 1 (CDWP-1)", "CDWP-01", 6, "Phòng Máy Chiller B1", "Grundfos TP150", "GF-CDW-01", "2022", 90L, 4L, 0L),
            asset("6.5", "Tháp giải nhiệt Cooling Tower 1", "CT-01", 6, "Sân thượng", "Liang Chi LBC-400", "LC-CT-01", "2022", 60L, 6L, 1L, lastQuarter, dueUrgent, AssetStatus.ATTENTION),
            asset("6.6", "Hệ thống xử lý gió trung tâm AHU-01", "AHU-01", 6, "Phòng Kỹ thuật Tầng 2", "Daikin MD-AHU", "DK-AHU-01", "2022", 90L, 4L, 0L),
            asset("7.1", "Quạt cấp gió tươi PAU-01", "PAU-01", 7, "Tầng kỹ thuật", "Daikin PAU-3500", "DK-PAU-01", "2022", 90L, 3L, 0L),
            asset("8.1", "Tủ điện & UPS Hội trường lớn", "UPS-HT1", 8, "Phòng Điều khiển HT", "APC Symmetra PX", "APC-HT-01", "2023", 90L, 3L, 0L),
            asset("9.1", "Tủ điện phân phối tổng MSB Hạ thế", "MSB-01", 9, "Phòng Điện Hạ thế B1", "Schneider Blokset", "SE-MSB-01", "2022", 90L, 4L, 0L),
            asset("9.4", "Máy phát điện dự phòng 1500kVA", "GEN-01", 9, "Phòng Máy phát B1", "Cummins C1500D5", "CUM-GEN-01", "2022", 30L, 11L, 0L),
            asset("10.1", "Bơm thoát sàn hầm B2-01", "BTS-01", 10, "Hố ga Hầm B2", "Tsurumi 50B2.75", "TSR-B2-01", "2022", 60L, 5L, 0L),
            asset("11.1", "Điều hòa chính xác Phòng Server 1", "CRAC-01", 11, "Phòng Server Tầng 3", "Vertiv Liebert PEX", "VRT-SRV-01", "2023", 30L, 10L, 0L),
            asset("11.2", "UPS Phòng Server 40kVA", "UPS-SRV1", 11, "Phòng Server Tầng 3", "Eaton 93PM", "ETN-SRV-02", "2023", 90L, 4L, 0L),
            asset("12.1", "Thang máy hành khách TL-01", "ELV-01", 12, "Sảnh chính Trục A", "Mitsubishi Nexiez-MR", "MIT-ELV-01", "2022", 30L, 12L, 0L),
            asset("12.2", "Thang máy tải hàng / PCCC TL-02", "ELV-02", 12, "Sảnh kỹ thuật Trục B", "Mitsubishi Nexiez-MR", "MIT-ELV-02", "2022", 30L, 12L, 0L),
        )
    }
}
