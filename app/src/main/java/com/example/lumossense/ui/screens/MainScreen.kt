package com.example.lumossense.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.lumossense.data.torch.DimmingCurve
import com.example.lumossense.data.torch.TorchBrightnessMapper
import com.example.lumossense.ui.components.AnimatedDialogCard
import com.example.lumossense.ui.components.AppSettingsSheet
import com.example.lumossense.ui.components.AtmosphericTorchStage
import com.example.lumossense.ui.components.BeamWaveArcIndicator
import com.example.lumossense.ui.components.CompactInstrumentPowerButton
import com.example.lumossense.ui.components.CompassGaugeView
import com.example.lumossense.ui.components.ModeGridListSheet
import com.example.lumossense.ui.components.ModeParamsSheet
import com.example.lumossense.ui.components.PitchGaugeView
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.MidnightBottom
import com.example.lumossense.ui.theme.MidnightTop
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.util.MorseCodeUtil
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightUiState
import com.example.lumossense.viewmodel.FlashlightViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

/**
 * 趣味手电筒全屏纯净主交互界面
 *
 * 极简构图哲学：
 * 1. 顶部 100% 留白：彻底移除常驻标题与齿轮按钮，冷月光束纯净直抵天幕；
 * 2. 调光才现身：光波弧形亮度指示器仅在上下滑动调光时淡入，距离灯头越远亮度越高；
 * 3. 底部极简悬浮控制坞：三段式单行 40dp 磨砂胶囊（左：参数微调｜中：模式名+状态+上滑抽屉｜右：全局设置），
 *    告别常驻大卡片导航栏，把全部视觉舞台交还给光学凸透镜手电筒本身。
 */
