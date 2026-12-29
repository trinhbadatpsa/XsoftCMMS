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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.catalog.TechnicalCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.AssetStatus
import com.example.data.model.ScheduleUtils
import com.example.data.model.TechnicalAsset
import com.example.data.model.UiState
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderPriority
import com.example.data.model.WorkOrderType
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

@Composable
fun EquipmentScreen(
    language: AppLanguage,
    assetsState: UiState<List<TechnicalAsset>>,
    defaultTechnician: String,
    onSaveAsset: (TechnicalAsset) -> Unit,
    onCreateWorkOrder: (WorkOrder) -> Unit,
    onSeedCatalog: () -> Unit,
    onOpenArRepair: (String) -> Unit = {},
) {
    val isVi = language == AppLanguage.VI
    val assets = (assetsState as? UiState.Success)?.data.orEmpty()
    var query by remember { mutableStateOf("") }
    var selectedSysIdx by remember { mutableStateOf<Int?>(null) }
    var editingAsset by remember { mutableStateOf<TechnicalAsset?>(null) }

    val filtered = remember(assets, query, selectedSysIdx) {
        val q = query.trim().lowercase()
        assets.filter { a ->
            val sysOk = selectedSysIdx == null || a.systemIndex.toInt() == selectedSysIdx
            val qOk = q.isEmpty() || "${a.assetCode} ${a.name} ${a.displayCode} ${a.location} ${a.model} ${a.systemName}".lowercase().contains(q)
            sysOk && qOk
        }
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = GoldAccent) },
                    placeholder = { Text(if (isVi) "Tìm thiết bị, mã số, model…" else "Search equipment…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("equipment_search_input"),
                )
                Button(
                    onClick = {
                        val firstSys = TechnicalCatalog.systems.first()
                        editingAsset = TechnicalAsset(
                            assetCode = "${assets.size + 1}.1",
                            systemIndex = firstSys.index.toLong(),
                            systemName = firstSys.name,
                            cycleDays = 90L,
                        )
                    },
                    modifier = Modifier.height(54.dp).testTag("add_equipment_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Thêm thiết bị")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSysIdx == null,
                        onClick = { selectedSysIdx = null },
                        label = { Text("Tất cả (${assets.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldMuted,
                            selectedLabelColor = GoldLight,
                        ),
                    )
                }
                items(TechnicalCatalog.systems, key = { it.index }) { sys ->
                    val count = assets.count { it.systemIndex.toInt() == sys.index }
                    FilterChip(
                        selected = selectedSysIdx == sys.index,
                        onClick = { selectedSysIdx = if (selectedSysIdx == sys.index) null else sys.index },
                        label = { Text("${sys.index}. ${sys.shortName} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldMuted,
                            selectedLabelColor = GoldLight,
                        ),
                    )
                }
            }
        }

        if (assets.isEmpty() && assetsState is UiState.Success) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Surface2),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Danh mục thiết bị đang trống", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                        Text("Nạp nhanh 25 thiết bị đại diện cho 12 hệ thống kỹ thuật hoặc nhấn + để thêm mới.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Button(
                            onClick = onSeedCatalog,
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
                        ) {
                            Text("Nạp danh mục 12 hệ thống", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.id.ifBlank { it.assetCode } }) { asset ->
            val status = AssetStatus.fromRaw(asset.status)
            val statusColor = when (status) {
                AssetStatus.OPERATIONAL -> EmeraldOk
                AssetStatus.ATTENTION -> GoldAccent
                AssetStatus.FAULT -> DangerRed
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface1),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${asset.assetCode} · ${asset.displayCode.ifBlank { asset.systemName }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent,
                            )
                            Text(asset.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        StatusPill(
                            text = if (isVi) status.labelVi else status.labelEn,
                            color = statusColor,
                        )
                    }

                    Text(
                        text = "${asset.systemName} • ${asset.location.ifBlank { "Chưa cập nhật vị trí" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "Model: ${asset.model.ifBlank { "—" }} | Serial: ${asset.serial.ifBlank { "—" }} | Chu kỳ: ${asset.cycleDays} ngày",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "BT: ${asset.maintenanceCount} lần · SC: ${asset.repairCount} lần",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = if (asset.nextDueDate.isNotBlank()) "Hạn kế tiếp: ${asset.nextDueDate}" else "Chưa có mốc bảo trì",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (asset.nextDueDate.isNotBlank() && asset.nextDueDate <= ScheduleUtils.todayDateKey()) DangerRed else GoldLight,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onOpenArRepair(asset.id.ifBlank { asset.assetCode }) },
                                modifier = Modifier.testTag("equipment_ar_button_${asset.assetCode}"),
                            ) {
                                Icon(
                                    Icons.Filled.ViewInAr,
                                    contentDescription = if (isVi) "Hướng dẫn sửa chữa AR" else "AR Repair Guidance",
                                    tint = EmeraldOk,
                                )
                            }
                            IconButton(onClick = { editingAsset = asset }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Sửa thiết bị", tint = TextSecondary)
                            }
                            OutlinedButton(
                                onClick = {
                                    val wo = WorkOrder(
                                        assetId = asset.id,
                                        assetName = asset.name,
                                        systemName = asset.systemName,
                                        title = "Bảo trì định kỳ ${asset.name}",
                                        woType = WorkOrderType.PM.name,
                                        priority = WorkOrderPriority.MEDIUM.name,
                                        assigneeName = defaultTechnician,
                                        dueDate = ScheduleUtils.addDaysToDateKey(ScheduleUtils.todayDateKey(), 3),
                                        checklistItems = listOf(
                                            "Ngắt nguồn an toàn & treo biển cảnh báo",
                                            "Kiểm tra thông số điện, cách điện và dòng tải",
                                            "Vệ sinh cơ khí, kiểm tra rung ồn & rò rỉ",
                                            "Chạy thử không tải/có tải và nghiệm thu",
                                        ),
                                    )
                                    onCreateWorkOrder(wo)
                                },
                                modifier = Modifier.height(40.dp),
                            ) {
                                Icon(Icons.Filled.Build, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tạo phiếu BT", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    val target = editingAsset
    if (target != null) {
        EditAssetDialog(
            initial = target,
            onSave = { updated ->
                onSaveAsset(updated)
                editingAsset = null
            },
            onDismiss = { editingAsset = null },
        )
    }
}

@Composable
private fun EditAssetDialog(
    initial: TechnicalAsset,
    onSave: (TechnicalAsset) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf(initial.assetCode) }
    var name by remember { mutableStateOf(initial.name) }
    var displayCode by remember { mutableStateOf(initial.displayCode) }
    var sysIdx by remember { mutableLongStateOf(initial.systemIndex) }
    var location by remember { mutableStateOf(initial.location) }
    var model by remember { mutableStateOf(initial.model) }
    var serial by remember { mutableStateOf(initial.serial) }
    var cycleDaysText by remember { mutableStateOf(initial.cycleDays.toString()) }
    var status by remember { mutableStateOf(AssetStatus.fromRaw(initial.status)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Surface1,
            border = BorderStroke(1.dp, BorderSubtle),
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (initial.id.isBlank()) "Thêm thiết bị kỹ thuật" else "Cập nhật thiết bị",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldAccent,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.take(30) },
                        label = { Text("STT (vd 6.1)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.4f),
                    )
                    OutlinedTextField(
                        value = displayCode,
                        onValueChange = { displayCode = it.take(60) },
                        label = { Text("Mã hiệu (CH-01)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f),
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(120) },
                    label = { Text("Tên thiết bị *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Hệ thống kỹ thuật", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TechnicalCatalog.systems, key = { it.index }) { s ->
                        FilterChip(
                            selected = sysIdx.toInt() == s.index,
                            onClick = { sysIdx = s.index.toLong() },
                            label = { Text("${s.index}. ${s.shortName}") },
                        )
                    }
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it.take(100) },
                    label = { Text("Nơi lắp đặt") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it.take(100) },
                        label = { Text("Nhãn hiệu / Model") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = serial,
                        onValueChange = { serial = it.take(100) },
                        label = { Text("Số Serial") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = cycleDaysText,
                    onValueChange = { cycleDaysText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Chu kỳ bảo trì (ngày)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssetStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.labelVi) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Hủy", color = TextSecondary) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val sysName = TechnicalCatalog.systems.firstOrNull { it.index == sysIdx.toInt() }?.name ?: initial.systemName
                            val cycle = cycleDaysText.toLongOrNull()?.coerceIn(1L, 3650L) ?: 90L
                            onSave(
                                initial.copy(
                                    assetCode = code.trim(),
                                    displayCode = displayCode.trim(),
                                    name = name.trim(),
                                    systemIndex = sysIdx,
                                    systemName = sysName,
                                    location = location.trim(),
                                    model = model.trim(),
                                    serial = serial.trim(),
                                    cycleDays = cycle,
                                    status = status.name,
                                ),
                            )
                        },
                        enabled = code.isNotBlank() && name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                    ) {
                        Text("Lưu thiết bị")
                    }
                }
            }
        }
    }
}
