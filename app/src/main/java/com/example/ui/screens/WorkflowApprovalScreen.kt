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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.rbac.AdminModule
import com.example.core.rbac.AdminRbacPolicy
import com.example.core.rbac.AdminRole
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.Surface1
import com.example.ui.theme.Surface2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

data class WorkflowApprovalUiItem(
    val id: String,
    val requestCode: String,
    val title: String,
    val departmentName: String,
    val status: String,
    val currentStepOrder: Int,
    val creatorName: String,
)

@Composable
fun WorkflowApprovalScreen(
    requests: List<WorkflowApprovalUiItem>,
    onDecision: (requestId: String, decision: String, comment: String) -> Unit,
    modifier: Modifier = Modifier,
    roleMode: String = "AUTO",
    adminRole: AdminRole? = AdminRole.ADMIN,
    requiredModule: AdminModule = AdminModule.ORDERS,
) {
    var pendingAction by remember { mutableStateOf<Pair<WorkflowApprovalUiItem, String>?>(null) }
    var commentText by remember { mutableStateOf("") }
    val canMutate = remember(roleMode, adminRole, requiredModule) {
        AdminRbacPolicy.canPerform(roleMode, adminRole, requiredModule)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Text(
            text = "Phê duyệt 4 cấp & Quy trình Nội bộ",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )
        Text(
            text = "Kỹ sư trưởng (L1) → Giám đốc Ban (L2) → Phòng QL (L3) → PGĐ Kỹ thuật (L4)",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (canMutate) EmeraldOk.copy(alpha = 0.14f) else DangerRed.copy(alpha = 0.14f),
            modifier = Modifier.testTag("workflow_rbac_gate_badge"),
        ) {
            Text(
                text = if (canMutate) {
                    "RBAC UX: ${adminRole?.name ?: "NONE"} • ${requiredModule.name} (Được phép)"
                } else {
                    "RBAC UX: ${adminRole?.name ?: "NONE"} • ${requiredModule.name} (Bị khóa)"
                },
                color = if (canMutate) EmeraldOk else DangerRed,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(requests, key = { it.id }) { item ->
                val statusColor = when (item.status) {
                    "APPROVED" -> EmeraldOk
                    "IN_REVIEW" -> GoldAccent
                    "RETURNED" -> WarningAmber
                    else -> DangerRed
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Surface1,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth().testTag("workflow_card_${item.requestCode}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${item.requestCode} • Bước ${item.currentStepOrder}/4",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = statusColor.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = item.status,
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Đơn vị: ${item.departmentName} • Người tạo: ${item.creatorName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        if (item.status == "IN_REVIEW") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { pendingAction = item to "APPROVE" },
                                    enabled = canMutate,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                                    modifier = Modifier.weight(1f).testTag("workflow_approve_btn"),
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Phê duyệt")
                                    Text(" Duyệt")
                                }
                                OutlinedButton(
                                    onClick = { pendingAction = item to "RETURN" },
                                    enabled = canMutate,
                                    modifier = Modifier.weight(1f).testTag("workflow_return_btn"),
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = "Trả lại")
                                    Text(" Trả lại")
                                }
                                OutlinedButton(
                                    onClick = { pendingAction = item to "REJECT" },
                                    enabled = canMutate,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandRed),
                                    modifier = Modifier.weight(1f).testTag("workflow_reject_btn"),
                                ) {
                                    Icon(Icons.Outlined.Cancel, contentDescription = "Từ chối")
                                    Text(" Từ chối")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingAction?.let { (item, decision) ->
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            containerColor = Surface2,
            title = { Text("Xác nhận $decision — ${item.requestCode}", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    label = { Text("Ý kiến phê duyệt / lý do") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDecision(item.id, decision, commentText)
                    commentText = ""
                    pendingAction = null
                }) {
                    Text("Xác nhận")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) { Text("Đóng") }
            },
        )
    }
}