@Composable
fun MainScreen(
    viewModel: FlashlightViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val dragRangePx = with(density) { 260.dp.toPx() }

    val currentBrightness by rememberUpdatedState(uiState.normalBrightness)
    val currentMode by rememberUpdatedState(uiState.selectedMode)
    val currentPowerOn by rememberUpdatedState(uiState.isPowerOn)
    val isDiscreteMode by rememberUpdatedState(uiState.isDiscreteHardwareDimming)
    val maxStrengthLevel by rememberUpdatedState(uiState.maxTorchStrengthLevel)

    var isDimmingActive by remember { mutableStateOf(false) }
    var showArcIndicator by remember { mutableStateOf(false) }
    var isFullModeSheetVisible by remember { mutableStateOf(false) }
    var lastHapticDiscrete by remember { mutableIntStateOf(-1) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }

    // 仅在滑动调光时显示光波弧线，松手后延迟 700ms 优雅淡出
    LaunchedEffect(isDimmingActive) {
        if (isDimmingActive) {
            showArcIndicator = true
        } else if (showArcIndicator) {
            delay(700L)
            showArcIndicator = false
        }
    }

    val hostWindow = remember(context) { context.findActivity()?.window }
    KeepScreenOnEffect(hostWindow = hostWindow, viewModel = viewModel, isPowerOn = uiState.isPowerOn)
    FallbackWindowBrightnessEffect(
        hostWindow = hostWindow,
        isTorchSupported = uiState.isTorchSupported,
        viewModel = viewModel
    )

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) viewModel.startAudioListeningIfPermitted()
    }

    LaunchedEffect(uiState.selectedMode, uiState.isPowerOn) {
        if (uiState.selectedMode == FlashlightMode.WIND && uiState.isPowerOn) {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMicPermission) {
                viewModel.startAudioListeningIfPermitted()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // 统一的亮度比率应用函数：
    // - 常规模式下若硬件为低档位离散调光（如 4 档），上下滑动按物理档位分段吸附；
    // - 展示与屏幕光束依然忠实依据设定的百分比亮度呈现 100 级视觉光感。
    fun applyDimmerRatio(ratio: Float) {
        val clamped = ratio.coerceIn(0f, 1f)
        if (currentMode == FlashlightMode.NORMAL && isDiscreteMode) {
            val maxL = maxStrengthLevel.coerceAtLeast(1)
            val targetLevel = (clamped * maxL).roundToInt().coerceIn(0, maxL)
            if (targetLevel != lastHapticDiscrete) {
                lastHapticDiscrete = targetLevel
                viewModel.setDiscreteTorchLevel(targetLevel, persist = false)
                val feedback = if (targetLevel == 0) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.CONTEXT_CLICK
                view.performHapticFeedback(feedback)
            }
            return
        }

        val targetPercent = (clamped * 100f).roundToInt().coerceIn(5, 100)
        if (currentMode == FlashlightMode.NORMAL) {
            when {
                clamped < 0.02f && currentPowerOn -> {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    viewModel.turnOffFromDimmer()
                }
                clamped >= 0.05f -> {
                    if (!currentPowerOn) {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        viewModel.ensurePowerOnForNormalDimming()
                    }
                    viewModel.setNormalBrightnessPercent(targetPercent, persist = false)
                }
            }
        } else {
            viewModel.setNormalBrightnessPercent(targetPercent, persist = false)
        }

        val bucket = (targetPercent / 5) * 5
        if (bucket != lastHapticBucket) {
            lastHapticBucket = bucket
            val feedback = if (bucket <= 5 || bucket >= 100) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
            view.performHapticFeedback(feedback)
        }
    }

    val verticalDimmerModifier = Modifier.pointerInput(dragRangePx) {
        var gestureValue = 1.0f
        detectVerticalDragGestures(
            onDragStart = {
                isDimmingActive = true
                val maxL = maxStrengthLevel.coerceAtLeast(1)
                val startLevel = if (currentMode == FlashlightMode.NORMAL && !currentPowerOn) {
                    0
                } else if (isDiscreteMode) {
                    TorchBrightnessMapper.brightnessToLevel(currentBrightness, maxL, DimmingCurve.ADAPTIVE)
                } else {
                    0
                }
                // 按当前真实档位与刻度桶初始化震动基准，避免首次滑动 1px 就触发无变化的空震动
                lastHapticDiscrete = startLevel
                lastHapticBucket = if (currentMode == FlashlightMode.NORMAL && !currentPowerOn) {
                    0
                } else {
                    ((currentBrightness * 100f).roundToInt().coerceIn(5, 100) / 5) * 5
                }
                gestureValue = if (currentMode == FlashlightMode.NORMAL && !currentPowerOn) {
                    0f
                } else if (currentMode == FlashlightMode.NORMAL && isDiscreteMode) {
                    startLevel.toFloat() / maxL.toFloat()
                } else {
                    currentBrightness
                }
            },
            onDragEnd = {
                isDimmingActive = false
                viewModel.persistNormalBrightness()
            },
            onDragCancel = {
                isDimmingActive = false
                viewModel.persistNormalBrightness()
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                val delta = -dragAmount / dragRangePx
                gestureValue = (gestureValue + delta).coerceIn(0f, 1f)
                applyDimmerRatio(gestureValue)
            }
        )
    }

    val isInstrumentMode = (uiState.selectedMode == FlashlightMode.COMPASS || uiState.selectedMode == FlashlightMode.PITCH)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MidnightBottom
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightTop)
                .then(if (!isInstrumentMode && uiState.selectedMode != FlashlightMode.PRESS) verticalDimmerModifier else Modifier)
        ) {
            if (!isInstrumentMode) {
                // 全屏 3D 光学凸透镜手电筒 + 仅调光时显现的光波弧形亮度指示器
                AtmosphericTorchStageSection(
                    uiState = uiState,
                    viewModel = viewModel,
                    showArcIndicator = showArcIndicator
                )
            } else {
                // 罗盘 / 俯仰航空仪表盘模式（移除顶栏后居中留白更舒展）
                InstrumentStageSection(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }

            // 底部极简单行悬浮控制坞（支持轻上滑或点击中间胶囊展开全部 9 种玩法）
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            ) {
                if (uiState.selectedMode == FlashlightMode.SOS) {
                    MorseVisualizerStrip(
                        morseText = uiState.morseText,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                MinimalBottomDock(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenModeParams = { viewModel.openModeParamsSheet() },
                    onOpenModeDrawer = { isFullModeSheetVisible = true },
                    onOpenAppSettings = { viewModel.openAppSettingsSheet() },
                    modifier = Modifier.padding(horizontal = 22.dp)
                )
            }
        }

        if (uiState.isModeParamsSheetOpen) {
            ModeParamsSheet(
                state = uiState,
                viewModel = viewModel,
                onDismiss = { viewModel.closeModeParamsSheet() }
            )
        }

        if (uiState.isAppSettingsSheetOpen) {
            AppSettingsSheet(
                state = uiState,
                viewModel = viewModel,
                onDismiss = { viewModel.closeAppSettingsSheet() }
            )
        }

        ModeGridListSheet(
            isVisible = isFullModeSheetVisible,
            currentMode = uiState.selectedMode,
            isTorchSupported = uiState.isTorchSupported,
            maxTorchStrengthLevel = uiState.maxTorchStrengthLevel,
            onModeSelect = { viewModel.selectMode(it) },
            onDismiss = { isFullModeSheetVisible = false }
        )

        if (uiState.showStrobeWarningDialog) {
            StrobeSafetyWarningDialog(
                onConfirm = { viewModel.confirmStrobeWarning() },
                onDismiss = { viewModel.dismissStrobeWarning() }
            )
        }
    }
}

