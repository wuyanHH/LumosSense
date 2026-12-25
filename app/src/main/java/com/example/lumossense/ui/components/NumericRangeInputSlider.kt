package com.example.lumossense.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import java.util.Locale

/**
 * 双触点范围调节滑块 (支持点击数字胶囊弹窗精确键盘键入)
 *
 * 优化亮点：
 * 1. 使用 `weight(1f)` 居中自适应排布左右两个数值胶囊，窄屏与大字体下绝不溢出边界；
 * 2. 增加 [minGap] 与 ViewModel 区间约束完全一致；
 * 3. 数字格式化统一指定 [Locale.US]，避免欧系区域逗号小数点导致 `toFloatOrNull()` 解析失败。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NumericRangeInputSlider(
    minValue: Float,
    maxValue: Float,
    onRangeChange: (Float, Float) -> Unit,
    totalRange: ClosedFloatingPointRange<Float>,
    label: String,
    unit: String = "",
    minLabel: String = "起点",
    maxLabel: String = "终点",
    minGap: Float = 1f,
    accentColor: Color = NeonGold,
    modifier: Modifier = Modifier
) {
    var activeInputType by remember { mutableStateOf<InputType?>(null) }
    var inputString by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 自适应并排双数值胶囊
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RangeValueChip(
                prefix = "$minLabel: ",
                value = minValue,
                unit = unit,
                valueColor = accentColor,
                borderColor = accentColor.copy(alpha = 0.55f),
                onClick = {
                    inputString = formatNumericInput(minValue)
                    activeInputType = InputType.MIN
                },
                modifier = Modifier.weight(1f)
            )

            Text(text = "~", fontSize = 12.sp, color = TextMuted)

            RangeValueChip(
                prefix = "$maxLabel: ",
                value = maxValue,
                unit = unit,
                valueColor = TextPrimary,
                borderColor = TextMuted.copy(alpha = 0.45f),
                onClick = {
                    inputString = formatNumericInput(maxValue)
                    activeInputType = InputType.MAX
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        RangeSlider(
            value = minValue.coerceIn(totalRange.start, totalRange.endInclusive)..maxValue.coerceIn(totalRange.start, totalRange.endInclusive),
            onValueChange = { range ->
                val start = range.start
                val end = range.endInclusive
                if (end - start >= minGap) {
                    onRangeChange(start, end)
                } else {
                    val safeEnd = (start + minGap).coerceAtMost(totalRange.endInclusive)
                    val safeStart = (safeEnd - minGap).coerceAtLeast(totalRange.start)
                    onRangeChange(safeStart, safeEnd)
                }
            },
            valueRange = totalRange,
            colors = SliderDefaults.colors(
                activeTrackColor = accentColor,
                inactiveTrackColor = DarkSurfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }

    activeInputType?.let { type ->
        val dialogTitle = if (type == InputType.MIN) "输入$minLabel ($label)" else "输入$maxLabel ($label)"
        AlertDialog(
            onDismissRequest = { activeInputType = null },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = dialogTitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "可选区间范围: ${totalRange.start.toInt()} ~ ${totalRange.endInclusive.toInt()} $unit (最小间距 ${minGap.toInt()})",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inputString,
                        onValueChange = { inputString = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = DarkSurfaceVariant,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = inputString.replace(',', '.').toFloatOrNull()
                        if (parsed != null) {
                            if (type == InputType.MIN) {
                                val newMin = parsed.coerceIn(totalRange.start, (maxValue - minGap).coerceAtLeast(totalRange.start))
                                onRangeChange(newMin, maxValue)
                            } else {
                                val newMax = parsed.coerceIn((minValue + minGap).coerceAtMost(totalRange.endInclusive), totalRange.endInclusive)
                                onRangeChange(minValue, newMax)
                            }
                        }
                        activeInputType = null
                    }
                ) {
                    Text(text = "确定", color = accentColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeInputType = null }) {
                    Text(text = "取消", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun RangeValueChip(
    prefix: String,
    value: Float,
    unit: String,
    valueColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurfaceVariant.copy(alpha = 0.72f))
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(
            text = prefix,
            fontSize = 10.5.sp,
            color = TextMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (value % 1f == 0f) "${value.toInt()}" else String.format(Locale.US, "%.1f", value),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            softWrap = false
        )
        if (unit.isNotEmpty()) {
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = unit,
                fontSize = 10.sp,
                color = TextMuted,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun formatNumericInput(value: Float): String {
    return if (value % 1f == 0f) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
}

private enum class InputType { MIN, MAX }
