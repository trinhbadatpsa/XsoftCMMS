package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.Surface1
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class CrossAuditCriterionUi(
    val id: String,
    val criterion: String,
    val maxScore: Float,
    val actualScore: Float,
    val isCompliant: Boolean,
)

data class CrossAuditSessionUi(
    val id: String,
    val auditCode: String,
    val scopeLabel: String,
    val auditedDeptName: String,
    val status: String,
    val criteria: List<CrossAuditCriterionUi>,
)

@Composable
fun CrossAuditScreen(
    sessions: List<CrossAuditSessionUi>,
    onSaveCriterionScore: (sessionId: String, criterionId: String, score: Float, compliant: Boolean) -> Unit,
    onCompleteSession: (sessionId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Kiểm tra Chéo (Cross-Check L1 & L2)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )
        Text(
            text = "PGĐ Kỹ thuật (Level 1) & Kỹ sư trưởng (Level 2) đánh giá đơn vị chéo Ban",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(sessions, key = { it.id }) { session ->
                val maxTotal = session.criteria.sumOf { it.maxScore.toDouble() }.toFloat().coerceAtLeast(1f)
                val actualTotal = session.criteria.sumOf { it.actualScore.toDouble() }.toFloat()
                val pct = ((actualTotal / maxTotal) * 100f).toInt()

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Surface1,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FactCheck, contentDescription = "Phiên kiểm tra", tint = GoldAccent)
                                Text(
                                    text = " ${session.auditCode} (${session.scopeLabel})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldAccent,
                                )
                            }
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldOk,
                            )
                        }
                        Text(
                            text = "Ban được đánh giá: ${session.auditedDeptName} • ${session.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        session.criteria.forEach { item ->
                            var sliderVal by remember(item.id) { mutableFloatStateOf(item.actualScore) }
                            var compliant by remember(item.id) { mutableStateOf(item.isCompliant) }

                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = item.criterion,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = compliant,
                                        onCheckedChange = {
                                            compliant = it
                                            onSaveCriterionScore(session.id, item.id, sliderVal, it)
                                        },
                                    )
                                }
                                Slider(
                                    value = sliderVal,
                                    onValueChange = { sliderVal = it },
                                    onValueChangeFinished = {
                                        onSaveCriterionScore(session.id, item.id, sliderVal, compliant)
                                    },
                                    valueRange = 0f..item.maxScore,
                                )
                                Text(
                                    text = "Điểm: ${sliderVal.toInt()} / ${item.maxScore.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }

                        if (session.status != "COMPLETED") {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onCompleteSession(session.id) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Hoàn tất phiên đánh giá")
                            }
                        }
                    }
                }
            }
        }
    }
}
