package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.OperationFormsCatalog
import com.example.data.model.AnomalyEvaluator
import com.example.data.model.AppLanguage
import com.example.data.model.OperationFormTemplate
import com.example.data.model.OperationLog
import com.example.data.model.ScheduleUtils
import com.example.data.model.UiState
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldMuted
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Surface1
import com.example.ui.theme.Surface2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.VisionScanUiState

@Composable
fun OperationsScreen(
    language: AppLanguage,
    selectedFormId: String,
    selectedMonth: String,
    logsState: UiState<List<OperationLog>>,
    visionState: VisionScanUiState,
    defaultTechnician: String,
    openScannerImmediately: Boolean,
    onConsumeOpenScanner: () -> Unit,
    onSelectForm: (String) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onScanImages: (OperationFormTemplate, List<Uri>, Int?) -> Unit,
    onResetVision: () -> Unit,
    onSaveLog: (OperationLog) -> Unit,
) {
    val isVi = language == AppLanguage.VI
    var query by remember { mutableStateOf("") }
    val forms = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) OperationFormsCatalog.allForms
        else OperationFormsCatalog.allForms.filter {
            "${it.code} ${it.title} ${it.systemName}".lowercase().contains(q)
        }
    }
    val activeForm = remember(selectedFormId) {
        OperationFormsCatalog.allForms.firstOrNull { it.id == selectedFormId } ?: OperationFormsCatalog.allForms.first()
    }

    val allLogs = (logsState as? UiState.Success)?.data.orEmpty()
    val monthLogs = remember(allLogs, activeForm.id, selectedMonth) {
        allLogs.filter { it.formId == activeForm.id && it.logDate.startsWith(selectedMonth) }
    }
    val byDay = remember(monthLogs) { monthLogs.groupBy { it.logDate } }
    val daysCount = remember(selectedMonth) { ScheduleUtils.daysInMonth(selectedMonth) }
    val today = ScheduleUtils.todayDateKey()

    var editingDialog by remember(openScannerImmediately) {
        mutableStateOf<Pair<String, OperationLog?>?>(
            if (openScannerImmediately) {
                onConsumeOpenScanner()
                today to null
            } else {
                null
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = GoldAccent) },
                placeholder = { Text(if (isVi) "Tìm 36 biểu mẫu BM.QT.KT.04.03…" else "Search 36 forms…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("operations_search_input"),
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(forms, key = { it.id }) { form ->
                    val isSelected = form.id == activeForm.id
                    Surface(
                        modifier = Modifier
                            .width(235.dp)
                            .clickable { onSelectForm(form.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) GoldMuted else Surface1,
                        border = BorderStroke(1.dp, if (isSelected) GoldAccent else BorderSubtle),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(form.code, style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                            Text(
                                text = form.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${form.fields.size} thông số · ${form.systemName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface1),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeForm.code, style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                            Text(activeForm.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(activeForm.systemName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onShiftMonth(-1) }) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "Tháng trước", tint = TextPrimary)
                            }
                            Text(
                                text = "${selectedMonth.substring(5)}/${selectedMonth.substring(0, 4)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldLight,
                            )
                            IconButton(onClick = { onShiftMonth(1) }) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Tháng sau", tint = TextPrimary)
                            }
                        }

                        Button(
                            onClick = { editingDialog = today to null },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("open_operation_scanner_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                        ) {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isVi) "Quét AI / Ghi sổ" else "AI Scan / Log", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        items((1..daysCount).toList()) { day ->
            val dateKey = "$selectedMonth-${day.toString().padStart(2, '0')}"
            val dayLogs = byDay[dateKey].orEmpty()
            val isFuture = dateKey > today

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Surface1,
                border = BorderStroke(1.dp, if (dayLogs.any { it.abnormalFlag }) DangerRed.copy(alpha = 0.55f) else BorderSubtle),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${day.toString().padStart(2, '0')}/${selectedMonth.substring(5)}/${selectedMonth.substring(0, 4)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (dateKey == today) GoldAccent else TextPrimary,
                        )
                        if (!isFuture) {
                            OutlinedButton(
                                onClick = { editingDialog = dateKey to null },
                                modifier = Modifier.height(36.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ghi ca", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                            }
                        }
                    }

                    if (dayLogs.isEmpty()) {
                        Text(
                            text = if (isFuture) "Ngày kế hoạch" else "Chưa ghi số liệu ca trực",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    } else {
                        dayLogs.forEach { log ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingDialog = dateKey to log },
                                shape = RoundedCornerShape(10.dp),
                                color = Surface2,
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${log.logTime.ifBlank { "--:--" }} · ${log.checkedBy.ifBlank { "Kỹ thuật viên" }}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldLight,
                                        )
                                        if (log.abnormalFlag) {
                                            StatusPill(text = "Bất thường", color = DangerRed)
                                        } else {
                                            StatusPill(text = "Đạt", color = EmeraldOk)
                                        }
                                    }
                                    val preview = activeForm.fields.take(4).mapNotNull { f ->
                                        val v = log.readings[f.key]
                                        if (v.isNullOrBlank()) null
                                        else {
                                            val disp = when (v) {
                                                AnomalyEvaluator.CHECK_OK -> "✓"
                                                AnomalyEvaluator.CHECK_NG -> "✗"
                                                else -> v
                                            }
                                            "${f.label.take(18)}: $disp ${f.unit}".trim()
                                        }
                                    }.joinToString("  •  ")
                                    if (preview.isNotBlank()) {
                                        Text(preview, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    if (log.abnormalFlag && log.abnormalSummary.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Warning, contentDescription = null, tint = DangerRed, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(log.abnormalSummary, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeDialog = editingDialog
    if (activeDialog != null) {
        OperationLogDialog(
            form = activeForm,
            initialDate = activeDialog.first,
            existingLog = activeDialog.second,
            defaultTechnician = defaultTechnician,
            visionState = visionState,
            onScanImages = { uris, sampleRes -> onScanImages(activeForm, uris, sampleRes) },
            onResetVision = onResetVision,
            onSave = { log ->
                onSaveLog(log)
                editingDialog = null
            },
            onDismiss = { editingDialog = null },
        )
    }
}
