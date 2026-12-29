package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AnomalyEvaluator
import com.example.data.model.OpField
import com.example.data.model.OpFieldKind
import com.example.data.model.OperationFormTemplate
import com.example.data.model.OperationLog
import com.example.data.model.ScheduleUtils
import com.example.ui.components.AnimatedLaserScanOverlay
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerSoft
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
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OperationLogDialog(
    form: OperationFormTemplate,
    initialDate: String,
    existingLog: OperationLog?,
    defaultTechnician: String,
    visionState: VisionScanUiState,
    onScanImages: (List<Uri>, Int?) -> Unit,
    onResetVision: () -> Unit,
    onSave: (OperationLog) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var logDate by remember { mutableStateOf(existingLog?.logDate ?: initialDate) }
    var logTime by remember { mutableStateOf(existingLog?.logTime?.ifBlank { ScheduleUtils.currentTimeKey() } ?: ScheduleUtils.currentTimeKey()) }
    var checkedBy by remember { mutableStateOf(existingLog?.checkedBy?.ifBlank { defaultTechnician } ?: defaultTechnician) }
    var note by remember { mutableStateOf(existingLog?.note.orEmpty()) }

    val readings = remember {
        mutableStateMapOf<String, String>().apply {
            existingLog?.readings?.let { putAll(it) }
        }
    }
    val manualEditedKeys = remember { mutableStateListOf<String>() }
    val aiPopulatedKeys = remember {
        mutableStateListOf<String>().apply {
            existingLog?.aiSuggestedKeys?.let { addAll(it) }
        }
    }
    var aiWarnings by remember { mutableStateOf<List<String>>(emptyList()) }
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(visionState) {
        if (visionState is VisionScanUiState.Ready) {
            for ((k, v) in visionState.result.readings) {
                if (!manualEditedKeys.contains(k)) {
                    readings[k] = v
                    if (!aiPopulatedKeys.contains(k)) aiPopulatedKeys.add(k)
                }
            }
            aiWarnings = visionState.result.warnings
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remaining = (4 - selectedUris.size).coerceAtLeast(0)
            selectedUris.addAll(uris.take(remaining))
            permissionNotice = null
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val captured = pendingCameraUri
        if (success && captured != null && selectedUris.size < 4) {
            selectedUris.add(captured)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionNotice = null
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            permissionNotice = "Quyền Camera bị từ chối. Bạn vẫn có thể chọn ảnh từ Thư viện hoặc thử ảnh HMI mẫu."
        }
    }

    val anomalies = AnomalyEvaluator.evaluate(form, readings)

    Dialog(
        onDismissRequest = {
            onResetVision()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 18.dp),
            shape = RoundedCornerShape(22.dp),
            color = Surface1,
            border = BorderStroke(1.dp, BorderSubtle),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Surface2)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(form.code, style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                        Text(form.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    IconButton(
                        onClick = {
                            onResetVision()
                            onDismiss()
                        },
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Đóng", tint = TextSecondary)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // AI Vision Scanner Panel
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Surface2),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("AI Vision Quét Đồng Hồ / HMI", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                }
                                StatusPill(text = "Gemini 3.8 Flash", color = GoldAccent)
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_ai_gauge_scan),
                                    contentDescription = stringResource(id = R.string.cd_ai_scanner_banner),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                                if (visionState is VisionScanUiState.Scanning) {
                                    AnimatedLaserScanOverlay(modifier = Modifier.fillMaxSize())
                                }
                            }

                            Text(
                                text = "Chụp tối đa 4 ảnh màn hình tủ điện, biến tần hoặc đồng hồ. Ô nền vàng là AI điền gợi ý để kỹ thuật viên kiểm tra lại.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )

                            if (!permissionNotice.isNullOrBlank()) {
                                Text(permissionNotice.orEmpty(), style = MaterialTheme.typography.bodySmall, color = GoldLight)
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            val uri = createTempCameraUri(context)
                                            pendingCameraUri = uri
                                            takePictureLauncher.launch(uri)
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_capture_camera_button"),
                                ) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chụp ảnh", color = TextPrimary)
                                }

                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_pick_gallery_button"),
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chọn ảnh", color = TextPrimary)
                                }

                                Button(
                                    onClick = {
                                        if (selectedUris.isNotEmpty()) {
                                            onScanImages(selectedUris.toList(), null)
                                        } else {
                                            onScanImages(emptyList(), R.drawable.img_ai_gauge_scan)
                                        }
                                    },
                                    enabled = visionState !is VisionScanUiState.Scanning,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_run_scan_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                                ) {
                                    if (visionState is VisionScanUiState.Scanning) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TextPrimary, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Đang đọc ảnh…")
                                    } else {
                                        Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (selectedUris.isNotEmpty()) "Quét AI (${selectedUris.size} ảnh)" else "Quét thử ảnh HMI",
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = selectedUris.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(selectedUris) { uri ->
                                        Box(modifier = Modifier.size(64.dp)) {
                                            AsyncImage(
                                                model = uri,
                                                contentDescription = "Ảnh đồng hồ cần quét",
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Crop,
                                            )
                                            Surface(
                                                onClick = { selectedUris.remove(uri) },
                                                shape = CircleShape,
                                                color = ObsidianBg.copy(alpha = 0.8f),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                                    .size(20.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Filled.Close, contentDescription = "Xóa ảnh", tint = TextPrimary, modifier = Modifier.size(12.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (visionState is VisionScanUiState.Error) {
                                Surface(color = DangerSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(visionState.message, color = DangerRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                }
                            }

                            if (aiWarnings.isNotEmpty()) {
                                Surface(color = GoldMuted, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        aiWarnings.forEach { w ->
                                            Text("• $w", color = GoldLight, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Metadata inputs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = logDate,
                            onValueChange = { logDate = it.take(10) },
                            label = { Text("Ngày (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )
                        OutlinedTextField(
                            value = logTime,
                            onValueChange = { logTime = it.take(5) },
                            label = { Text("Giờ") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )
                    }

                    OutlinedTextField(
                        value = checkedBy,
                        onValueChange = { checkedBy = it.take(80) },
                        label = { Text("Kỹ thuật viên kiểm tra") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Form fields
                    Text("Thông số vận hành (${form.fields.size} mục)", style = MaterialTheme.typography.titleSmall, color = GoldAccent)

                    form.fields.forEach { field ->
                        val isAi = aiPopulatedKeys.contains(field.key)
                        OpFieldRow(
                            field = field,
                            value = readings[field.key].orEmpty(),
                            isAiSuggested = isAi,
                            onValueChange = { nextVal ->
                                if (!manualEditedKeys.contains(field.key)) manualEditedKeys.add(field.key)
                                aiPopulatedKeys.remove(field.key)
                                readings[field.key] = nextVal
                            },
                        )
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(500) },
                        label = { Text("Ghi chú & Đề xuất kỹ thuật") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (anomalies.isNotEmpty()) {
                        Surface(
                            color = DangerSoft,
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Phát hiện ${anomalies.size} thông số bất thường", style = MaterialTheme.typography.titleSmall, color = DangerRed)
                                }
                                anomalies.forEach { a ->
                                    Text("• $a", style = MaterialTheme.typography.bodySmall, color = DangerRed)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Surface2)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            onResetVision()
                            onDismiss()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Hủy", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val summary = anomalies.joinToString("; ").take(300)
                            val log = OperationLog(
                                id = existingLog?.id.orEmpty(),
                                formId = form.id,
                                formCode = form.code,
                                formTitle = form.title,
                                systemName = form.systemName,
                                logDate = logDate,
                                logTime = logTime,
                                checkedBy = checkedBy,
                                readings = readings.toMap(),
                                aiSuggestedKeys = aiPopulatedKeys.toList(),
                                abnormalFlag = anomalies.isNotEmpty(),
                                abnormalSummary = summary,
                                note = note,
                            )
                            onResetVision()
                            onSave(log)
                        },
                        enabled = logDate.length == 10,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("save_operation_log_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lưu số liệu", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpFieldRow(
    field: OpField,
    value: String,
    isAiSuggested: Boolean,
    onValueChange: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isAiSuggested) GoldMuted else Surface2,
        border = BorderStroke(1.dp, if (isAiSuggested) GoldAccent else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (field.unit.isNotBlank() && field.kind == OpFieldKind.NUMBER) "${field.label} (${field.unit})" else field.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (isAiSuggested) {
                    StatusPill(text = "AI gợi ý", color = GoldAccent)
                }
            }

            when (field.kind) {
                OpFieldKind.CHECK -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(AnomalyEvaluator.CHECK_OK to "Đảm bảo (✓)", AnomalyEvaluator.CHECK_NG to "Không đạt (✗)").forEach { (code, label) ->
                            val selected = value == code
                            FilterChip(
                                selected = selected,
                                onClick = { onValueChange(if (selected) "" else code) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (code == AnomalyEvaluator.CHECK_OK) EmeraldOk.copy(alpha = 0.25f) else DangerSoft,
                                    selectedLabelColor = if (code == AnomalyEvaluator.CHECK_OK) EmeraldOk else DangerRed,
                                ),
                            )
                        }
                    }
                }
                OpFieldKind.CHOICE -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        field.options.forEach { opt ->
                            val selected = value == opt
                            val isFaultOpt = opt.equals("FAULT", true) || opt.equals("F", true)
                            FilterChip(
                                selected = selected,
                                onClick = { onValueChange(if (selected) "" else opt) },
                                label = { Text(opt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (isFaultOpt) DangerSoft else GoldMuted,
                                    selectedLabelColor = if (isFaultOpt) DangerRed else GoldLight,
                                ),
                            )
                        }
                    }
                }
                OpFieldKind.NUMBER, OpFieldKind.TEXT -> {
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        placeholder = {
                            val hint = when {
                                field.minNormal != null && field.maxNormal != null -> "Ngưỡng chuẩn: ${field.minNormal} - ${field.maxNormal} ${field.unit}"
                                else -> "Nhập thông số"
                            }
                            Text(hint, style = MaterialTheme.typography.bodySmall)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (field.kind == OpFieldKind.NUMBER) KeyboardType.Decimal else KeyboardType.Text,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
