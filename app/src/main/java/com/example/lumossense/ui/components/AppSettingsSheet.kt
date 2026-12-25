package com.example.lumossense.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.BuildConfig
import com.example.lumossense.data.preference.ScreenLightTone
import com.example.lumossense.data.torch.DimmingCurve
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.viewmodel.FlashlightUiState
import com.example.lumossense.viewmodel.FlashlightViewModel
import kotlinx.coroutines.launch

/**
 * 全局应用设置与硬件诊断抽屉 (AppSettingsSheet)
 *
 * 点击主屏右上角齿轮图标打开，职责严格收敛为 3 个清爽扁平分区：
 * 1. 物理调光与后台：调光曲线、vivo / OriginOS 兼容预热开关、常规模式后台常亮；
 * 2. 屏幕补光：补光开关与色温预设；
 * 3. 硬件诊断与关于：透明展示 Camera2 实测开放级数、默认级数、当前回读级数与版本日志。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsSheet(
    state: FlashlightUiState,
    viewModel: FlashlightViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var showChangelog by remember { mutableStateOf(false) }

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
                SheetIconBadge(icon = AppIcons.Settings)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "全局设置",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "硬件调光、屏幕补光、后台行为与实测诊断",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
                SheetCloseButton(onClick = dismissSmoothly)
            }

            // 1. 物理调光与后台行为
            SettingsFlatSection(title = "物理调光与后台") {
                if (state.maxTorchStrengthLevel > 1) {
                    Text(
                        text = "物理调光曲线",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = state.dimmingCurve.subtitle,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PresetChipRow(
                        items = DimmingCurve.entries.map { it.title to it },
                        isSelected = { it == state.dimmingCurve },
                        onSelect = { viewModel.setDimmingCurve(it) }
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = "vivo / OriginOS 调光兼容预热",
                        subtitle = "从关态首次调光时先预热闪光灯通道，防止部分系统忽略强度参数",
                        checked = state.torchOemCompatMode,
                        onCheckedChange = { viewModel.toggleOemCompatMode() }
                    )
                    SettingsDivider()
                }

                if (state.isTorchSupported) {
                    SettingsSwitchRow(
                        title = "常规模式息屏/切后台保持亮灯",
                        subtitle = "关闭时退后台自动熄灭并挂起引擎，防止误触耗电",
                        checked = state.keepTorchInBackground,
                        onCheckedChange = { viewModel.toggleKeepTorchInBackground() }
                    )
                }
            }

            // 2. 屏幕补光
            SettingsFlatSection(title = "屏幕补光") {
                SettingsSwitchRow(
                    title = if (state.isTorchSupported) "屏幕同频柔和补光" else "屏幕高亮度补光（兜底模式）",
                    subtitle = if (state.isTorchSupported) {
                        "点亮时屏幕同步渲染柔和漫反射光晕"
                    } else {
                        "当前设备无后置闪光灯，已自动锁定由屏幕背光接管照明"
                    },
                    checked = state.isScreenLightEnabled,
                    enabled = state.isTorchSupported,
                    onCheckedChange = { viewModel.toggleScreenLight() }
                )

                if (state.isScreenLightEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    PresetChipRow(
                        items = ScreenLightTone.entries.map { it.title to it },
                        isSelected = { it == state.screenLightTone },
                        onSelect = { viewModel.setScreenLightTone(it) }
                    )
                }
            }

            // 3. 硬件实测诊断与关于
            val diag = state.hardwareDiagnostics
            SettingsFlatSection(
                title = "硬件实测诊断",
                trailingAction = "刷新",
                onTrailingClick = { viewModel.refreshHardwareDiagnostics() }
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSurfaceVariant.copy(alpha = 0.35f))
                        .padding(12.dp)
                ) {
                    DiagnosticRow("选中闪光灯通道", if (diag.cameraId != null) "ID ${diag.cameraId}（共 ${diag.candidateFlashCount} 路）" else "未检测到")
                    DiagnosticRow("Camera2 开放级数", if (state.isTorchSupported) "${diag.maxStrengthLevel} 级" else "不支持")
                    if (state.isTorchSupported) {
                        DiagnosticRow("系统默认 / 当前回读", "L${diag.defaultStrengthLevel} / L${diag.reportedCurrentLevel}")
                    }
                    if (!diag.lastError.isNullOrBlank()) {
                        DiagnosticRow("最近调用异常", diag.lastError, valueColor = Color(0xFFFF8A65))
                    }
                    if (state.isTorchSupported && diag.maxStrengthLevel <= 1) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "提示：当前系统仅向第三方开放 1 级（开/关）标准 Camera2 闪光灯接口。若系统控制中心支持无级调节，则该机型走的是厂商系统私有通道，第三方无 Root 应用无法越权调用。",
                            fontSize = 10.5.sp,
                            color = NeonGold.copy(alpha = 0.9f),
                            lineHeight = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonGold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Build ${BuildConfig.VERSION_CODE}",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(DarkSurfaceVariant.copy(alpha = 0.6f))
                            .clickable { showChangelog = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.History,
                                contentDescription = null,
                                tint = NeonGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "更新记录",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
        }

        if (showChangelog) {
            ChangelogDialog(onDismiss = { showChangelog = false })
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    valueColor: Color = TextPrimary
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
