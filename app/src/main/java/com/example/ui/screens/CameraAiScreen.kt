package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ai.DefectCategory
import com.example.data.ai.DefectClassificationResult
import com.example.data.ai.OfflineVisionDefectClassifier
import com.example.data.ai.VisionScannerService
import com.example.data.model.AppLanguage
import com.example.data.model.TechnicalAsset
import com.example.data.model.UiState
import com.example.data.model.WorkOrder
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
import kotlinx.coroutines.launch

@Composable
fun CameraAiScreen(
    language: AppLanguage,
    assetsState: UiState<List<TechnicalAsset>>,
    defaultTechnician: String,
    onCreateWorkOrder: (WorkOrder) -> Unit,
    onPostMessage: (String) -> Unit,
    visionScannerFactory: (android.content.Context) -> VisionScannerService = { VisionScannerService(it) },
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val isVi = language == AppLanguage.VI
    val assets = (assetsState as? UiState.Success)?.data.orEmpty()
    var selectedAsset by remember(assets) { mutableStateOf(assets.firstOrNull()) }

    val classifier = remember(context) { OfflineVisionDefectClassifier(context) }
    val visionService = remember(context, visionScannerFactory) { visionScannerFactory(context) }

    var latestResult by remember { mutableStateOf<DefectClassificationResult?>(null) }
    var cachedHistory by remember { mutableStateOf(classifier.loadCachedInspections()) }
    var isAnalyzing by remember { mutableStateOf(false) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isAnalyzing = true
            scope.launch {
                val res = visionService.inspectEquipmentDefect(imageUri = uri, useCloudGemini = true)
                res.onSuccess {
                    latestResult = it
                    cachedHistory = classifier.loadCachedInspections()
                }.onFailure {
                    onPostMessage(it.message ?: "Không thể phân tích ảnh")
                }
                isAnalyzing = false
            }
        }
    }

    val imageCapture = remember { ImageCapture.Builder().build() }
    val previewView = remember { PreviewView(context) }

    if (hasCameraPermission) {
        DisposableEffect(lifecycleOwner) {
            val future = ProcessCameraProvider.getInstance(context)
            val executor = ContextCompat.getMainExecutor(context)
            var provider: ProcessCameraProvider? = null
            future.addListener({
                try {
                    provider = future.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    provider?.unbindAll()
                    provider?.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture,
                    )
                } catch (_: Throwable) {
                    // Graceful when running on emulator without rear camera sensor
                }
            }, executor)
            onDispose {
                try {
                    provider?.unbindAll()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun analyzeBitmap(bmp: Bitmap) {
        isAnalyzing = true
        scope.launch {
            val res = visionService.inspectEquipmentDefect(bitmapOverride = bmp, useCloudGemini = false)
            res.onSuccess {
                latestResult = it
                cachedHistory = classifier.loadCachedInspections()
            }.onFailure {
                onPostMessage(it.message ?: "Lỗi AI Vision")
            }
            isAnalyzing = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("camera_ai_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isVi) "Camera AI Phát Hiện Bất Thường" else "Camera AI Defect Inspection",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = if (isVi) {
                        "Hoạt động Offline & Hybrid: nhận diện rò rỉ, ăn mòn, nứt vỡ và đề xuất phiếu bảo trì tức thì."
                    } else {
                        "Offline & Hybrid vision: classifies leaks, corrosion, cracks and suggests corrective work orders."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        if (assets.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(assets, key = { it.id }) { asset ->
                        FilterChip(
                            selected = selectedAsset?.id == asset.id,
                            onClick = { selectedAsset = asset },
                            label = { Text("${asset.assetCode} • ${asset.name.take(18)}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldMuted,
                                selectedLabelColor = GoldLight,
                            ),
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Surface1),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0F1A)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (hasCameraPermission) {
                            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.Sensors, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(36.dp))
                                Text(
                                    text = "Cần quyền Camera để quét trực tiếp hoặc chọn ảnh thiết bị",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                OutlinedButton(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                                    Text("Cấp quyền Camera")
                                }
                            }
                        }

                        Surface(
                            color = Surface1.copy(alpha = 0.86f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "OFFLINE TFLITE + HYBRID AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldOk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                if (!hasCameraPermission) {
                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                    return@Button
                                }
                                isAnalyzing = true
                                val executor = ContextCompat.getMainExecutor(context)
                                imageCapture.takePicture(
                                    executor,
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = image.toBitmap()
                                            image.close()
                                            analyzeBitmap(bmp)
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            isAnalyzing = false
                                            onPostMessage("Camera không khả dụng trên giả lập — hãy chọn ảnh hoặc mẫu kiểm thử.")
                                        }
                                    },
                                )
                            },
                            enabled = !isAnalyzing,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("camera_ai_capture_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = TextPrimary),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isAnalyzing) "Đang quét..." else "Chụp & Quét")
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = !isAnalyzing,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("camera_ai_pick_photo_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Chọn ảnh")
                        }
                    }

                    // Quick diagnostic test samples for offline verification
                    Text("Mẫu kiểm thử nhanh (Offline Classifier):", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { analyzeBitmap(buildSampleDefectBitmap(DefectCategory.CORROSION)) },
                                label = { Text("Mẫu Gỉ sét") },
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { analyzeBitmap(buildSampleDefectBitmap(DefectCategory.LEAK)) },
                                label = { Text("Mẫu Rò rỉ") },
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { analyzeBitmap(buildSampleDefectBitmap(DefectCategory.CRACK)) },
                                label = { Text("Mẫu Vết nứt") },
                            )
                        }
                    }
                }
            }
        }

        latestResult?.let { res ->
            item {
                val color = when (res.category) {
                    DefectCategory.OVERHEAT, DefectCategory.CRACK -> DangerRed
                    DefectCategory.LEAK, DefectCategory.CORROSION -> GoldAccent
                    DefectCategory.NORMAL -> EmeraldOk
                }
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("camera_ai_result_card"),
                    colors = CardDefaults.cardColors(containerColor = Surface1),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(res.category.labelVi, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            }
                            StatusPill(text = "${(res.confidence * 100).toInt()}%", color = color)
                        }
                        Text(res.findingsVi, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("Engine: ${res.engineMode} • ${res.timestamp}", style = MaterialTheme.typography.labelSmall, color = GoldLight)

                        if (res.recommendedChecklist.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Surface2)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text("Đề xuất khắc phục:", style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                                res.recommendedChecklist.forEach { step ->
                                    Text("• $step", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val wo = classifier.suggestWorkOrderTemplate(res, selectedAsset, defaultTechnician)
                                onCreateWorkOrder(wo)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("camera_ai_create_wo_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk, contentColor = ObsidianBg),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.BuildCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Tạo Phiếu Sửa Chữa Tự Động", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (cachedHistory.isNotEmpty()) {
            item {
                Text("Lịch sử quét lưu Offline (${cachedHistory.size})", style = MaterialTheme.typography.titleSmall, color = GoldAccent)
            }
            items(cachedHistory.take(5)) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Surface1),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.category.labelVi, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text(item.findingsVi, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                        }
                        Text("${(item.confidence * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = GoldLight)
                    }
                }
            }
        }
    }
}

private fun buildSampleDefectBitmap(category: DefectCategory): Bitmap {
    val w = 96
    val h = 96
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val baseColor = AndroidColor.rgb(145, 150, 158)
    for (y in 0 until h) {
        for (x in 0 until w) {
            val pixel = when (category) {
                DefectCategory.CORROSION -> {
                    val dx = x - 48
                    val dy = y - 48
                    if (dx * dx + dy * dy <= 34 * 34) AndroidColor.rgb(185, 88, 32) else baseColor
                }
                DefectCategory.LEAK -> {
                    val dx = x - 48
                    val dy = y - 48
                    if (dx * dx + dy * dy <= 34 * 34) AndroidColor.rgb(22, 26, 30) else baseColor
                }
                DefectCategory.CRACK -> {
                    if (x % 14 == 0 && y in 6..90) AndroidColor.rgb(10, 10, 10) else baseColor
                }
                else -> baseColor
            }
            bmp.setPixel(x, y, pixel)
        }
    }
    return bmp
}
