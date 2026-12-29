package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.OperationFormsCatalog
import com.example.data.export.ReportExporter
import com.example.data.model.AppLanguage
import com.example.data.model.OperationLog
import com.example.data.model.TechnicalAsset
import com.example.data.model.UiState
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldMuted
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Surface1
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ReportsScreen(
    language: AppLanguage,
    userEmail: String,
    selectedFormId: String,
    selectedMonth: String,
    assetsState: UiState<List<TechnicalAsset>>,
    logsState: UiState<List<OperationLog>>,
    onSelectForm: (String) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onToggleLanguage: () -> Unit,
    onPostMessage: (String) -> Unit,
    onSignOut: () -> Unit,
    analyticsEnabled: Boolean = false,
    onToggleAnalytics: (Boolean) -> Unit = {},
    onRequestDeleteAccount: () -> Unit = {},
) {
    val context = LocalContext.current
    val isVi = language == AppLanguage.VI
    val assets = (assetsState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val activeForm = remember(selectedFormId) {
        OperationFormsCatalog.allForms.firstOrNull { it.id == selectedFormId } ?: OperationFormsCatalog.allForms.first()
    }
    var lastStatus by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = if (isVi) "Trung tâm Xuất Báo Cáo Chuẩn" else "Standard Report Export Center",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Text(
                text = if (isVi) "Xuất file Excel (.xlsx) & CSV chuẩn xác theo mẫu Lý lịch Thiết bị và Sổ Vận Hành BM.QT.KT.04.03." else "Export standardized .xlsx & .csv workbooks.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        // Report 1: Asset Register
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface1),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.TableView, contentDescription = null, tint = GoldAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("1. Báo cáo Lý lịch Hệ thống / Thiết bị", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Bao gồm 2 sheet: DANH_MUC_THIET_BI (nhóm theo 12 hệ thống, STT, Model, Serial, số lần BT/SC, hạn kế tiếp) và TONG_HOP_HE_THONG.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text("Hiện có ${assets.size} thiết bị sẵn sàng xuất.", style = MaterialTheme.typography.labelMedium, color = GoldLight)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                ReportExporter.shareAssetRegisterXlsx(context, assets)
                                    .onSuccess { intent -> context.startActivity(intent) }
                                    .onFailure { err ->
                                        lastStatus = err.message
                                        onPostMessage(err.message ?: "Lỗi xuất XLSX")
                                    }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_assets_xlsx_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Xuất Excel (.xlsx)")
                        }
                        OutlinedButton(
                            onClick = {
                                ReportExporter.shareAssetRegisterCsv(context, assets)
                                    .onSuccess { intent -> context.startActivity(intent) }
                                    .onFailure { err -> onPostMessage(err.message ?: "Lỗi xuất CSV") }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text("Xuất CSV", color = GoldAccent)
                        }
                    }
                }
            }
        }

        // Report 2: BM.QT.KT.04.03 Operation Log
        item {
            val formMonthLogs = logs.filter { it.formId == activeForm.id && it.logDate.startsWith(selectedMonth) }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface1),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.TableView, contentDescription = null, tint = GoldAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("2. Sổ Vận Hành BM.QT.KT.04.03 (Đủ 31 ngày)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text("Chọn biểu mẫu cần xuất:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(OperationFormsCatalog.allForms, key = { it.id }) { form ->
                            FilterChip(
                                selected = form.id == activeForm.id,
                                onClick = { onSelectForm(form.id) },
                                label = { Text("${form.code} · ${form.title.take(18)}") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldMuted, selectedLabelColor = GoldLight),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Kỳ báo cáo (${formMonthLogs.size} lượt ghi):", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onShiftMonth(-1) }) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "Tháng trước", tint = TextPrimary)
                            }
                            Text("${selectedMonth.substring(5)}/${selectedMonth.substring(0, 4)}", style = MaterialTheme.typography.titleSmall, color = GoldAccent)
                            IconButton(onClick = { onShiftMonth(1) }) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Tháng sau", tint = TextPrimary)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                ReportExporter.shareOperationMonthXlsx(context, activeForm, logs, selectedMonth)
                                    .onSuccess { intent -> context.startActivity(intent) }
                                    .onFailure { err -> onPostMessage(err.message ?: "Lỗi xuất XLSX") }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_bm_xlsx_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
                        ) {
                            Text("Xuất BM.04.03 (.xlsx)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                ReportExporter.shareOperationMonthCsv(context, activeForm, logs, selectedMonth)
                                    .onSuccess { intent -> context.startActivity(intent) }
                                    .onFailure { err -> onPostMessage(err.message ?: "Lỗi xuất CSV") }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text("Xuất CSV", color = GoldAccent)
                        }
                    }
                }
            }
        }

        if (!lastStatus.isNullOrBlank()) {
            item {
                Text(lastStatus.orEmpty(), style = MaterialTheme.typography.bodySmall, color = DangerRed)
            }
        }

        // Account & Settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface1),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (isVi) "Tài khoản & Cài đặt" else "Account & Settings", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Google Account: ${userEmail.ifBlank { "Đã xác thực" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isVi) "Ngôn ngữ: VI" else "Language: EN", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sign_out_button"),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                        ) {
                            Icon(Icons.Filled.Logout, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isVi) "Đăng xuất" else "Sign Out", color = DangerRed)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isVi) "Phân tích ẩn danh (Analytics)" else "Anonymous Analytics",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = if (isVi) "Không thu thập email, UID hoặc vị trí" else "No email, user ID, or location sent",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = analyticsEnabled,
                            onCheckedChange = onToggleAnalytics,
                            modifier = Modifier.testTag("analytics_consent_switch"),
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestDeleteAccount,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_account_delete_button"),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isVi) "Xóa tài khoản & dữ liệu" else "Delete Account & Data", color = DangerRed)
                    }
                }
            }
        }
    }
}