@Composable
private fun AtmosphericTorchStageSection(
    uiState: FlashlightUiState,
    viewModel: FlashlightViewModel,
    showArcIndicator: Boolean
) {
    val rt by viewModel.realtimeState.collectAsState()
    val lampYFraction = 0.675f

    val arcRatio = when {
        uiState.selectedMode == FlashlightMode.NORMAL && !uiState.isPowerOn -> 0f
        else -> uiState.normalBrightness
    }

    val arcHintLabel = when {
        uiState.selectedMode == FlashlightMode.NORMAL && !uiState.isPowerOn -> "已关闭手电"
        uiState.selectedMode == FlashlightMode.NORMAL && uiState.isDiscreteHardwareDimming -> {
            val maxL = uiState.maxTorchStrengthLevel.coerceAtLeast(1)
            val curL = TorchBrightnessMapper.brightnessToLevel(uiState.normalBrightness, maxL, DimmingCurve.ADAPTIVE)
            "调节亮度 · 第 $curL/$maxL 档"
        }
        uiState.selectedMode == FlashlightMode.NORMAL -> "调节亮度"
        else -> "设置最大亮度上限"
    }

    val arcDisplayText = when {
        uiState.selectedMode == FlashlightMode.NORMAL && !uiState.isPowerOn -> "OFF"
        else -> "${uiState.normalBrightnessPercent}%"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AtmosphericTorchStage(
            isPowerOn = uiState.isPowerOn,
            smoothBrightness = rt.smoothBrightness,
            tone = uiState.screenLightTone,
            isFallbackScreenMode = !uiState.isTorchSupported,
            isPressMode = (uiState.selectedMode == FlashlightMode.PRESS),
            pressEnergyRatio = rt.pressEnergyRatio,
            onTogglePower = { viewModel.togglePower() },
            onPressTrigger = { viewModel.triggerPress() },
            lampYFraction = lampYFraction
        )

        // 光波弧形亮度指示器：静息态完全隐形，仅在滑动调光时淡入并清晰提示当前操作意图
        BeamWaveArcIndicator(
            visible = showArcIndicator,
            valueRatio = arcRatio,
            hintLabel = arcHintLabel,
            displayText = arcDisplayText,
            lampYFraction = lampYFraction
        )
    }
}

@Composable
private fun InstrumentStageSection(
    uiState: FlashlightUiState,
    viewModel: FlashlightViewModel
) {
    val rt by viewModel.realtimeState.collectAsState()

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightTop)
            .padding(top = 48.dp, bottom = 92.dp)
    ) {
        val gaugeSize = if (maxWidth < 360.dp) 232.dp else 270.dp

        AnimatedContent(
            targetState = uiState.selectedMode,
            transitionSpec = {
                (fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240)))
                    .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 0.95f, animationSpec = tween(180)))
            },
            label = "instrumentTransition"
        ) { targetMode ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when (targetMode) {
                    FlashlightMode.COMPASS -> {
                        CompassGaugeView(
                            currentAzimuth = rt.azimuthAngle,
                            targetAzimuth = uiState.compassTargetAzimuth,
                            modifier = Modifier.size(gaugeSize)
                        )
                    }
                    else -> {
                        PitchGaugeView(
                            pitchAngle = rt.pitchAngle,
                            modifier = Modifier.size(gaugeSize)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                CompactInstrumentPowerButton(
                    isPowerOn = uiState.isPowerOn,
                    smoothBrightness = rt.smoothBrightness,
                    onClick = { viewModel.togglePower() }
                )
            }
        }
    }
}

