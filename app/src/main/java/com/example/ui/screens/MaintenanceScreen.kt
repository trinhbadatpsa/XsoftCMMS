package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.catalog.TechnicalCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.ScheduleUtils
import com.example.data.model.TechnicalAsset
import com.example.data.model.UiState
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderPriority
import com.example.data.model.WorkOrderStatus
import com.example.data.model.WorkOrderType
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldMuted
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Surface1
import com.example.ui.theme.Surface2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MaintenanceScreen(
    language: AppLanguage,
    workOrdersState: UiState<List<WorkOrder>>,
    assetsState: UiState<List<TechnicalAsset>>,
    defaultTechnician: String,
    onCreateWorkOrder: (WorkOrder) -> Unit,
    onToggleChecklistItem: (WorkOrder, String) -> Unit,
    onCompleteWorkOrder: (WorkOrder, TechnicalAsset?) -> Unit,
) {
    val isVi = language == AppLanguage.VI
    val workOrders = (workOrdersState as? UiState.Success)?.data.orEmpty()
    val assets = (assetsState as? UiState.Success)?.data.orEmpty()
    var statusFilter by remember { mutableStateOf<WorkOrderStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var activeArWorkOrder by remember { mutableStateOf<WorkOrder?>(null) }

    val filtered = remember(workOrders, statusFilter) {
        if (statusFilter == null) workOrders
        else workOrders.filter { it.status == statusFilter?.name }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isVi) "Phiếu công việc & Checklist" else "Work Orders & Checklists",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = if (isVi) "Nghiệm thu tự động cập nhật chu kỳ bảo trì thiết bị." else "Acceptance updates asset maintenance schedule.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("create_work_order_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isVi) "Tạo phiếu" else "New WO")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Tất cả (${workOrders.size})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldMuted, selectedLabelColor = GoldLight),
                    )
                }
                items(WorkOrderStatus.entries) { st ->
                    val count = workOrders.count { it.status == st.name }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text("${if (isVi) st.labelVi else st.labelEn} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldMuted, selectedLabelColor = GoldLight),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Surface1),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Chưa có phiếu công việc", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                        Text("Bấm 'Tạo phiếu' ở góc trên hoặc tạo phiếu trực tiếp từ danh mục thiết bị.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { wo ->
            val st = WorkOrderStatus.fromRaw(wo.status)
            val prio = WorkOrderPriority.fromRaw(wo.priority)
            val isTerminal = st == WorkOrderStatus.COMPLETED || st == WorkOrderStatus.CANCELLED
            val stColor = when (st) {
                WorkOrderStatus.OPEN -> InfoBlue
                WorkOrderStatus.IN_PROGRESS -> GoldAccent
                WorkOrderStatus.COMPLETED -> EmeraldOk
                WorkOrderStatus.CANCELLED -> DangerRed
            }
            val totalSteps = maxOf(1, wo.checklistItems.size)
            val doneSteps = wo.completedChecklistItems.size.coerceAtMost(totalSteps)
            val progress = doneSteps.toFloat() / totalSteps.toFloat()

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface1),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${wo.woType} · ${prio.labelVi}", style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                        StatusPill(text = if (isVi) st.labelVi else st.labelEn, color = stColor)
                    }
                    Text(wo.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "${wo.assetName} • ${wo.systemName} • Hạn: ${wo.dueDate.ifBlank { "Chưa đặt" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )

                    if (wo.checklistItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Checklist nghiệm thu", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text("$doneSteps / ${wo.checklistItems.size}", style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (isTerminal) EmeraldOk else GoldAccent,
                                trackColor = Surface2,
                            )
                            wo.checklistItems.forEach { step ->
                                val checked = wo.completedChecklistItems.contains(step)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isTerminal) { onToggleChecklistItem(wo, step) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = if (isTerminal) null else { _ -> onToggleChecklistItem(wo, step) },
                                        colors = CheckboxDefaults.colors(checkedColor = EmeraldOk, checkmarkColor = ObsidianBg),
                                    )
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (checked) EmeraldOk else TextPrimary,
                                    )
                                }
                            }
                        }
                    }

                    if (!isTerminal) {
                        val linkedAsset = assets.firstOrNull { it.id == wo.assetId }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { activeArWorkOrder = wo },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ar_guidance_button_${wo.id}"),
                                border = BorderStroke(1.dp, GoldAccent),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Filled.ViewInAr, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AR Hướng dẫn", color = GoldAccent, fontWeight = FontWeight.SemiBold)
                            }

                            Button(
                                onClick = { onCompleteWorkOrder(wo, linkedAsset) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Nghiệm thu", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đã nghiệm thu hoàn thành", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateWorkOrderDialog(
            assets = assets,
            defaultTechnician = defaultTechnician,
            onCreate = { wo ->
                onCreateWorkOrder(wo)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    activeArWorkOrder?.let { targetWo ->
        val freshWo = workOrders.firstOrNull { it.id == targetWo.id } ?: targetWo
        ArGuidanceOverlay(
            workOrder = freshWo,
            onToggleChecklistItem = onToggleChecklistItem,
            onDismiss = { activeArWorkOrder = null },
        )
    }
}

@Composable
private fun CreateWorkOrderDialog(
    assets: List<TechnicalAsset>,
    defaultTechnician: String,
    onCreate: (WorkOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedAsset by remember { mutableStateOf(assets.firstOrNull()) }
    var title by remember { mutableStateOf(selectedAsset?.let { "Bảo trì định kỳ ${it.name}" } ?: "Kiểm tra & bảo trì hệ thống kỹ thuật") }
    var woType by remember { mutableStateOf(WorkOrderType.PM) }
    var priority by remember { mutableStateOf(WorkOrderPriority.HIGH) }
    var assignee by remember { mutableStateOf(defaultTechnician) }
    var dueDate by remember { mutableStateOf(ScheduleUtils.addDaysToDateKey(ScheduleUtils.todayDateKey(), 3)) }
    var note by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = Surface1, border = BorderStroke(1.dp, BorderSubtle)) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Tạo phiếu bảo trì / sửa chữa", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                if (assets.isNotEmpty()) {
                    Text("Chọn thiết bị", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(assets, key = { it.id }) { a ->
                            FilterChip(
                                selected = selectedAsset?.id == a.id,
                                onClick = {
                                    selectedAsset = a
                                    title = "${if (woType == WorkOrderType.CM) "Sửa chữa" else "Bảo trì"} ${a.name}"
                                },
                                label = { Text("${a.assetCode} ${a.name.take(20)}") },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(140) },
                    label = { Text("Tiêu đề công việc *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorkOrderType.entries.forEach { t ->
                        FilterChip(selected = woType == t, onClick = { woType = t }, label = { Text(t.name) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WorkOrderPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.labelVi) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = assignee,
                        onValueChange = { assignee = it.take(80) },
                        label = { Text("Người thực hiện") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it.take(10) },
                        label = { Text("Hạn (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(500) },
                    label = { Text("Mô tả kỹ thuật") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Hủy", color = TextSecondary) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val asset = selectedAsset
                            onCreate(
                                WorkOrder(
                                    assetId = asset?.id.orEmpty(),
                                    assetName = asset?.name ?: "Hệ thống kỹ thuật",
                                    systemName = asset?.systemName ?: TechnicalCatalog.systems.first().name,
                                    title = title.trim(),
                                    woType = woType.name,
                                    priority = priority.name,
                                    assigneeName = assignee.trim(),
                                    dueDate = dueDate.trim(),
                                    checklistItems = listOf(
                                        "Khảo sát & cô lập an toàn thiết bị",
                                        "Kiểm tra thông số điện, cơ khí và cảm biến",
                                        "Thực hiện bảo trì / thay thế vật tư",
                                        "Vận hành thử & ký nghiệm thu",
                                    ),
                                    note = note.trim(),
                                ),
                            )
                        },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                    ) {
                        Text("Tạo phiếu")
                    }
                }
            }
        }
    }
}
