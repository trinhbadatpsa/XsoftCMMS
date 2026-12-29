package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.OperationFormsCatalog
import com.example.data.catalog.TechnicalCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.AssetStatus
import com.example.data.model.OperationLog
import com.example.data.model.ScheduleUtils
import com.example.data.model.TechnicalAsset
import com.example.data.model.UiState
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderStatus
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LiveTelemetryChip
import com.example.ui.components.StatusPill
import com.example.ui.components.SystemHealthBar
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Surface1
import com.example.ui.theme.Surface2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    language: AppLanguage,
    assetsState: UiState<List<TechnicalAsset>>,
    logsState: UiState<List<OperationLog>>,
    workOrdersState: UiState<List<WorkOrder>>,
    onOpenAiScan: () -> Unit,
    onOpenEquipment: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onOpenReports: () -> Unit,
    onSeedCatalog: () -> Unit,
) {
    val isVi = language == AppLanguage.VI
    val assets = (assetsState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val workOrders = (workOrdersState as? UiState.Success)?.data.orEmpty()

    val today = ScheduleUtils.todayDateKey()
    val todayFormsCount = logs.filter { it.logDate == today }.map { it.formId }.distinct().size
    val abnormalCount = logs.count { it.abnormalFlag }
    val openWoCount = workOrders.count { it.status == WorkOrderStatus.OPEN.name || it.status == WorkOrderStatus.IN_PROGRESS.name }
    val attentionAssets = assets.count { it.status != AssetStatus.OPERATIONAL.name }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                colors = CardDefaults.cardColors(containerColor = Surface1),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_control_room_hero),
                        contentDescription = stringResource(id = R.string.cd_control_room_hero),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x33111216), Color(0xEE111216)),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        LiveTelemetryChip(
                            text = if (isVi) "TRUNG TÂM ĐIỀU HÀNH TRỰC TUYẾN" else "LIVE CONTROL CENTER",
                        )
                        Column {
                            Text(
                                text = if (isVi) "Vận hành & Bảo trì Kỹ thuật" else "Technical Operations & CMMS",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isVi) {
                                    "12 hệ thống · ${OperationFormsCatalog.allForms.size} biểu mẫu BM.QT.KT.04.03 · AI Vision"
                                } else {
                                    "12 systems · ${OperationFormsCatalog.allForms.size} BM.QT.KT.04.03 forms · AI Vision"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldAccent,
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenAiScan,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("dashboard_scan_ai_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                ) {
                    Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isVi) "Quét ảnh AI" else "AI Gauge Scan", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenReports,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("dashboard_export_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isVi) "Xuất báo cáo" else "Export XLSX", color = GoldAccent, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (assetsState is UiState.Loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            }
        } else if (assetsState is UiState.Error) {
            item {
                Surface(
                    color = DangerRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = assetsState.message,
                        color = DangerRed,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiMetricCard(
                        label = if (isVi) "Thiết bị quản lý" else "Managed Assets",
                        value = "${assets.size}",
                        hint = if (attentionAssets > 0) "$attentionAssets cần theo dõi" else "12 hệ thống đồng bộ",
                        icon = Icons.Filled.PrecisionManufacturing,
                        accent = GoldAccent,
                        modifier = Modifier.weight(1f),
                    )
                    KpiMetricCard(
                        label = if (isVi) "Sổ vận hành hôm nay" else "Logged Today",
                        value = "$todayFormsCount/${OperationFormsCatalog.allForms.size}",
                        hint = "${logs.size} lượt ghi tổng",
                        icon = Icons.Filled.FactCheck,
                        accent = EmeraldOk,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiMetricCard(
                        label = if (isVi) "Phiếu bảo trì mở" else "Open Work Orders",
                        value = "$openWoCount",
                        hint = "${workOrders.size} phiếu trong hệ thống",
                        icon = Icons.Filled.Build,
                        accent = InfoBlue,
                        modifier = Modifier.weight(1f),
                    )
                    KpiMetricCard(
                        label = if (isVi) "Cảnh báo bất thường" else "Abnormal Alerts",
                        value = "$abnormalCount",
                        hint = if (abnormalCount > 0) "Cần kiểm tra kỹ thuật" else "Thông số ổn định",
                        icon = Icons.Filled.Warning,
                        accent = if (abnormalCount > 0) DangerRed else EmeraldOk,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (assets.isEmpty() && assetsState is UiState.Success) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Surface2),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isVi) "Khởi tạo danh mục 12 hệ thống kỹ thuật" else "Initialize 12 Technical Systems",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldAccent,
                        )
                        Text(
                            text = if (isVi) {
                                "Nạp nhanh 25 thiết bị đại diện cho cả 12 hệ thống (Chiller, Điện MSB, PCCC, Bơm, Thang máy, Server...)."
                            } else {
                                "Seed representative equipment across all 12 building MEP systems."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = onSeedCatalog,
                            modifier = Modifier.height(48.dp).testTag("seed_catalog_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
                        ) {
                            Icon(Icons.Filled.Engineering, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isVi) "Nạp danh mục chuẩn" else "Seed Standard Register", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface1),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isVi) "Tình trạng 12 Hệ thống Kỹ thuật" else "12 Technical Systems Health",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        OutlinedButton(onClick = onOpenEquipment, modifier = Modifier.height(36.dp)) {
                            Text(if (isVi) "Chi tiết" else "Details", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                        }
                    }

                    TechnicalCatalog.systems.forEach { sys ->
                        val sysAssets = assets.filter { it.systemIndex.toInt() == sys.index }
                        val total = maxOf(sysAssets.size, 0)
                        val ok = sysAssets.count { it.status == AssetStatus.OPERATIONAL.name }
                        val attn = total - ok
                        if (total > 0) {
                            SystemHealthBar(
                                label = "${sys.index}. ${sys.shortName}",
                                operationalCount = ok,
                                attentionCount = attn,
                                totalCount = total,
                            )
                        }
                    }
                    if (assets.isEmpty()) {
                        Text(
                            text = if (isVi) "Chưa có thiết bị nào được nạp." else "No equipment registered yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }

        item {
            val recentAbnormal = logs.filter { it.abnormalFlag }.take(4)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface1),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isVi) "Cảnh báo thông số gần đây" else "Recent Technical Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        OutlinedButton(onClick = onOpenMaintenance, modifier = Modifier.height(36.dp)) {
                            Text(if (isVi) "Phiếu BT" else "Work Orders", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                        }
                    }
                    if (recentAbnormal.isEmpty()) {
                        Text(
                            text = if (isVi) "Chưa phát hiện thông số vượt ngưỡng trong sổ vận hành." else "No threshold anomalies detected in logs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldOk,
                        )
                    } else {
                        recentAbnormal.forEach { log ->
                            Surface(
                                color = Surface2,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(log.formTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        StatusPill(text = "${log.logDate} ${log.logTime}", color = DangerRed)
                                    }
                                    Text(
                                        text = log.abnormalSummary.ifBlank { log.note },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DangerRed,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
