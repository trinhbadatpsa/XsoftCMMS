package com.example.ui.ar

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.RepairStep
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Surface1
import com.example.ui.theme.Surface2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArRepairScreen(
    assetId: String,
    onBack: () -> Unit,
    vm: ArRepairViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by vm.uiState.collectAsStateWithLifecycle()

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
        vm.refreshAvailability()
    }

    LaunchedEffect(assetId) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("ar_repair_screen"),
    ) {
        when (val state = uiState) {
            ArUiState.Loading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = GoldAccent)
                    Text(
                        text = "Đang khởi tạo hướng dẫn AR…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            is ArUiState.Error -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Quay lại")
                        }
                        Button(
                            onClick = { vm.retry() },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
                        ) {
                            Text("Thử lại", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            is ArUiState.Ready -> {
                val activeStep = state.currentStep
                if (hasCameraPermission) {
                    ArCameraXPreview(
                        lifecycleOwner = lifecycleOwner,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0A0F1A)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(bottom = 260.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "Chưa có quyền Camera — đang dùng chế độ mô phỏng 2D",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            OutlinedButton(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Cấp quyền Camera")
                            }
                        }
                    }
                }

                if (activeStep != null) {
                    ProjectedAnchorOverlay(
                        step = activeStep,
                        arCoreAvailable = state.arCoreAvailable && hasCameraPermission,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Top Header (respects statusBarsPadding)
                Surface(
                    color = Surface1.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ViewInAr,
                                contentDescription = null,
                                tint = if (state.arCoreAvailable) EmeraldOk else GoldAccent,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (state.arCoreAvailable && hasCameraPermission) {
                                        "ARCore Sẵn sàng • Bước ${state.currentStepIndex + 1}/${state.steps.size}"
                                    } else {
                                        "CameraX 2D Fallback • Bước ${state.currentStepIndex + 1}/${state.steps.size}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.arCoreAvailable && hasCameraPermission) EmeraldOk else GoldLight,
                                )
                                Text(
                                    text = state.assetName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("ar_repair_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Đóng AR Repair",
                                tint = TextPrimary,
                            )
                        }
                    }
                }

                // Bottom Sheet Panel (respects navigationBarsPadding)
                Surface(
                    color = Surface1.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Drag indicator pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(40.dp)
                                .height(4.dp)
                                .background(BorderSubtle, CircleShape),
                        )

                        if (activeStep != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(color = Surface2, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "${activeStep.anchorType.labelVi} • ${activeStep.componentTag.ifBlank { "NEO" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                if (activeStep.torqueOrSpec.isNotBlank()) {
                                    Text(
                                        text = activeStep.torqueOrSpec,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldOk,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }

                            Text(
                                text = "Bước ${activeStep.order}: ${activeStep.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = activeStep.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )

                            if (activeStep.safetyWarningVi.isNotBlank()) {
                                Surface(
                                    color = BrandRed.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = GoldAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = activeStep.safetyWarningVi,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GoldLight,
                                        )
                                    }
                                }
                            }
                        }

                        if (!state.feedbackMessage.isNullOrBlank()) {
                            Text(
                                text = state.feedbackMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldOk,
                                modifier = Modifier.testTag("ar_repair_feedback"),
                            )
                        }

                        // Compact Step List
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 128.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            itemsIndexed(state.steps, key = { _, s -> s.id }) { idx, step ->
                                val selected = idx == state.currentStepIndex
                                Surface(
                                    color = if (selected) Surface2 else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (selected) BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { vm.selectStep(idx) }
                                        .testTag("ar_step_row_${step.order}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = if (step.completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (step.completed) EmeraldOk else TextSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${step.order}. ${step.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) TextPrimary else TextSecondary,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        // Actions Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    activeStep?.let { vm.completeStep(it.id) }
                                },
                                enabled = activeStep != null && !activeStep.completed && !state.isSavingStep,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ar_complete_step_button"),
                                border = BorderStroke(1.dp, EmeraldOk),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (activeStep?.completed == true) EmeraldOk else EmeraldOk,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (activeStep?.completed == true) "Đã xong" else "Hoàn tất",
                                    color = EmeraldOk,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Button(
                                onClick = {
                                    if (state.currentStepIndex < state.steps.lastIndex) {
                                        vm.nextStep()
                                    } else {
                                        onBack()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ar_repair_next_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldAccent,
                                    contentColor = ObsidianBg,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = if (state.currentStepIndex < state.steps.lastIndex) "Bước tiếp theo" else "Đóng AR",
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (state.currentStepIndex < state.steps.lastIndex) {
                                        Icons.AutoMirrored.Filled.ArrowForward
                                    } else {
                                        Icons.AutoMirrored.Filled.ArrowBack
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectedAnchorOverlay(
    step: RepairStep,
    arCoreAvailable: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "ar_anchor_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    Canvas(modifier = modifier) {
        val gridStep = 72f
        var gx = 0f
        while (gx < size.width) {
            drawLine(
                color = if (arCoreAvailable) Color(0x2810B981) else Color(0x2238BDF8),
                start = Offset(gx, 0f),
                end = Offset(gx, size.height),
                strokeWidth = 1f,
            )
            gx += gridStep
        }
        var gy = 0f
        while (gy < size.height) {
            drawLine(
                color = if (arCoreAvailable) Color(0x2810B981) else Color(0x2238BDF8),
                start = Offset(0f, gy),
                end = Offset(size.width, gy),
                strokeWidth = 1f,
            )
            gy += gridStep
        }

        // Project 3D markerOffset (Vec3) onto safe viewport region above the bottom sheet
        val normX = (0.5f + step.markerOffset.x * 0.45f).coerceIn(0.2f, 0.8f)
        val normY = (0.34f - step.markerOffset.y * 0.25f).coerceIn(0.18f, 0.46f)
        val cx = size.width * normX
        val cy = size.height * normY
        val boxSize = 148f * pulse
        val depth = 24f

        drawRect(
            color = if (arCoreAvailable) Color(0xFF10B981) else Color(0xFFF59E0B),
            topLeft = Offset(cx - boxSize / 2f, cy - boxSize / 2f),
            size = Size(boxSize, boxSize),
            style = Stroke(width = 3.5f),
        )
        drawRect(
            color = Color(0xAA38BDF8),
            topLeft = Offset(cx - boxSize / 2f + depth, cy - boxSize / 2f - depth),
            size = Size(boxSize, boxSize),
            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))),
        )
        listOf(
            Offset(cx - boxSize / 2f, cy - boxSize / 2f),
            Offset(cx + boxSize / 2f, cy - boxSize / 2f),
            Offset(cx - boxSize / 2f, cy + boxSize / 2f),
            Offset(cx + boxSize / 2f, cy + boxSize / 2f),
        ).forEach { corner ->
            drawLine(
                color = Color(0xCC38BDF8),
                start = corner,
                end = Offset(corner.x + depth, corner.y - depth),
                strokeWidth = 2f,
            )
        }
        drawCircle(
            color = Color(0xFF10B981),
            radius = 10f * pulse,
            center = Offset(cx, cy),
        )
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun ArCameraXPreview(
    lifecycleOwner: LifecycleOwner,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null
        providerFuture.addListener({
            try {
                provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                provider?.unbindAll()
                provider?.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                )
            } catch (_: Throwable) {
                // Gracefully keep 2D overlay visible on emulators / headless devices
            }
        }, executor)
        onDispose {
            runCatching { provider?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}