/**
 * 底部极简单行悬浮控制坞（40dp 统一高度，深空磨砂玻璃质感）
 *
 * - 左：圆形参数微调按钮 (`AppIcons.Tune`)
 * - 中：模式主胶囊（当前模式图标 + 模式名 + 精简实时读数 + 向上展开箭头，支持点击或轻上滑唤出全部玩法抽屉）
 * - 右：圆形全局设置按钮 (`AppIcons.Settings`)
 */
@Composable
private fun MinimalBottomDock(
    uiState: FlashlightUiState,
    viewModel: FlashlightViewModel,
    onOpenModeParams: () -> Unit,
    onOpenModeDrawer: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rt by viewModel.realtimeState.collectAsState()
    val view = LocalView.current
    // 与外圈储能圆环保持同款无回弹弹簧参数，使底部百分比数字推进与圆环动画 100% 同步流畅
    val animatedPressRatio by animateFloatAsState(
        targetValue = rt.pressEnergyRatio.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dockPressEnergyRatio"
    )

    val statusText = when {
        rt.isFlippedDown -> "扣放保护"
        uiState.selectedMode == FlashlightMode.SOLAR -> "${rt.solarLux.roundToInt()} Lux"
        uiState.selectedMode == FlashlightMode.WIND -> "${rt.windDb.roundToInt()} dB"
        uiState.selectedMode == FlashlightMode.SHAKE -> "${rt.shakeGForce.roundToInt()} m/s²"
        uiState.selectedMode == FlashlightMode.PITCH -> "${rt.pitchAngle.roundToInt()}°"
        uiState.selectedMode == FlashlightMode.COMPASS -> "${rt.azimuthAngle.roundToInt()}°"
        uiState.selectedMode == FlashlightMode.SOS -> uiState.morseText.ifBlank { "SOS" }
        uiState.selectedMode == FlashlightMode.STROBE -> "${uiState.strobeHz.roundToInt()} Hz"
        uiState.selectedMode == FlashlightMode.PRESS -> if (animatedPressRatio > 0.01f) "充能 ${(animatedPressRatio * 100f).roundToInt()}%" else "捏按充能"
        uiState.isDiscreteHardwareDimming -> {
            val curL = if (!uiState.isPowerOn) 0 else {
                TorchBrightnessMapper.brightnessToLevel(
                    uiState.normalBrightness,
                    uiState.maxTorchStrengthLevel,
                    DimmingCurve.ADAPTIVE
                )
            }
            if (curL > 0) "${uiState.normalBrightnessPercent}% · ${curL}档" else "已关闭"
        }
        else -> if (!uiState.isPowerOn) "已关闭" else "${(rt.smoothBrightness * 100f).roundToInt()}%"
    }

    val dockBg = Color(0xFF0E1320).copy(alpha = 0.62f)
    val dockBorder = Color.White.copy(alpha = 0.14f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                var accumulatedDrag = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        accumulatedDrag = 0f
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (!triggered && accumulatedDrag < -26f) {
                            triggered = true
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenModeDrawer()
                        }
                    }
                )
            }
    ) {
        // 左侧圆形软件全局设置钮（低频）
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(dockBg)
                .border(0.75.dp, dockBorder, CircleShape)
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpenAppSettings()
                }
        ) {
            Icon(
                imageVector = AppIcons.Settings,
                contentDescription = "软件设置",
                tint = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(18.dp)
            )
        }

        // 中间主模式胶囊
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .animateContentSize()
                .clip(CircleShape)
                .background(dockBg)
                .border(0.75.dp, dockBorder, CircleShape)
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpenModeDrawer()
                }
                .padding(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = AppIcons.forMode(uiState.selectedMode),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = uiState.selectedMode.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.94f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = " · ",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.38f)
            )
            Text(
                text = statusText,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(5.dp))
            Icon(
                imageVector = AppIcons.ChevronUp,
                contentDescription = "展开全部玩法",
                tint = Color.White.copy(alpha = 0.56f),
                modifier = Modifier.size(13.dp)
            )
        }

        // 右侧圆形功能参数微调钮（高频单手更顺手）
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(dockBg)
                .border(0.75.dp, dockBorder, CircleShape)
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpenModeParams()
                }
        ) {
            Icon(
                imageVector = AppIcons.Tune,
                contentDescription = "功能参数设置",
                tint = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MorseVisualizerStrip(
    morseText: String,
    viewModel: FlashlightViewModel,
    modifier: Modifier = Modifier
) {
    val rt by viewModel.realtimeState.collectAsState()
    val sequence = remember(morseText) { MorseCodeUtil.textToMorseSequence(morseText) }
    val listState = rememberLazyListState()

    val activeGroupIndex = rt.activeMorseGroupIndex

    LaunchedEffect(activeGroupIndex) {
        if (activeGroupIndex >= 0) {
            listState.animateScrollToItem(index = activeGroupIndex, scrollOffset = -160)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.30f))
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        LazyRow(
            state = listState,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.height(38.dp)
        ) {
            itemsIndexed(sequence.groups) { groupIndex, group ->
                if (group.char == ' ') {
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    // 整个字母（含符内短间隔）闪烁期间上方字符保持稳定常亮，不随下方点划一亮一灰
                    val isGroupActive = (groupIndex == activeGroupIndex)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.height(20.dp)
                        ) {
                            Text(
                                text = group.char.toString(),
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = if (isGroupActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isGroupActive) Color.White else Color.White.copy(alpha = 0.44f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.height(12.dp)
                        ) {
                            group.tokens.forEach { token ->
                                val isActive = token.timingIndex != null && token.timingIndex == rt.activeMorseTimingIndex
                                when (token.symbol) {
                                    '.' -> Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .graphicsLayer {
                                                val s = if (isActive) 1.24f else 1f
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .clip(CircleShape)
                                            .background(if (isActive) Color.White else Color.White.copy(alpha = 0.34f))
                                    )
                                    '-' -> Box(
                                        modifier = Modifier
                                            .width(16.dp)
                                            .height(6.dp)
                                            .graphicsLayer {
                                                val s = if (isActive) 1.22f else 1f
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (isActive) Color.White else Color.White.copy(alpha = 0.34f))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeepScreenOnEffect(
    hostWindow: android.view.Window?,
    viewModel: FlashlightViewModel,
    isPowerOn: Boolean
) {
    val isLit by remember(viewModel) {
        viewModel.realtimeState
            .map { it.smoothBrightness > 0.01f }
            .distinctUntilChanged()
    }.collectAsState(initial = false)
    val shouldKeepOn = isPowerOn || isLit
    DisposableEffect(hostWindow, shouldKeepOn) {
        if (hostWindow != null && shouldKeepOn) {
            hostWindow.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            hostWindow?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@Composable
private fun FallbackWindowBrightnessEffect(
    hostWindow: android.view.Window?,
    isTorchSupported: Boolean,
    viewModel: FlashlightViewModel
) {
    if (isTorchSupported) return
    val rt by viewModel.realtimeState.collectAsState()

    DisposableEffect(hostWindow) {
        val originalBrightness = hostWindow?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        onDispose {
            if (hostWindow != null) {
                val lp = hostWindow.attributes
                lp.screenBrightness = originalBrightness
                hostWindow.attributes = lp
            }
        }
    }
    LaunchedEffect(hostWindow, rt.smoothBrightness) {
        if (hostWindow != null) {
            val targetScreenBrightness = if (rt.smoothBrightness > 0.01f) {
                rt.smoothBrightness.coerceIn(0.15f, 1.0f)
            } else {
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
            val lp = hostWindow.attributes
            if (lp.screenBrightness != targetScreenBrightness) {
                lp.screenBrightness = targetScreenBrightness
                hostWindow.attributes = lp
            }
        }
    }
}

@Composable
private fun StrobeSafetyWarningDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedDialogCard(onDismissRequest = onDismiss) {
        Text(
            text = "高频频闪安全提示",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = NeonGold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "定格频闪模式支持 1Hz ~ 30Hz 高频强光闪烁。高频闪烁可能引起视觉不适，或在极少数人群中诱发光敏性癫痫。请勿直视光源或照射他人及驾驶员眼睛。",
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = TextPrimary.copy(alpha = 0.88f)
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, DarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "取消", color = TextMuted)
            }
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGold,
                    contentColor = DarkBackground
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "继续使用", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
