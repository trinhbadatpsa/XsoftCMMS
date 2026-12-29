package com.example.data.catalog

import com.example.data.model.OpField
import com.example.data.model.OpFieldKind
import com.example.data.model.OperationFormTemplate

object OperationFormsCatalog {
    private val optOnOff = listOf("ON", "OFF")
    private val optAom = listOf("A", "O", "M")
    private val optRsf = listOf("R", "S", "F")
    private val optCheck = listOf("ü", "û")
    private val optChillerState = listOf("ON", "OFF", "FAULT")

    private fun chillerFields(): List<OpField> = listOf(
        OpField("f2", "Giờ chạy máy nén #1", "Giờ", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 100000.0),
        OpField("f3", "Trạng thái máy", "ON/OFF/FAULT", OpFieldKind.CHOICE, optChillerState),
        OpField("f4", "Nhiệt độ nước lạnh cấp (Leaving)", "°C", OpFieldKind.NUMBER, minNormal = 5.0, maxNormal = 12.0),
        OpField("f5", "Nhiệt độ nước lạnh hồi (Entering)", "°C", OpFieldKind.NUMBER, minNormal = 9.0, maxNormal = 17.0),
        OpField("f6", "Áp suất hút (Evap Press)", "kPa", OpFieldKind.NUMBER, minNormal = 200.0, maxNormal = 450.0),
        OpField("f7", "Áp suất đẩy (Cond Press)", "kPa", OpFieldKind.NUMBER, minNormal = 700.0, maxNormal = 1550.0),
        OpField("f8", "Nhiệt độ nước giải nhiệt vào", "°C", OpFieldKind.NUMBER, minNormal = 24.0, maxNormal = 35.0),
        OpField("f9", "Nhiệt độ nước giải nhiệt ra", "°C", OpFieldKind.NUMBER, minNormal = 28.0, maxNormal = 40.0),
        OpField("f10", "Dòng điện máy nén (%RLA)", "%", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 105.0),
        OpField("f11", "Điện áp nguồn (Used supply volt)", "V", OpFieldKind.NUMBER, minNormal = 360.0, maxNormal = 420.0),
        OpField("f12", "Cường độ dòng điện pha", "A", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 650.0),
        OpField("f13", "Áp suất dầu bôi trơn", "kPa", OpFieldKind.NUMBER, minNormal = 150.0, maxNormal = 600.0),
        OpField("f14", "Số lần khởi động", "Lần", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 50000.0),
        OpField("f15", "Lưu lượng dòng chảy (Flow)", "ü/û", OpFieldKind.CHECK, optCheck),
        OpField("f16", "Bể bù inox & van cấp nước", "ü/û", OpFieldKind.CHECK, optCheck),
    )

    private fun electricalFields(): List<OpField> = listOf(
        OpField("f2", "Điện áp dây L1-L2", "V", OpFieldKind.NUMBER, minNormal = 360.0, maxNormal = 420.0),
        OpField("f3", "Điện áp dây L2-L3", "V", OpFieldKind.NUMBER, minNormal = 360.0, maxNormal = 420.0),
        OpField("f4", "Điện áp dây L3-L1", "V", OpFieldKind.NUMBER, minNormal = 360.0, maxNormal = 420.0),
        OpField("f5", "Dòng điện pha L1", "A", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 2500.0),
        OpField("f6", "Dòng điện pha L2", "A", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 2500.0),
        OpField("f7", "Dòng điện pha L3", "A", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 2500.0),
        OpField("f8", "Hệ số công suất (Cos φ)", "", OpFieldKind.NUMBER, minNormal = 0.85, maxNormal = 1.0),
        OpField("f9", "Tần số lưới điện", "Hz", OpFieldKind.NUMBER, minNormal = 49.5, maxNormal = 50.5),
        OpField("f10", "Nhiệt độ phòng / tủ MSB", "°C", OpFieldKind.NUMBER, minNormal = 18.0, maxNormal = 42.0),
        OpField("f11", "Tình trạng cách điện & vệ sinh", "ü/û", OpFieldKind.CHECK, optCheck),
    )

    private fun generatorFields(): List<OpField> = listOf(
        OpField("f2", "Chế độ tủ điều khiển", "A/O/M", OpFieldKind.CHOICE, optAom),
        OpField("f3", "Điện áp ắc quy khởi động", "V", OpFieldKind.NUMBER, minNormal = 24.0, maxNormal = 28.5),
        OpField("f4", "Mức nhiên liệu dầu Diesel", "%", OpFieldKind.NUMBER, minNormal = 50.0, maxNormal = 100.0),
        OpField("f5", "Nhiệt độ nước làm mát", "°C", OpFieldKind.NUMBER, minNormal = 20.0, maxNormal = 95.0),
        OpField("f6", "Áp suất dầu bôi trơn", "bar", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 7.0),
        OpField("f7", "Số giờ chạy tích lũy", "Giờ", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 50000.0),
        OpField("f8", "Kiểm tra rò rỉ dầu / nước", "ü/û", OpFieldKind.CHECK, optCheck),
    )

