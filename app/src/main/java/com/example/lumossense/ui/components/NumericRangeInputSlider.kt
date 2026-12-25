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
import kotlin.math.roundToInt

/**
 * 纯整数双触点范围调节滑块（支持点击数字胶囊输入整数）
 *
 * 彻底杜绝小数点显示与输入，窄屏下双胶囊自适应排布绝不溢出。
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
    val rangeStart = totalRange.start.roundToInt()
    val rangeEnd = totalRange.endInclusive.roundToInt()
    val gapInt = minGap.roundToInt().coerceAtLeast(1)
    val currentMin = minValue.roundToInt().coerceIn(rangeStart, rangeEnd)
    val currentMax = maxValue.roundToInt().coerceIn(rangeStart, rangeEnd)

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

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RangeValueChip(
                prefix = "$minLabel: ",
                value = currentMin,
                unit = unit,
                valueColor = accentColor,
                borderColor = accentColor.copy(alpha = 0.55f),
                onClick = {
                    inputString = currentMin.toString()
                    activeInputType = InputType.MIN
                },
                modifier = Modifier.weight(1f)
            )

            Text(text = "~", fontSize = 12.sp, color = TextMuted)

            RangeValueChip(
                prefix = "$maxLabel: ",
                value = currentMax,
                unit = unit,
                valueColor = TextPrimary,
                borderColor = TextMuted.copy(alpha = 0.45f),
                onClick = {
                    inputString = currentMax.toString()
                    activeInputType = InputType.MAX
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        RangeSlider(
            value = currentMin.toFloat()..currentMax.toFloat(),
            onValueChange = { range ->
                val start = range.start.roundToInt()
                val end = range.endInclusive.roundToInt()
                if (end - start >= gapInt) {
                    if (start != currentMin || end != currentMax) {
                        onRangeChange(start.toFloat(), end.toFloat())
                    }
                } else {
                    val safeEnd = (start + gapInt).coerceAtMost(rangeEnd)
                    val safeStart = (safeEnd - gapInt).coerceAtLeast(rangeStart)
                    if (safeStart != currentMin || safeEnd != currentMax) {
                        onRangeChange(safeStart.toFloat(), safeEnd.toFloat())
                    }
                }
            },
            valueRange = rangeStart.toFloat()..rangeEnd.toFloat(),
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
                        text = "整数范围: $rangeStart ~ $rangeEnd $unit (最小间距 $gapInt)",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inputString,
                        onValueChange = { text ->
                            inputString = text.filter { it.isDigit() }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                        val parsed = inputString.toIntOrNull()
                        if (parsed != null) {
                            if (type == InputType.MIN) {
                                val newMin = parsed.coerceIn(rangeStart, (currentMax - gapInt).coerceAtLeast(rangeStart))
                                onRangeChange(newMin.toFloat(), currentMax.toFloat())
                            } else {
                                val newMax = parsed.coerceIn((currentMin + gapInt).coerceAtMost(rangeEnd), rangeEnd)
                                onRangeChange(currentMin.toFloat(), newMax.toFloat())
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
    value: Int,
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
            text = value.toString(),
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

private enum class InputType { MIN, MAX }
