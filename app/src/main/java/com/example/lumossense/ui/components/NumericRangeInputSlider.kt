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
import com.example.lumossense.ui.theme.CyanAccent
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary

/**
 * 双触点范围调节滑块 (支持点击数字胶囊弹窗精确键盘键入)
 *
 * @param minValue 当前区间下限值
 * @param maxValue 当前区间上限值
 * @param onRangeChange 区间变动回调
 * @param totalRange 允许的物理极限范围
 * @param label 区间控件标题
 * @param unit 物理单位 (如 "Lux", "dB", "ms")
 * @param minLabel 起点标签描述
 * @param maxLabel 终点标签描述
 * @param accentColor 强调色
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
    accentColor: Color = NeonGold,
    modifier: Modifier = Modifier
) {

    var activeInputType by remember { mutableStateOf<InputType?>(null) }
    var inputString by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        // 第一行：标题
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        // 第二行：并排陈列两个数值胶囊 (单行横排，彻底防止换行挤压)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            // 左边界 Min 数字气泡
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(DarkSurfaceVariant)
                    .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .clickable {
                        inputString = String.format("%.1f", minValue).replace(",", ".")
                        activeInputType = InputType.MIN
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$minLabel: ",
                    fontSize = 11.sp,
                    color = TextMuted,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = if (minValue % 1f == 0f) "${minValue.toInt()}" else String.format("%.1f", minValue),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    softWrap = false
                )
                if (unit.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(text = unit, fontSize = 10.sp, color = TextMuted, maxLines = 1, softWrap = false)
                }
            }

            Spacer(modifier = Modifier.width(10.dp))
            Text(text = "~", fontSize = 12.sp, color = TextMuted)
            Spacer(modifier = Modifier.width(10.dp))

            // 右边界 Max 数字气泡
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(DarkSurfaceVariant)
                    .border(1.dp, CyanAccent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .clickable {
                        inputString = String.format("%.1f", maxValue).replace(",", ".")
                        activeInputType = InputType.MAX
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$maxLabel: ",
                    fontSize = 11.sp,
                    color = TextMuted,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = if (maxValue % 1f == 0f) "${maxValue.toInt()}" else String.format("%.1f", maxValue),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyanAccent,
                    maxLines = 1,
                    softWrap = false
                )
                if (unit.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(text = unit, fontSize = 10.sp, color = TextMuted, maxLines = 1, softWrap = false)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 第三行：双触点 RangeSlider
        RangeSlider(
            value = minValue.coerceIn(totalRange.start, totalRange.endInclusive)..maxValue.coerceIn(totalRange.start, totalRange.endInclusive),
            onValueChange = { range ->
                onRangeChange(range.start, range.endInclusive)
            },
            valueRange = totalRange,
            colors = SliderDefaults.colors(
                activeTrackColor = accentColor,
                inactiveTrackColor = DarkSurfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }

    // 键盘弹窗输入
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
                        text = "可选区间范围: ${totalRange.start.toInt()} ~ ${totalRange.endInclusive.toInt()} $unit",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inputString,
                        onValueChange = { inputString = it },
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
                        val parsed = inputString.toFloatOrNull()
                        if (parsed != null) {
                            if (type == InputType.MIN) {
                                val newMin = parsed.coerceIn(totalRange.start, maxValue - 1f)
                                onRangeChange(newMin, maxValue)
                            } else {
                                val newMax = parsed.coerceIn(minValue + 1f, totalRange.endInclusive)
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

private enum class InputType { MIN, MAX }