    private fun pumpFields(): List<OpField> = listOf(
        OpField("f2", "Nguồn điện cấp tủ", "ON/OFF", OpFieldKind.CHOICE, optOnOff),
        OpField("f3", "Chế độ vận hành", "A/O/M", OpFieldKind.CHOICE, optAom),
        OpField("f4", "Trạng thái bơm", "R/S/F", OpFieldKind.CHOICE, optRsf),
        OpField("f5", "Áp suất đầu đẩy", "bar", OpFieldKind.NUMBER, minNormal = 1.5, maxNormal = 12.0),
        OpField("f6", "Dòng điện động cơ", "A", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 250.0),
        OpField("f7", "Tần số biến tần", "Hz", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 52.0),
        OpField("f8", "Rò rỉ phớt / tiếng ồn", "ü/û", OpFieldKind.CHECK, optCheck),
    )

    private fun fanFields(): List<OpField> = listOf(
        OpField("f2", "Nguồn điện tủ quạt", "ON/OFF", OpFieldKind.CHOICE, optOnOff),
        OpField("f3", "Chế độ hoạt động", "A/O/M", OpFieldKind.CHOICE, optAom),
        OpField("f4", "Trạng thái chạy quạt", "R/S/F", OpFieldKind.CHOICE, optRsf),
        OpField("f5", "Dòng điện quạt", "A", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 150.0),
        OpField("f6", "Chênh áp / Độ rung dây đai", "ü/û", OpFieldKind.CHECK, optCheck),
    )

    private fun ahuFields(): List<OpField> = listOf(
        OpField("f2", "Nguồn & Chế độ", "A/O/M", OpFieldKind.CHOICE, optAom),
        OpField("f3", "Trạng thái quạt cấp", "R/S/F", OpFieldKind.CHOICE, optRsf),
        OpField("f4", "Nhiệt độ gió cấp", "°C", OpFieldKind.NUMBER, minNormal = 13.0, maxNormal = 25.0),
        OpField("f5", "Nhiệt độ gió hồi", "°C", OpFieldKind.NUMBER, minNormal = 20.0, maxNormal = 29.0),
        OpField("f6", "Tần số biến tần quạt", "Hz", OpFieldKind.NUMBER, minNormal = 20.0, maxNormal = 50.0),
        OpField("f7", "Độ mở van nước lạnh", "%", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 100.0),
        OpField("f8", "Tình trạng phin lọc & máng ngưng", "ü/û", OpFieldKind.CHECK, optCheck),
    )

    private fun serverRoomFields(): List<OpField> = listOf(
        OpField("f2", "Nhiệt độ phòng Server", "°C", OpFieldKind.NUMBER, minNormal = 18.0, maxNormal = 25.0),
        OpField("f3", "Độ ẩm tương đối", "%RH", OpFieldKind.NUMBER, minNormal = 40.0, maxNormal = 60.0),
        OpField("f4", "Trạng thái điều hòa CRAC 1", "R/S/F", OpFieldKind.CHOICE, optRsf),
        OpField("f5", "Trạng thái điều hòa CRAC 2", "R/S/F", OpFieldKind.CHOICE, optRsf),
        OpField("f6", "Tải UPS Server", "%", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 80.0),
        OpField("f7", "Hệ thống chữa cháy khí FM200", "ü/û", OpFieldKind.CHECK, optCheck),
    )

    private fun roFields(): List<OpField> = listOf(
        OpField("f2", "Nguồn điện hệ thống RO", "ON/OFF", OpFieldKind.CHOICE, optOnOff),
        OpField("f3", "Chế độ vận hành", "A/O/M", OpFieldKind.CHOICE, optAom),
        OpField("f4", "Áp suất cột lọc thô", "kg/cm²", OpFieldKind.NUMBER, minNormal = 1.0, maxNormal = 4.5),
        OpField("f5", "Áp suất màng RO", "kg/cm²", OpFieldKind.NUMBER, minNormal = 4.0, maxNormal = 12.0),
        OpField("f6", "Chỉ số TDS nước tinh khiết", "ppm", OpFieldKind.NUMBER, minNormal = 0.0, maxNormal = 30.0),
        OpField("f7", "Đèn UV & Rửa màng", "ü/û", OpFieldKind.CHECK, optCheck),
    )

