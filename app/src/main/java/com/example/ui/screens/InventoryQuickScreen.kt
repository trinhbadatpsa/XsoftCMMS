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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.Surface1
import com.example.ui.theme.Surface2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class SparePartStockUiItem(
    val warehouseId: String,
    val warehouseName: String,
    val sparePartId: String,
    val partCode: String,
    val partName: String,
    val unit: String,
    val currentStock: Double,
    val minStock: Double,
)

@Composable
fun InventoryQuickScreen(
    stocks: List<SparePartStockUiItem>,
    onAdjustStock: (item: SparePartStockUiItem, isImport: Boolean, quantity: Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeItem by remember { mutableStateOf<Pair<SparePartStockUiItem, Boolean>?>(null) }
    var quantityInput by remember { mutableStateOf("1") }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Kho Vật tư & Phụ tùng (FOR UPDATE)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )
        Text(
            text = "Tự động cảnh báo dưới tồn tối thiểu & khóa giao dịch chống âm kho",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(stocks, key = { "${it.warehouseId}_${it.sparePartId}" }) { item ->
                val isLow = item.currentStock < item.minStock
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Surface1,
                    border = BorderStroke(1.dp, if (isLow) DangerRed else BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${item.partCode} • ${item.warehouseName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                            if (isLow) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = "Dưới tồn tối thiểu", tint = DangerRed)
                                    Text(" Dưới Min", color = DangerRed, style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Icon(Icons.Default.Inventory, contentDescription = "Đủ tồn kho", tint = EmeraldOk)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.partName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Tồn hiện tại: ${item.currentStock} ${item.unit} (Tối thiểu: ${item.minStock})",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLow) DangerRed else TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { activeItem = item to true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                                modifier = Modifier.weight(1f),
                            ) { Text("Nhập kho") }
                            OutlinedButton(
                                onClick = { activeItem = item to false },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandRed),
                                modifier = Modifier.weight(1f),
                            ) { Text("Xuất kho") }
                        }
                    }
                }
            }
        }
    }

    activeItem?.let { (item, isImport) ->
        val qty = quantityInput.toDoubleOrNull() ?: 0.0
        val exceedsStock = !isImport && qty > item.currentStock
        AlertDialog(
            onDismissRequest = { activeItem = null },
            containerColor = Surface2,
            title = { Text("${if (isImport) "Nhập" else "Xuất"} ${item.partCode}", color = TextPrimary) },
            text = {
                Column {
                    OutlinedTextField(
                        value = quantityInput,
                        onValueChange = { quantityInput = it },
                        label = { Text("Số lượng (${item.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (exceedsStock) {
                        Text(
                            text = "Vượt quá tồn kho hiện tại (${item.currentStock} ${item.unit})",
                            color = DangerRed,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = qty > 0.0 && !exceedsStock,
                    onClick = {
                        onAdjustStock(item, isImport, qty)
                        activeItem = null
                    },
                ) { Text("Thực hiện") }
            },
            dismissButton = {
                TextButton(onClick = { activeItem = null }) { Text("Hủy") }
            },
        )
    }
}
