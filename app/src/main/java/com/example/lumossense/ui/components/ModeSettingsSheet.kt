package com.example.lumossense.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.data.update.UpdateCheckStatus
import com.example.lumossense.data.update.UpdateRepository
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.CyanAccent
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightUiState
import com.example.lumossense.viewmodel.FlashlightViewModel
import kotlinx.coroutines.launch

/**
 * 模式专属物理参数与硬件定制弹窗 (Mode Settings Sheet)
 *
 * 核心特性：
 * 1. 动态呈现当前模式独占的定制选项（光强触发区间、吹气底噪过滤、加速度上下限、保持衰减时长、目标方位角、摩斯电码、爆闪频率）；
 * 2. 屏幕柔和同频补光开关控制；
 * 3. 完整支持滑块精准滑动与软键盘直接键入数值修改。
 *
 * @param state 当前手电筒 UI 状态
 * @param viewModel 手电业务逻辑控制器
 * @param onDismiss 弹窗消失回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeSettingsSheet(
    state: FlashlightUiState,
    viewModel: FlashlightViewModel,
    onDismiss: () -> Unit
) {

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    var showChangelog by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<UpdateCheckStatus>(UpdateCheckStatus.Idle) }

    val customSwitchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = NeonGold,
        checkedBorderColor = NeonGold,
        uncheckedThumbColor = TextMuted,
        uncheckedTrackColor = DarkSurfaceVariant,
        uncheckedBorderColor = Color.Transparent
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(scrollState)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = AppIcons.Settings,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${state.selectedMode.title} - 参数定制",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "Close",
                        tint = TextMuted
                    )
                }
            }

            Text(
                text = "提示: 支持滑动拖拽与快捷点击键盘精准输入",
                fontSize = 11.sp,
                color = TextMuted,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // 1. 最高亮度控制
            NumericValueInputSlider(
                value = state.normalBrightness * 100f,
                onValueChange = { viewModel.setNormalBrightness(it / 100f) },
                valueRange = 5f..100f,
                label = "手电筒最高输出亮度",
                unit = "%",
                accentColor = NeonGold
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. 模式专属参数设定
            when (state.selectedMode) {
                FlashlightMode.SOLAR -> {
                    NumericRangeInputSlider(
                        minValue = state.solarMinLux,
                        maxValue = state.solarMaxLux,
                        onRangeChange = { min, max ->
                            viewModel.setSolarMinLux(min)
                            viewModel.setSolarMaxLux(max)
                        },
                        totalRange = 0f..2000f,
                        label = "☀️ 光照强度响应区间",
                        unit = "Lux",
                        minLabel = "触发下限",
                        maxLabel = "满亮上限",
                        accentColor = NeonGold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Text(text = "开启暗处补光反转模式", fontSize = 13.sp, color = TextPrimary)
                        Spacer(modifier = Modifier.weight(1f))
                        Switch(
                            checked = state.solarInverted,
                            onCheckedChange = { viewModel.toggleSolarInverted() },
                            colors = customSwitchColors
                        )
                    }
                }
                FlashlightMode.WIND -> {
                    NumericRangeInputSlider(
                        minValue = state.windMinDb,
                        maxValue = state.windMaxDb,
                        onRangeChange = { min, max ->
                            viewModel.setWindMinDb(min)
                            viewModel.setWindMaxDb(max)
                        },
                        totalRange = 30f..100f,
                        label = "🌬️ 吹气分贝过滤区间",
                        unit = "dB",
                        minLabel = "底噪过滤",
                        maxLabel = "满亮分贝",
                        accentColor = NeonGold
                    )
                }
                FlashlightMode.SHAKE -> {
                    NumericRangeInputSlider(
                        minValue = state.shakeMinG,
                        maxValue = state.shakeMaxG,
                        onRangeChange = { min, max ->
                            viewModel.setShakeMinG(min)
                            viewModel.setShakeMaxG(max)
                        },
                        totalRange = 1.0f..40.0f,
                        label = "📳 手摇加速度过滤区间",
                        unit = "m/s²",
                        minLabel = "日常抖动门槛",
                        maxLabel = "剧烈手摇上限",
                        accentColor = NeonGold
                    )
                }
                FlashlightMode.PRESS -> {
                    NumericRangeInputSlider(
                        minValue = state.pressHoldTimeMs.toFloat(),
                        maxValue = state.pressDecayTimeMs.toFloat(),
                        onRangeChange = { hold, decay ->
                            viewModel.setPressHoldTimeMs(hold.toLong())
                            viewModel.setPressDecayTimeMs(decay.toLong())
                        },
                        totalRange = 100f..5000f,
                        label = "🔘 按压高亮与衰减时间",
                        unit = "ms",
                        minLabel = "高亮保持",
                        maxLabel = "慢衰减时长",
                        accentColor = NeonGold
                    )
                }
                FlashlightMode.COMPASS -> {
                    NumericValueInputSlider(
                        value = state.compassTargetAzimuth,
                        onValueChange = { viewModel.setCompassTargetAzimuth(it) },
                        valueRange = 0f..360f,
                        label = "🧲 目标发光方位角 (0°正北 90°正东)",
                        unit = "°",
                        accentColor = NeonGold
                    )
                }
                FlashlightMode.SOS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = "🚨 自定义摩斯爆闪文本 (默认 SOS)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = state.morseText,
                            onValueChange = { viewModel.setMorseText(it) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonGold,
                                unfocusedBorderColor = DarkSurfaceVariant,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                FlashlightMode.STROBE -> {
                    NumericValueInputSlider(
                        value = state.strobeHz,
                        onValueChange = { viewModel.setStrobeHz(it) },
                        valueRange = 1f..30f,
                        label = "⏱️ 定格爆闪脉冲频率",
                        unit = "Hz",
                        accentColor = NeonGold
                    )
                }
                else -> {}
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    text = "开启屏幕同频柔和补光",
                    fontSize = 13.sp,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.weight(1f))
                Switch(
                    checked = state.isScreenLightEnabled,
                    onCheckedChange = { viewModel.toggleScreenLight() },
                    colors = customSwitchColors
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 关于与版本更新面板
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DarkBackground.copy(alpha = 0.65f))
                    .border(1.dp, DarkSurfaceVariant.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(NeonGold.copy(alpha = 0.12f))
                            .border(1.dp, NeonGold.copy(alpha = 0.35f), CircleShape)
                    ) {
                        Icon(
                            imageVector = AppIcons.FlashlightOn,
                            contentDescription = null,
                            tint = NeonGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "趣味手电筒",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(NeonGold.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "v${com.example.lumossense.BuildConfig.VERSION_NAME}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonGold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Build ${com.example.lumossense.BuildConfig.VERSION_CODE} • 首发正式稳定版",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 更新记录入口按钮
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DarkSurfaceVariant.copy(alpha = 0.5f))
                            .border(1.dp, DarkSurfaceVariant, RoundedCornerShape(10.dp))
                            .clickable { showChangelog = true }
                            .padding(vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.History,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "更新记录",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                        }
                    }

                    // 检查更新入口按钮
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DarkSurfaceVariant.copy(alpha = 0.5f))
                            .border(1.dp, DarkSurfaceVariant, RoundedCornerShape(10.dp))
                            .clickable {
                                updateStatus = UpdateCheckStatus.Checking
                                coroutineScope.launch {
                                    updateStatus = UpdateRepository.checkForUpdates(
                                        currentVersion = com.example.lumossense.BuildConfig.VERSION_NAME,
                                        currentBuildCode = com.example.lumossense.BuildConfig.VERSION_CODE
                                    )
                                }
                            }
                            .padding(vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Update,
                                contentDescription = null,
                                tint = NeonGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "检查更新",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // 版本更新记录弹窗
        if (showChangelog) {
            ChangelogDialog(
                onDismiss = { showChangelog = false }
            )
        }

        // 检查更新状态与结果弹窗
        if (updateStatus !is UpdateCheckStatus.Idle) {
            UpdateResultDialog(
                status = updateStatus,
                onDismiss = { updateStatus = UpdateCheckStatus.Idle },
                onRetry = {
                    updateStatus = UpdateCheckStatus.Checking
                    coroutineScope.launch {
                        updateStatus = UpdateRepository.checkForUpdates(
                            currentVersion = com.example.lumossense.BuildConfig.VERSION_NAME,
                            currentBuildCode = com.example.lumossense.BuildConfig.VERSION_CODE
                        )
                    }
                }
            )
        }
    }
}
