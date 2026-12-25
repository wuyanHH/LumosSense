package com.example.lumossense.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightUiState
import com.example.lumossense.viewmodel.FlashlightViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

/**
 * 当前模式微调抽屉 (ModeParamsSheet)
 *
 * 点击主屏中央下方数据胶囊打开，轻量聚焦于**当前模式专属参数与快捷预设**，
 * 绝不混入调光曲线、屏幕补光、后台保活或版本诊断等全局配置。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeParamsSheet(
    state: FlashlightUiState,
    viewModel: FlashlightViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val dismissSmoothly: () -> Unit = {
        coroutineScope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onDismiss()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        AnimatedSheetContent(
            modifier = Modifier
                .verticalScroll(scrollState)
                .navigationBarsPadding()
        ) {
            // 顶部标题栏
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp)
            ) {
                SheetIconBadge(icon = AppIcons.forMode(state.selectedMode))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${state.selectedMode.title} · 微调",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "只调整当前模式参数，全局选项请点右上角齿轮",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
                SheetCloseButton(onClick = dismissSmoothly)
            }

            // 模式专属参数区
            SettingsFlatSection(
                title = "模式参数",
                trailingAction = "恢复默认",
                onTrailingClick = { viewModel.resetCurrentModeSettings() }
            ) {
                when (state.selectedMode) {
                    FlashlightMode.NORMAL -> {
                        NumericValueInputSlider(
                            value = state.normalBrightness * 100f,
                            onValueChange = { viewModel.setNormalBrightness(it / 100f) },
                            valueRange = 5f..100f,
                            label = "输出亮度",
                            unit = "%",
                            accentColor = NeonGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        PresetChipRow(
                            items = listOf("10%" to 0.1f, "35%" to 0.35f, "70%" to 0.7f, "100%" to 1.0f),
                            isSelected = { abs(state.normalBrightness - it) < 0.03f },
                            onSelect = { viewModel.setNormalBrightness(it) }
                        )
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
                            totalRange = 1.0f..40.0f,
                            minGap = 2.0f,
                            label = "手摇加速度响应区间",
                            unit = "m/s²",
                            minLabel = "防误触门槛",
                            maxLabel = "满亮阈值",
                            accentColor = NeonGold
                        )
                    }

                    FlashlightMode.PRESS -> {
                        Text(
                            text = "按音量键或大按钮即刻极速亮起，维持高亮后按平方曲线慢衰减熄灭。",
                            fontSize = 11.5.sp,
                            color = TextMuted,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        NumericValueInputSlider(
                            value = state.pressHoldTimeMs.toFloat(),
                            onValueChange = { viewModel.setPressHoldTimeMs(it.toLong()) },
                            valueRange = 100f..3000f,
                            label = "高亮保持时长",
                            unit = "ms",
                            accentColor = NeonGold
                        )
                        SettingsDivider()
                        NumericValueInputSlider(
                            value = state.pressDecayTimeMs.toFloat(),
                            onValueChange = { viewModel.setPressDecayTimeMs(it.toLong()) },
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
                            isSelected = { abs(state.compassTargetAzimuth - it) < 1f },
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
                                    text = "自定义摩斯爆闪文本",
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
                                onValueChange = { viewModel.setMorseText(it) },
                                placeholder = {
                                    Text(text = "输入字母、数字或空格，默认 SOS", fontSize = 12.sp, color = TextMuted)
                                },
                                singleLine = true,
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
                            Spacer(modifier = Modifier.height(10.dp))
                            PresetChipRow(
                                items = listOf("SOS" to "SOS", "HELP" to "HELP", "OK" to "OK", "HELLO" to "HELLO"),
                                isSelected = { state.morseText.equals(it, ignoreCase = true) },
                                onSelect = { viewModel.setMorseText(it) }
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
                            isSelected = { abs(state.strobeHz - it) < 0.5f },
                            onSelect = { viewModel.setStrobeHz(it) }
                        )
                    }
                }
            }

            // 非常规模式额外提供一个简洁的亮度上限滑块
            if (state.selectedMode != FlashlightMode.NORMAL) {
                SettingsFlatSection(title = "当前模式亮度上限") {
                    NumericValueInputSlider(
                        value = state.normalBrightness * 100f,
                        onValueChange = { viewModel.setNormalBrightness(it / 100f) },
                        valueRange = 5f..100f,
                        label = "最大输出亮度",
                        unit = "%",
                        accentColor = NeonGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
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
        FlashlightMode.SOLAR -> "实时环境光：${rt.solarLux.toInt()} Lux"
        FlashlightMode.WIND -> "实时声压：${rt.windDb.toInt()} dB"
        FlashlightMode.SHAKE -> "实时加速度：${String.format(Locale.US, "%.1f", rt.shakeGForce)} m/s²"
        FlashlightMode.PITCH -> "实时俯仰角：${rt.pitchAngle.toInt()}°"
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
