package com.example.ui.forms

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.Surface2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class DynamicFieldType {
    TEXT,
    NUMBER,
    TEXTAREA,
    SELECT,
    RADIO,
    CHECKBOX,
    MULTI_SELECT,
    DATE,
    IMAGE,
    SIGNATURE,
    RATING,
}

data class DynamicFieldSpec(
    val key: String,
    val label: String,
    val type: DynamicFieldType,
    val required: Boolean = false,
    val options: List<String> = emptyList(),
    val placeholder: String = "",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DynamicFieldRenderer(
    spec: DynamicFieldSpec,
    value: Any?,
    onValueChange: (Any?) -> Unit,
    onRequestPhotoCapture: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        when (spec.type) {
            DynamicFieldType.TEXT, DynamicFieldType.DATE -> {
                OutlinedTextField(
                    value = (value as? String).orEmpty(),
                    onValueChange = onValueChange,
                    label = { Text(if (spec.required) "${spec.label} *" else spec.label) },
                    placeholder = {
                        Text(if (spec.type == DynamicFieldType.DATE) "YYYY-MM-DD" else spec.placeholder)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("field_${spec.key}"),
                )
            }

            DynamicFieldType.NUMBER -> {
                OutlinedTextField(
                    value = value?.toString().orEmpty(),
                    onValueChange = { raw ->
                        if (raw.isEmpty() || raw.matches(Regex("^-?\\d*\\.?\\d*$"))) {
                            onValueChange(raw)
                        }
                    },
                    label = { Text(if (spec.required) "${spec.label} *" else spec.label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("field_${spec.key}"),
                )
            }

            DynamicFieldType.TEXTAREA -> {
                OutlinedTextField(
                    value = (value as? String).orEmpty(),
                    onValueChange = onValueChange,
                    label = { Text(if (spec.required) "${spec.label} *" else spec.label) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("field_${spec.key}"),
                )
            }

            DynamicFieldType.SELECT -> {
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                ) {
                    OutlinedTextField(
                        value = (value as? String).orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(spec.label) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth().testTag("field_${spec.key}"),
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        spec.options.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt) },
                                onClick = {
                                    onValueChange(opt)
                                    expanded = false
                                },
                            )
                        }
                    }
                }
            }

            DynamicFieldType.RADIO -> {
                Text(spec.label, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                val choices = spec.options.ifEmpty { listOf("Đạt", "Không đạt") }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    choices.forEach { opt ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onValueChange(opt) },
                        ) {
                            RadioButton(selected = value == opt, onClick = { onValueChange(opt) })
                            Text(opt, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }

            DynamicFieldType.CHECKBOX -> {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Surface2,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth().clickable {
                        val current = (value as? Boolean) ?: false
                        onValueChange(!current)
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Checkbox(
                            checked = (value as? Boolean) ?: false,
                            onCheckedChange = onValueChange,
                        )
                        Text(spec.label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }

            DynamicFieldType.MULTI_SELECT -> {
                Text(spec.label, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                val selected = (value as? Set<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    spec.options.forEach { opt ->
                        val isChosen = opt in selected
                        FilterChip(
                            selected = isChosen,
                            onClick = {
                                val updated = if (isChosen) selected - opt else selected + opt
                                onValueChange(updated)
                            },
                            label = { Text(opt) },
                        )
                    }
                }
            }

            DynamicFieldType.IMAGE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(spec.label, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Button(onClick = { onRequestPhotoCapture(spec.key) }) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Chụp ảnh hiện trường")
                        Text(" Chụp ảnh")
                    }
                }
            }

            DynamicFieldType.SIGNATURE -> {
                SignaturePadCanvas(
                    label = spec.label,
                    onSignatureChanged = onValueChange,
                )
            }

            DynamicFieldType.RATING -> {
                val score = (value as? Int) ?: 0
                Text("${spec.label}: $score/5", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row {
                    (1..5).forEach { star ->
                        IconButton(onClick = { onValueChange(star) }) {
                            Icon(
                                imageVector = if (star <= score) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Đánh giá $star sao",
                                tint = GoldAccent,
                            )
                        }
                    }
                }
            }
        }
    }
}
