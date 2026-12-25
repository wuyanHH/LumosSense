package com.example.lumossense.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.data.torch.DimmingCurve
import com.example.lumossense.data.torch.TorchBrightnessMapper
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.util.MorseCodeUtil
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightUiState
import com.example.lumossense.viewmodel.FlashlightViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 当前模式微调抽屉 (ModeParamsSheet)
 *
 * 1. 统一复用 [LumosBottomSheet]，底部与系统导航小白条无缝融合；
 * 2. 低档位离散物理调光机型（如 4 级）在常规模式下自动提供 `1档 / 2档 / 3档 / 4档` 快捷物理档位按钮；
 * 3. 摩斯电码输入框严格限制仅接受英文字母 A-Z、数字 0-9 与空格，过滤中文/非法字符时给出柔和提示。
 */
@Composable
fun ModeParamsSheet(
    state: FlashlightUiState,
    viewModel: FlashlightViewModel,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()
    var showMorseInputHint by remember { mutableStateOf(false) }

    LumosBottomSheet(
        title = "${state.selectedMode.title} · 微调",
        subtitle = "只调整当前模式参数，软件设置请点左下角齿轮",
        leadingIcon = AppIcons.forMode(state.selectedMode),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
        ) {
            SettingsFlatSection(
                title = "模式参数",
                trailingAction = "恢复默认",
                onTrailingClick = { viewModel.resetCurrentModeSettings() }
            ) {
                when (state.selectedMode) {
                    FlashlightMode.NORMAL -> {
                        if (state.isDiscreteHardwareDimming) {
                            val currentLevel = TorchBrightnessMapper.brightnessToLevel(
                                brightness = state.normalBrightness,
                                maxStrengthLevel = state.maxTorchStrengthLevel,
                                curve = DimmingCurve.ADAPTIVE
                            )
                            Text(
                                text = "物理亮度档位（共 ${state.maxTorchStrengthLevel} 档）",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ScrollablePresetChipRow(
                                items = (1..state.maxTorchStrengthLevel).map { "${it}档" to it },
                                isSelected = { state.isPowerOn && it == currentLevel },
                                onSelect = { viewModel.setDiscreteTorchLevel(it) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        NumericValueInputSlider(
                            value = state.normalBrightnessPercent.toFloat(),
                            onValueChange = { viewModel.setNormalBrightnessPercent(it.roundToInt()) },
                            valueRange = 5f..100f,
                            label = "输出亮度",
                            unit = "%",
                            accentColor = NeonGold
                        )

                        if (!state.isDiscreteHardwareDimming) {
                            Spacer(modifier = Modifier.height(6.dp))
                            PresetChipRow(
                                items = listOf("10%" to 10, "35%" to 35, "70%" to 70, "100%" to 100),
                                isSelected = { abs(state.normalBrightnessPercent - it) <= 2 },
                                onSelect = { viewModel.setNormalBrightnessPercent(it) }
                            )
                        }
                    }

                    FlashlightMode.SOLAR -> {
                        RealtimeSensorBadge(mode = FlashlightMode.SOLAR, viewModel = viewModel)
                        NumericRangeInputSlider(
                            minValue = state.solarMinLux,
                            maxValue = state.solarMaxLux,
                            onRangeChange = { min, max -> viewModel.setSolarRange(min, max) },
                            totalRange = 0f..2000f,
                            minGap = 10f,
                            label = "光照强度响应区间",
                            unit = "Lux",
                            minLabel = "触发下限",
                            maxLabel = "满亮上限",
                            accentColor = NeonGold
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "暗处补光反转模式",
                            subtitle = "环境越暗手电越亮，适合夜间自动补光",
                            checked = state.solarInverted,
                            onCheckedChange = { viewModel.toggleSolarInverted() }
                        )
                    }

                    FlashlightMode.WIND -> {
                        RealtimeSensorBadge(mode = FlashlightMode.WIND, viewModel = viewModel)
                        NumericRangeInputSlider(
                            minValue = state.windMinDb,
                            maxValue = state.windMaxDb,
                            onRangeChange = { min, max -> viewModel.setWindRange(min, max) },
                            totalRange = 30f..90f,
                            minGap = 5f,
                            label = "吹气声压过滤区间",
                            unit = "dB",
                            minLabel = "底噪过滤",
                            maxLabel = "满亮分贝",
                            accentColor = NeonGold
                        )
                    }

                    FlashlightMode.SHAKE -> {
                        RealtimeSensorBadge(mode = FlashlightMode.SHAKE, viewModel = viewModel)
                        NumericRangeInputSlider(
                            minValue = state.shakeMinG,
                            maxValue = state.shakeMaxG,
                            onRangeChange = { min, max -> viewModel.setShakeRange(min, max) },
                            totalRange = 1f..40f,
                            minGap = 2f,
                            label = "手摇加速度响应区间",
                            unit = "m/s²",
                            minLabel = "防误触门槛",
                            maxLabel = "满亮阈值",
                            accentColor = NeonGold
                        )
                    }

                    FlashlightMode.PRESS -> {
                        Text(
                            text = "反复按下音量键或手电按钮即可累加充能，停按后维持高亮再平滑衰减。",
                            fontSize = 11.5.sp,
                            color = TextMuted,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        NumericValueInputSlider(
                            value = state.pressHoldTimeMs.toFloat(),
                            onValueChange = { viewModel.setPressHoldTimeMs(it.roundToInt().toLong()) },
                            valueRange = 100f..3000f,
                            label = "高亮保持时长",
                            unit = "ms",
                            accentColor = NeonGold
                        )
                        SettingsDivider()
                        NumericValueInputSlider(
                            value = state.pressDecayTimeMs.toFloat(),
                            onValueChange = { viewModel.setPressDecayTimeMs(it.roundToInt().toLong()) },
                            valueRange = 300f..5000f,
                            label = "慢衰减熄灭时长",
                            unit = "ms",
                            accentColor = NeonGold
                        )
                    }

                    FlashlightMode.PITCH -> {
                        RealtimeSensorBadge(mode = FlashlightMode.PITCH, viewModel = viewModel)
                        Text(
                            text = "当前固定映射区间：俯倾至 -10° 以下熄灭，仰起至 +45° 以上达到满亮。",
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 18.sp
                        )
                    }

                    FlashlightMode.COMPASS -> {
                        NumericValueInputSlider(
                            value = state.compassTargetAzimuth,
                            onValueChange = { viewModel.setCompassTargetAzimuth(it) },
                            valueRange = 0f..360f,
                            label = "目标探照方位角",
                            unit = "°",
                            accentColor = NeonGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        PresetChipRow(
                            items = listOf("正北 0°" to 0f, "正东 90°" to 90f, "正南 180°" to 180f, "正西 270°" to 270f),
                            isSelected = { state.compassTargetAzimuth.roundToInt() == it.roundToInt() },
                            onSelect = { viewModel.setCompassTargetAzimuth(it) }
                        )
                    }

                    FlashlightMode.SOS -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "自定义摩斯电码内容",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "${state.morseText.length}/20",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = state.morseText,
                                onValueChange = { raw ->
                                    showMorseInputHint = MorseCodeUtil.hasUnsupportedChars(raw)
                                    viewModel.setMorseText(MorseCodeUtil.sanitizeInput(raw))
                                },
                                placeholder = {
                                    Text(text = "输入英文字母 A-Z、数字 0-9 或空格", fontSize = 12.sp, color = TextMuted)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    keyboardType = KeyboardType.Ascii
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonGold,
                                    unfocusedBorderColor = DarkSurfaceVariant,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    cursorColor = NeonGold
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (showMorseInputHint) {
                                    "已自动过滤不支持的字符（仅支持英文字母 A-Z、数字 0-9 与空格）"
                                } else {
                                    "仅支持英文字母 A-Z、数字 0-9 与空格"
                                },
                                fontSize = 11.sp,
                                color = if (showMorseInputHint) NeonGold.copy(alpha = 0.9f) else TextMuted
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            PresetChipRow(
                                items = listOf("SOS" to "SOS", "HELP" to "HELP", "OK" to "OK", "520" to "520"),
                                isSelected = { state.morseText.equals(it, ignoreCase = true) },
                                onSelect = {
                                    showMorseInputHint = false
                                    viewModel.setMorseText(it)
                                }
                            )
                        }
                    }

                    FlashlightMode.STROBE -> {
                        NumericValueInputSlider(
                            value = state.strobeHz,
                            onValueChange = { viewModel.setStrobeHz(it) },
                            valueRange = 1f..30f,
                            label = "定格爆闪频率",
                            unit = "Hz",
                            accentColor = NeonGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        PresetChipRow(
                            items = listOf("2 Hz" to 2f, "8 Hz" to 8f, "15 Hz" to 15f, "25 Hz" to 25f),
                            isSelected = { state.strobeHz.roundToInt() == it.roundToInt() },
                            onSelect = { viewModel.setStrobeHz(it) }
                        )
                    }
                }
            }

            if (state.selectedMode != FlashlightMode.NORMAL) {
                SettingsFlatSection(title = "当前模式亮度上限") {
                    NumericValueInputSlider(
                        value = state.normalBrightnessPercent.toFloat(),
                        onValueChange = { viewModel.setNormalBrightnessPercent(it.roundToInt()) },
                        valueRange = 5f..100f,
                        label = "最大输出亮度",
                        unit = "%",
                        accentColor = NeonGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun RealtimeSensorBadge(
    mode: FlashlightMode,
    viewModel: FlashlightViewModel
) {
    val rt by viewModel.realtimeState.collectAsState()
    val text = when (mode) {
        FlashlightMode.SOLAR -> "实时环境光：${rt.solarLux.roundToInt()} Lux"
        FlashlightMode.WIND -> "实时声压：${rt.windDb.roundToInt()} dB"
        FlashlightMode.SHAKE -> "实时加速度：${rt.shakeGForce.roundToInt()} m/s²"
        FlashlightMode.PITCH -> "实时俯仰角：${rt.pitchAngle.roundToInt()}°"
        else -> return
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(NeonGold.copy(alpha = 0.1f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(NeonGold)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = NeonGold
        )
    }
}