    private fun elevatorFields(): List<OpField> = listOf(
        OpField("f2", "Nguồn điện phòng máy", "ON/OFF", OpFieldKind.CHOICE, optOnOff),
        OpField("f3", "Nhiệt độ phòng máy thang", "°C", OpFieldKind.NUMBER, minNormal = 15.0, maxNormal = 36.0),
        OpField("f4", "Hoạt động cabin & cửa tầng", "ü/û", OpFieldKind.CHECK, optCheck),
        OpField("f5", "Hệ thống cứu hộ ARD & Intercom", "ü/û", OpFieldKind.CHECK, optCheck),
    )

    val allForms: List<OperationFormTemplate> = listOf(
        OperationFormTemplate("bm_01", "BM.QT.KT.04.03.01", "PHÒNG MÁY HẠ THẾ & TỦ MSB", "HỆ THỐNG ĐIỆN", fields = electricalFields()),
        OperationFormTemplate("bm_02", "BM.QT.KT.04.03.02", "MÁY PHÁT ĐIỆN DỰ PHÒNG 1500KVA", "HỆ THỐNG ĐIỆN", fields = generatorFields()),
        OperationFormTemplate("bm_03", "BM.QT.KT.04.03.03", "MÁY LÀM LẠNH NƯỚC CHILLER 1", "HỆ THỐNG CHILLER", chillerNumber = 1, fields = chillerFields()),
        OperationFormTemplate("bm_04", "BM.QT.KT.04.03.04", "MÁY LÀM LẠNH NƯỚC CHILLER 2", "HỆ THỐNG CHILLER", chillerNumber = 2, fields = chillerFields()),
        OperationFormTemplate("bm_05", "BM.QT.KT.04.03.05", "BƠM NƯỚC LẠNH SƠ CẤP (CHWP)", "HỆ THỐNG CHILLER", fields = pumpFields()),
        OperationFormTemplate("bm_06", "BM.QT.KT.04.03.06", "BƠM NƯỚC GIẢI NHIỆT (CDWP)", "HỆ THỐNG CHILLER", fields = pumpFields()),
        OperationFormTemplate("bm_07", "BM.QT.KT.04.03.07", "THÁP GIẢI NHIỆT SỐ 1", "HỆ THỐNG CHILLER", fields = fanFields()),
        OperationFormTemplate("bm_08", "BM.QT.KT.04.03.08", "THÁP GIẢI NHIỆT SỐ 2", "HỆ THỐNG CHILLER", fields = fanFields()),
        OperationFormTemplate("bm_09", "BM.QT.KT.04.03.09", "HỆ THỐNG XỬ LÝ GIÓ AHU 01 - 04", "HỆ THỐNG CHILLER", fields = ahuFields()),
        OperationFormTemplate("bm_10", "BM.QT.KT.04.03.10", "HỆ THỐNG XỬ LÝ GIÓ AHU 05 - 08", "HỆ THỐNG CHILLER", fields = ahuFields()),
        OperationFormTemplate("bm_11", "BM.QT.KT.04.03.11", "THIẾT BỊ PHÒNG SERVER & CRAC", "THIẾT BỊ PHÒNG SEVER", fields = serverRoomFields()),
        OperationFormTemplate("bm_12", "BM.QT.KT.04.03.12", "TRẠM BƠM CẤP NƯỚC SINH HOẠT", "HỆ THỐNG CẤP THOÁT NƯỚC", fields = pumpFields()),
        OperationFormTemplate("bm_13", "BM.QT.KT.04.03.13", "HỆ THỐNG LỌC NƯỚC RO TRUNG TÂM", "HỆ THỐNG CẤP THOÁT NƯỚC", fields = roFields()),
        OperationFormTemplate("bm_14", "BM.QT.KT.04.03.14", "TRẠM XỬ LÝ NƯỚC THẢI", "HỆ THỐNG XỬ LÝ NƯỚC THẢI", fields = pumpFields()),
        OperationFormTemplate("bm_15", "BM.QT.KT.04.03.15", "TRẠM BƠM PCCC (ĐIỆN - DIESEL - BÙ ÁP)", "HỆ THỐNG PCCC", fields = pumpFields()),
        OperationFormTemplate("bm_16", "BM.QT.KT.04.03.16", "TỦ TRUNG TÂM BÁO CHÁY ĐỊA CHỈ", "HỆ THỐNG PCCC", fields = electricalFields()),
        OperationFormTemplate("bm_17", "BM.QT.KT.04.03.17", "QUẠT TĂNG ÁP THANG BỘ TRỤC A", "HỆ THỐNG QUẠT TĂNG ÁP HÚT KHÓI", fields = fanFields()),
        OperationFormTemplate("bm_18", "BM.QT.KT.04.03.18", "QUẠT TĂNG ÁP THANG BỘ TRỤC B", "HỆ THỐNG QUẠT TĂNG ÁP HÚT KHÓI", fields = fanFields()),
        OperationFormTemplate("bm_19", "BM.QT.KT.04.03.19", "QUẠT HÚT KHÓI HÀNH LANG TẦNG", "HỆ THỐNG QUẠT TĂNG ÁP HÚT KHÓI", fields = fanFields()),
        OperationFormTemplate("bm_20", "BM.QT.KT.04.03.20", "QUẠT CẤP KHÍ TƯƠI TẦNG HẦM B1", "HỆ THỐNG CẤP KHÍ TƯƠI", fields = fanFields()),
        OperationFormTemplate("bm_21", "BM.QT.KT.04.03.21", "QUẠT HÚT KHÍ THẢI TẦNG HẦM B2", "HỆ THỐNG CẤP KHÍ TƯƠI", fields = fanFields()),
        OperationFormTemplate("bm_22", "BM.QT.KT.04.03.22", "QUẠT CẤP GIÓ TƯƠI PAU-01", "HỆ THỐNG CẤP GIÓ TƯƠI", fields = ahuFields()),
        OperationFormTemplate("bm_23", "BM.QT.KT.04.03.23", "QUẠT CẤP GIÓ TƯƠI PAU-02", "HỆ THỐNG CẤP GIÓ TƯƠI", fields = ahuFields()),
        OperationFormTemplate("bm_24", "BM.QT.KT.04.03.24", "HỆ THỐNG BƠM THOÁT SÀN HẦM B1/B2", "HỆ THỐNG BƠM THOÁT SÀN HẦM", fields = pumpFields()),
        OperationFormTemplate("bm_25", "BM.QT.KT.04.03.25", "THANG MÁY HÀNH KHÁCH TL-01..05", "HỆ THỐNG THANG MÁY", fields = elevatorFields()),
        OperationFormTemplate("bm_26", "BM.QT.KT.04.03.26", "THANG MÁY HÀNG & PCCC TL-06..09", "HỆ THỐNG THANG MÁY", fields = elevatorFields()),
        OperationFormTemplate("bm_27", "BM.QT.KT.04.03.27", "TỦ ĐIỆN TẦNG & CHIẾU SÁNG CÔNG CỘNG", "HỆ THỐNG ĐIỆN", fields = electricalFields()),
        OperationFormTemplate("bm_28", "BM.QT.KT.04.03.28", "QUẠT HÚT MÙI BẾP & TĂNG ÁP BỔ SUNG", "HỆ THỐNG QUẠT TĂNG ÁP HÚT KHÓI", fields = fanFields()),
        OperationFormTemplate("bm_29", "BM.QT.KT.04.03.29", "BỂ NƯỚC NGẦM & BỂ NƯỚC MÁI", "HỆ THỐNG CẤP THOÁT NƯỚC", fields = roFields()),
        OperationFormTemplate("bm_30", "BM.QT.KT.04.03.30", "HỆ THỐNG ĐIỀU HÒA VRV PHÒNG GYM 1", "HỆ THỐNG CHILLER", fields = ahuFields()),
        OperationFormTemplate("bm_31", "BM.QT.KT.04.03.31", "HỆ THỐNG ĐIỀU HÒA VRV PHÒNG GYM 2", "HỆ THỐNG CHILLER", fields = ahuFields()),
        OperationFormTemplate("bm_32", "BM.QT.KT.04.03.32", "BÌNH TÍCH ÁP & VAN ĐIỀU ÁP CHILLER", "HỆ THỐNG CHILLER", fields = pumpFields()),
        OperationFormTemplate("bm_33", "BM.QT.KT.04.03.33", "HỆ THỐNG ĐÈN SỰ CỐ & EXIT TÒA NHÀ", "HỆ THỐNG PCCC", fields = electricalFields()),
        OperationFormTemplate("bm_34", "BM.QT.KT.04.03.34", "TỦ BÙ CÔNG SUẤT PHẢN KHÁNG COS φ", "HỆ THỐNG ĐIỆN", fields = electricalFields()),
        OperationFormTemplate("bm_35", "BM.QT.KT.04.03.35", "TỦ ĐIỆN & UPS HỘI TRƯỜNG TRUNG TÂM", "THIẾT BỊ HỘI TRƯỜNG", issuedDate = "28/10/2024", fields = electricalFields()),
        OperationFormTemplate("bm_36", "BM.QT.KT.04.03.36", "HỆ THỐNG ÂM THANH & ÁNH SÁNG HỘI TRƯỜNG", "THIẾT BỊ HỘI TRƯỜNG", fields = serverRoomFields()),
    )
}
