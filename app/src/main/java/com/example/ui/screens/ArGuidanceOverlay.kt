package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ar.ArGuidanceEngine
import com.example.data.model.WorkOrder
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Surface1
import com.example.ui.theme.Surface2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ArGuidanceOverlay(
    workOrder: WorkOrder,
    onToggleChecklistItem: (WorkOrder, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var session by remember(workOrder.id) {
        mutableStateOf(ArGuidanceEngine.startSession(context, workOrder))
    }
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

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val step = session.currentStep
    val infiniteTransition = rememberInfiniteTransition(label = "ar_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .testTag("ar_guidance_overlay"),
        ) {
            if (hasCameraPermission) {
                CameraPreviewBackground(
                    lifecycleOwner = lifecycleOwner,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Dark industrial reticle background when camera unavailable
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0A0F1A)),
                )
            }

            // 3D Wireframe AR Target Canvas Overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridStep = 72f
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = Color(0x2238BDF8),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f,
                    )
                    x += gridStep
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color(0x2238BDF8),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                    )
                    y += gridStep
                }

                val cx = size.width * step.anchorXFraction
                val cy = size.height * step.anchorYFraction
                val boxSize = 150f * pulse
                val depthOffset = 26f

                // Front 3D bounding face
                drawRect(
                    color = Color(0xFFF59E0B),
                    topLeft = Offset(cx - boxSize / 2f, cy - boxSize / 2f),
                    size = Size(boxSize, boxSize),
                    style = Stroke(width = 3.5f),
                )
                // Back 3D wireframe face (perspective projection)
                drawRect(
                    color = Color(0xAA38BDF8),
                    topLeft = Offset(cx - boxSize / 2f + depthOffset, cy - boxSize / 2f - depthOffset),
                    size = Size(boxSize, boxSize),
                    style = Stroke(
                        width = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                    ),
                )
                // Connect corners to convey 3D assembly anchor
                val corners = listOf(
                    Offset(cx - boxSize / 2f, cy - boxSize / 2f),
                    Offset(cx + boxSize / 2f, cy - boxSize / 2f),
                    Offset(cx - boxSize / 2f, cy + boxSize / 2f),
                    Offset(cx + boxSize / 2f, cy + boxSize / 2f),
                )
                corners.forEach { corner ->
                    drawLine(
                        color = Color(0xCC38BDF8),
                        start = corner,
                        end = Offset(corner.x + depthOffset, corner.y - depthOffset),
                        strokeWidth = 2f,
                    )
                }

                drawCircle(
                    color = Color(0xFF10B981),
                    radius = 12f * pulse,
                    center = Offset(cx, cy),
                )
            }

            // Top AR Header Bar
            Surface(
                color = Surface1.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.ViewInAr, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${session.trackingMode.labelVi} • Bước ${step.stepNumber}/${session.steps.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldLight,
                            )
                            Text(
                                text = workOrder.assetName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("ar_close_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Đóng AR", tint = TextPrimary)
                    }
                }
            }

            // Bottom Step Instruction Card
            Surface(
                color = Surface1.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = Surface2,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "NEO 3D: ${step.componentTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        if (step.torqueOrSpec.isNotBlank()) {
                            Text(
                                text = step.torqueOrSpec,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldOk,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Text(
                        text = "Bước ${step.stepNumber}: ${step.titleVi}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )

                    Text(
                        text = step.instructionVi,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )

                    if (step.safetyWarningVi.isNotBlank()) {
                        Surface(
                            color = BrandRed.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = step.safetyWarningVi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldLight,
                                )
                            }
                        }
                    }

                    val linked = step.linkedChecklistItem
                    if (linked != null) {
                        val isDone = workOrder.completedChecklistItems.contains(linked)
                        Button(
                            onClick = { onToggleChecklistItem(workOrder, linked) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDone) Surface2 else EmeraldOk,
                                contentColor = if (isDone) EmeraldOk else ObsidianBg,
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isDone) "Đã hoàn thành bước này" else "Xác nhận xong bước checklist",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { session = session.previousStep() },
                            enabled = !session.isFirstStep,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bước trước")
                        }
                        Button(
                            onClick = {
                                if (session.isLastStep) onDismiss()
                                else session = session.nextStep()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ar_next_step_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ObsidianBg),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(if (session.isLastStep) "Hoàn tất AR" else "Bước tiếp", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPreviewBackground(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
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
                provider?.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
            } catch (_: Throwable) {
                // Emulator or device without rear camera hardware gracefully keeps wireframe grid visible
            }
        }, executor)
        onDispose {
            try {
                provider?.unbindAll()
            } catch (_: Throwable) {
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}
