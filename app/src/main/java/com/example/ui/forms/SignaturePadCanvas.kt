package com.example.ui.forms

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.Surface1
import com.example.ui.theme.TextSecondary
import java.io.ByteArrayOutputStream

data class SignatureStroke(val points: List<Offset>)

@Composable
fun SignaturePadCanvas(
    label: String,
    modifier: Modifier = Modifier,
    onSignatureChanged: (ByteArray?) -> Unit,
) {
    val strokes = remember { mutableStateListOf<SignatureStroke>() }
    val currentPoints = remember { mutableStateListOf<Offset>() }

    fun exportCurrentPng(): ByteArray? {
        if (strokes.isEmpty()) return null
        val width = 800
        val height = 320
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = AndroidPaint().apply {
            color = android.graphics.Color.BLACK
            strokeWidth = 6f
            style = AndroidPaint.Style.STROKE
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
            isAntiAlias = true
        }
        strokes.forEach { stroke ->
            if (stroke.points.size >= 2) {
                val path = AndroidPath()
                path.moveTo(stroke.points.first().x, stroke.points.first().y)
                stroke.points.drop(1).forEach { pt -> path.lineTo(pt.x, pt.y) }
                canvas.drawPath(path, paint)
            }
        }
        return ByteArrayOutputStream().use { baos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, baos)
            baos.toByteArray()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("signature_canvas")
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentPoints.clear()
                                    currentPoints.add(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentPoints.add(change.position)
                                },
                                onDragEnd = {
                                    if (currentPoints.isNotEmpty()) {
                                        strokes.add(SignatureStroke(currentPoints.toList()))
                                        currentPoints.clear()
                                        onSignatureChanged(exportCurrentPng())
                                    }
                                },
                            )
                        },
                ) {
                    val drawStroke = { pts: List<Offset> ->
                        if (pts.size >= 2) {
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(
                                path = path,
                                color = Color.Black,
                                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }
                    strokes.forEach { drawStroke(it.points) }
                    if (currentPoints.size >= 2) drawStroke(currentPoints)
                }

                if (strokes.isEmpty() && currentPoints.isEmpty()) {
                    Text(
                        text = "Ký trực tiếp tại đây",
                        style = MaterialTheme.typography.bodySmall,
                        color = Surface1.copy(alpha = 0.45f),
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (strokes.isNotEmpty()) {
                        strokes.removeAt(strokes.lastIndex)
                        onSignatureChanged(exportCurrentPng())
                    }
                },
                enabled = strokes.isNotEmpty(),
                modifier = Modifier.padding(end = 4.dp),
            ) {
                Icon(Icons.Outlined.Undo, contentDescription = "Hoàn tác nét ký")
                Text(" Hoàn tác")
            }
            OutlinedButton(
                onClick = {
                    strokes.clear()
                    currentPoints.clear()
                    onSignatureChanged(null)
                },
                enabled = strokes.isNotEmpty(),
            ) {
                Icon(Icons.Outlined.Clear, contentDescription = "Xóa chữ ký")
                Text(" Xóa chữ ký")
            }
        }
    }
}
