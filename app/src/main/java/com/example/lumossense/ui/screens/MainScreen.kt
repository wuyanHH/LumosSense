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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.lumossense.data.preference.ScreenLightTone
import com.example.lumossense.ui.components.AnimatedDialogCard
import com.example.lumossense.ui.components.AppSettingsSheet
import com.example.lumossense.ui.components.CompactInstrumentPowerButton
import com.example.lumossense.ui.components.CompassGaugeView
import com.example.lumossense.ui.components.ModeGridListSheet
import com.example.lumossense.ui.components.ModeNavigationBar
import com.example.lumossense.ui.components.ModeParamsSheet
import com.example.lumossense.ui.components.PitchGaugeView
import com.example.lumossense.ui.components.PowerButton
import com.example.lumossense.ui.components.SensorEnergyRing
import com.example.lumossense.ui.theme.AmberOrange
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.util.MorseCodeUtil
import com.example.lumossense.viewmodel.BrightnessCalculator
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightUiState
import com.example.lumossense.viewmodel.FlashlightViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 趣味手电筒主交互大屏
 *
 * 视觉与交互特性：
 * 1. 零抖动精密液态调光 HUD：移除多余常驻细条，滑动时显现固定尺寸（58×236dp）的等宽数字调光胶囊，
 *    直接绑定手势实时值 `liveDragRatio` 与迟滞开关阈值，彻底根除滑动抖动与尺寸跳变；
 * 2. 双入口职责彻底解耦：右上角齿轮打开「全局设置 AppSettingsSheet」；底部数据胶囊采用滑块微调图标
 *    `AppIcons.Tune`，点击打开轻量「当前模式微调 ModeParamsSheet」；
 * 3. 原汁原味还原「按压手电」脉冲手感（按下即刻极速亮起，松手保持并慢衰减）；
 * 4. 方向感模式切换动效与统一的弹性缩放对话框动效。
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

    var isDimmingActive by remember { mutableStateOf(false) }
    var showDimmerHud by remember { mutableStateOf(false) }
    var liveDragRatio by remember { mutableFloatStateOf(uiState.normalBrightness) }
    var isFullModeSheetVisible by remember { mutableStateOf(false) }

    LaunchedEffect(isDimmingActive) {
        if (isDimmingActive) {
            showDimmerHud = true
        } else if (showDimmerHud) {
            delay(650L)
            showDimmerHud = false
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
        if (isGranted) {
            viewModel.startAudioListeningIfPermitted()
        }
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

    // 绝对零抖动垂直无级调光手势：手势驱动独立的 liveDragRatio，底部引入单向迟滞防边界横跳
    val verticalDimmerModifier = Modifier.pointerInput(dragRangePx) {
        var gestureValue = 1.0f
        var isOffInGesture = false
        var lastTickStep = -1

        detectVerticalDragGestures(
            onDragStart = {
                isOffInGesture = (!currentPowerOn && currentMode == FlashlightMode.NORMAL)
                gestureValue = if (isOffInGesture) 0f else currentBrightness
                liveDragRatio = gestureValue
                lastTickStep = (gestureValue * 20f).roundToInt()
                isDimmingActive = true
            },
            onDragEnd = {
                isDimmingActive = false
                if (!isOffInGesture) {
                    viewModel.persistNormalBrightness()
                }
            },
            onDragCancel = {
                isDimmingActive = false
                if (!isOffInGesture) {
                    viewModel.persistNormalBrightness()
                }
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                val delta = -dragAmount / dragRangePx
                val next = (gestureValue + delta).coerceIn(0f, 1f)
                gestureValue = next
                liveDragRatio = next

                if (currentMode == FlashlightMode.NORMAL) {
                    when {
                        // 迟滞熄灭：低于 2% 柔和关灯
                        !isOffInGesture && next < 0.02f -> {
                            isOffInGesture = true
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            viewModel.turnOffFromDimmer()
                        }
                        // 迟滞唤醒：高于 5% 重新点亮并平滑跟踪
                        isOffInGesture && next >= 0.05f -> {
                            isOffInGesture = false
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            viewModel.ensurePowerOnForNormalDimming()
                            viewModel.setNormalBrightness(next, persist = false)
                        }
                        !isOffInGesture -> {
                            viewModel.setNormalBrightness(next.coerceIn(0.05f, 1f), persist = false)
                        }
                    }
                } else {
                    val clamped = next.coerceIn(0.05f, 1f)
                    gestureValue = clamped
                    liveDragRatio = clamped
                    viewModel.setNormalBrightness(clamped, persist = false)
                }

                val tickStep = (gestureValue * 20f).roundToInt()
                if (tickStep != lastTickStep) {
                    lastTickStep = tickStep
                    val feedback = if (tickStep <= 0 || tickStep >= 20) {
                        HapticFeedbackConstants.CONTEXT_CLICK
                    } else {
                        HapticFeedbackConstants.CLOCK_TICK
                    }
                    view.performHapticFeedback(feedback)
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBackground,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBackground.copy(alpha = 0.88f))
                    .border(
                        width = 1.dp,
                        color = DarkSurfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
            ) {
                ModeNavigationBar(
                    selectedMode = uiState.selectedMode,
                    onSelectMode = { viewModel.selectMode(it) },
                    onOpenFullSheet = { isFullModeSheetVisible = true }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                // 按压模式下仅右侧边缘热区响应调光，避免按住按钮微晃误触
                .then(if (uiState.selectedMode != FlashlightMode.PRESS) verticalDimmerModifier else Modifier)
        ) {
            ScreenLightBackgroundLayer(
                uiState = uiState,
                viewModel = viewModel
            )

            Column(modifier = Modifier.fillMaxSize()) {
                AdaptiveTopHeaderSection(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenGlobalSettings = { viewModel.openAppSettingsSheet() }
                )

                if (!uiState.isTorchSupported) {
                    ScreenFallbackBanner()
                }

                Spacer(modifier = Modifier.weight(1f))

                CenterStageSection(
                    uiState = uiState,
                    viewModel = viewModel
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (uiState.selectedMode == FlashlightMode.SOS) {
                    MorseVisualizerStrip(
                        morseText = uiState.morseText,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SensorValueDisplayCapsule(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenModeParams = { viewModel.openModeParamsSheet() }
                    )
                }

                Spacer(modifier = Modifier.weight(1.1f))
            }

            // 按压模式右侧透明边缘调光热区（无任何多余常驻细条）
            if (uiState.selectedMode == FlashlightMode.PRESS) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(44.dp)
                        .height(260.dp)
                        .then(verticalDimmerModifier)
                )
            }

            // 滑动时才显现的零抖动精密液态光学调光胶囊
            AnimatedVisibility(
                visible = showDimmerHud,
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f)),
                exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.94f, animationSpec = tween(220)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp)
            ) {
                VerticalDimmerHud(
                    liveRatio = liveDragRatio,
                    maxStrengthLevel = uiState.maxTorchStrengthLevel,
                    viewModel = viewModel
                )
            }
        }

        // 入口 1（底部数据胶囊）：轻量当前模式微调抽屉
        if (uiState.isModeParamsSheetOpen) {
            ModeParamsSheet(
                state = uiState,
                viewModel = viewModel,
                onDismiss = { viewModel.closeModeParamsSheet() }
            )
        }

        // 入口 2（右上角齿轮）：全局应用设置与硬件诊断抽屉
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
private fun ScreenLightBackgroundLayer(
    uiState: FlashlightUiState,
    viewModel: FlashlightViewModel
) {
    val rt by viewModel.realtimeState.collectAsState()
    val baseColor = toneBaseColor(uiState.screenLightTone)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                if (uiState.isScreenLightEnabled && rt.smoothBrightness > 0.01f) {
                    if (!uiState.isTorchSupported) {
                        val fallbackAlpha = (rt.smoothBrightness * 0.9f).coerceIn(0f, 0.94f)
                        drawRect(color = baseColor.copy(alpha = fallbackAlpha))
                    } else {
                        val alpha = (rt.smoothBrightness * 0.42f).coerceIn(0f, 0.56f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    baseColor.copy(alpha = alpha),
                                    baseColor.copy(alpha = alpha * 0.28f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.7f
                            )
                        )
                    }
                }
            }
    )
}

@Composable
private fun AdaptiveTopHeaderSection(
    uiState: FlashlightUiState,
    viewModel: FlashlightViewModel,
    onOpenGlobalSettings: () -> Unit
) {
    val isOverBrightThreshold by remember(viewModel) {
        viewModel.realtimeState
            .map { it.smoothBrightness > 0.48f }
            .distinctUntilChanged()
    }.collectAsState(initial = false)
    val isBrightLightSurface = !uiState.isTorchSupported &&
        uiState.isScreenLightEnabled &&
        uiState.screenLightTone != ScreenLightTone.RED_NIGHT &&
        isOverBrightThreshold

    val brandColor = if (isBrightLightSurface) Color(0xFF1A1C22) else NeonGold
    val titleColor = if (isBrightLightSurface) Color(0xFF111318) else TextPrimary
    val descColor = if (isBrightLightSurface) Color(0xFF3A3F4A) else TextMuted
    val settingsBg = if (isBrightLightSurface) Color(0xFF1A1C22).copy(alpha = 0.12f) else DarkSurfaceVariant.copy(alpha = 0.6f)
    val settingsBorder = if (isBrightLightSurface) Color(0xFF1A1C22).copy(alpha = 0.25f) else DarkSurfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 14.dp, bottom = 10.dp, start = 20.dp, end = 16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "趣味手电筒",
                fontSize = 25.sp,
                fontWeight = FontWeight.Black,
                color = brandColor,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(2.dp))

            AnimatedContent(
                targetState = uiState.selectedMode,
                transitionSpec = {
                    val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    (slideInVertically(tween(220)) { dir * it / 2 } + fadeIn(tween(220)))
                        .togetherWith(slideOutVertically(tween(160)) { -dir * it / 2 } + fadeOut(tween(160)))
                },
                label = "headerTextTransition"
            ) { targetMode ->
                Column {
                    Text(
                        text = targetMode.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = targetMode.description,
                        fontSize = 12.sp,
                        color = descColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        IconButton(
            onClick = onOpenGlobalSettings,
            modifier = Modifier
                .clip(CircleShape)
                .background(settingsBg)
                .border(1.dp, settingsBorder, CircleShape)
        ) {
            Icon(
                imageVector = AppIcons.Settings,
                contentDescription = "全局设置",
                tint = brandColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun CenterStageSection(
    uiState: FlashlightUiState,
    viewModel: FlashlightViewModel
) {
    val rt by viewModel.realtimeState.collectAsState()

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        val gaugeSize = if (maxWidth < 360.dp) 228.dp else 264.dp

        // 带左右方向感的弹性缩放模式切换动效
        AnimatedContent(
            targetState = uiState.selectedMode,
            transitionSpec = {
                val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(260)) { dir * it / 8 } +
                    scaleIn(initialScale = 0.94f, animationSpec = tween(260)) +
                    fadeIn(tween(240)))
                    .togetherWith(
                        slideOutHorizontally(tween(190)) { -dir * it / 8 } +
                            scaleOut(targetScale = 0.95f, animationSpec = tween(190)) +
                            fadeOut(tween(170))
                    )
            },
            label = "centerVisualTransition"
        ) { targetMode ->
            when (targetMode) {
                FlashlightMode.COMPASS -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CompassGaugeView(
                            currentAzimuth = rt.azimuthAngle,
                            targetAzimuth = uiState.compassTargetAzimuth,
                            modifier = Modifier.size(gaugeSize)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        CompactInstrumentPowerButton(
                            isPowerOn = uiState.isPowerOn,
                            smoothBrightness = rt.smoothBrightness,
                            onClick = { viewModel.togglePower() }
                        )
                    }
                }
                FlashlightMode.PITCH -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PitchGaugeView(
                            pitchAngle = rt.pitchAngle,
                            modifier = Modifier.size(gaugeSize)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        CompactInstrumentPowerButton(
                            isPowerOn = uiState.isPowerOn,
                            smoothBrightness = rt.smoothBrightness,
                            onClick = { viewModel.togglePower() }
                        )
                    }
                }
                FlashlightMode.SOLAR, FlashlightMode.WIND, FlashlightMode.SHAKE -> {
                    val energyRatio = when (targetMode) {
                        FlashlightMode.SOLAR -> BrightnessCalculator.calculateSolarTarget(
                            lux = rt.solarLux,
                            minLux = uiState.solarMinLux,
                            maxLux = uiState.solarMaxLux,
                            inverted = uiState.solarInverted,
                            cap = 1.0f
                        )
                        FlashlightMode.WIND -> BrightnessCalculator.calculateWindInput(
                            db = rt.windDb,
                            minDb = uiState.windMinDb,
                            maxDb = uiState.windMaxDb
                        )
                        FlashlightMode.SHAKE -> BrightnessCalculator.calculateShakeInput(
                            gForce = rt.shakeGForce,
                            minG = uiState.shakeMinG,
                            maxG = uiState.shakeMaxG
                        )
                    }
                    Box(contentAlignment = Alignment.Center) {
                        SensorEnergyRing(
                            valueRatio = energyRatio,
                            accentColor = NeonGold,
                            modifier = Modifier
                                .size(276.dp)
                                .alpha(if (uiState.isPowerOn) 1f else 0.32f)
                        )
                        PowerButton(
                            isPowerOn = uiState.isPowerOn,
                            smoothBrightness = rt.smoothBrightness,
                            isPressMode = false,
                            onClick = { viewModel.togglePower() }
                        )
                    }
                }
                FlashlightMode.NORMAL, FlashlightMode.PRESS, FlashlightMode.SOS, FlashlightMode.STROBE -> {
                    PowerButton(
                        isPowerOn = uiState.isPowerOn,
                        smoothBrightness = rt.smoothBrightness,
                        isPressMode = (targetMode == FlashlightMode.PRESS),
                        onClick = { viewModel.togglePower() },
                        onPressTrigger = { viewModel.triggerPress() }
                    )
                }
            }
        }
    }
}

/**
 * SOS 模式专属摩斯电码实时高亮节奏条（支持长文本自动跟随当前码元平滑滚动）
 */
@Composable
private fun MorseVisualizerStrip(
    morseText: String,
    viewModel: FlashlightViewModel,
    modifier: Modifier = Modifier
) {
    val rt by viewModel.realtimeState.collectAsState()
    val sequence = remember(morseText) { MorseCodeUtil.textToMorseSequence(morseText) }
    val listState = rememberLazyListState()

    val activeTokenIndex = remember(sequence, rt.activeMorseTimingIndex) {
        if (rt.activeMorseTimingIndex < 0) -1
        else sequence.tokens.indexOfFirst { it.timingIndex == rt.activeMorseTimingIndex }
    }

    LaunchedEffect(activeTokenIndex) {
        if (activeTokenIndex >= 0) {
            listState.animateScrollToItem(index = activeTokenIndex, scrollOffset = -120)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurface.copy(alpha = 0.65f))
            .border(1.dp, DarkSurfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        LazyRow(
            state = listState,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            itemsIndexed(sequence.tokens) { _, token ->
                when (token.symbol) {
                    ' ' -> Spacer(modifier = Modifier.width(8.dp))
                    '.' -> {
                        val isActive = token.timingIndex != null && token.timingIndex == rt.activeMorseTimingIndex
                        Box(
                            modifier = Modifier
                                .size(if (isActive) 9.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (isActive) NeonGold else TextMuted.copy(alpha = 0.45f))
                        )
                    }
                    '-' -> {
                        val isActive = token.timingIndex != null && token.timingIndex == rt.activeMorseTimingIndex
                        Box(
                            modifier = Modifier
                                .width(if (isActive) 22.dp else 18.dp)
                                .height(if (isActive) 9.dp else 7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isActive) NeonGold else TextMuted.copy(alpha = 0.45f))
                        )
                    }
                }
            }
        }
    }
}

/**
 * 绝对零抖动的精密液态光学调光胶囊
 *
 * 1. 外层锁定 `58dp × 236dp` 绝对固定尺寸，任何数字/状态变化都不会引发 1px 晃动；
 * 2. 液态充能高度直接绑定手势实时值 `liveRatio` 并经无超调弹簧平滑插值，彻底脱离后台 Lerp 拉扯；
 * 3. 顶部采用等宽数字排版 (`tnum`)，底部固定图标与单行微字，排版如仪器表头般纹丝不动。
 */
@Composable
private fun VerticalDimmerHud(
    liveRatio: Float,
    maxStrengthLevel: Int,
    viewModel: FlashlightViewModel
) {
    val currentTorchLevel by remember(viewModel) {
        viewModel.realtimeState
            .map { it.currentTorchLevel }
            .distinctUntilChanged()
    }.collectAsState(initial = 0)

    val animatedFill by animateFloatAsState(
        targetValue = liveRatio.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dimmerFill"
    )
    val percent = (liveRatio * 100f).roundToInt().coerceIn(0, 100)
    val isLit = percent > 0

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(58.dp)
            .height(236.dp)
            .clip(RoundedCornerShape(29.dp))
            .background(DarkSurface.copy(alpha = 0.92f))
            .border(1.dp, DarkSurfaceVariant, RoundedCornerShape(29.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
        // 顶部等宽数字读数（固定宽与行高，5% ↔ 100% 纹丝不动）
        Text(
            text = "$percent%",
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLit) NeonGold else TextMuted,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // 中部液态充能柱（固定高度）
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .width(36.dp)
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(DarkBackground.copy(alpha = 0.72f))
                .padding(3.dp)
        ) {
            if (animatedFill > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(animatedFill.coerceAtLeast(0.05f))
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(NeonGold, AmberOrange)
                            )
                        )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        listOf(0.25f, 0.5f, 0.75f).forEach { ratio ->
                            val y = size.height * ratio
                            drawLine(
                                color = Color.White.copy(alpha = 0.16f),
                                start = Offset(size.width * 0.25f, y),
                                end = Offset(size.width * 0.75f, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 底部固定指示区（图标 + 可选物理档位等宽微字）
        Icon(
            imageVector = AppIcons.FlashlightOn,
            contentDescription = null,
            tint = if (isLit) NeonGold else TextMuted.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
        if (maxStrengthLevel > 1) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (currentTorchLevel > 0) "L$currentTorchLevel" else "OFF",
                style = TextStyle(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMuted,
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SensorValueDisplayCapsule(
    uiState: FlashlightUiState,
    viewModel: FlashlightViewModel,
    onOpenModeParams: () -> Unit
) {
    val rt by viewModel.realtimeState.collectAsState()

    if (rt.isFlippedDown) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(DarkSurface.copy(alpha = 0.85f))
                .border(1.dp, NeonGold.copy(alpha = 0.8f), CircleShape)
                .clickable { onOpenModeParams() }
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.FlashlightOn,
                    contentDescription = null,
                    tint = NeonGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "手机扣放保护中",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonGold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "(已熄灭，拿起恢复)",
                    fontSize = 11.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    val (icon, textValue, label) = when (uiState.selectedMode) {
        FlashlightMode.SOLAR -> Triple(
            AppIcons.Solar,
            "${rt.solarLux.toInt()} Lux",
            if (uiState.solarInverted) "暗处补光" else "光强响应"
        )
        FlashlightMode.WIND -> Triple(AppIcons.Wind, "${rt.windDb.toInt()} dB", "对着麦克风吹气")
        FlashlightMode.SHAKE -> Triple(
            AppIcons.Shake,
            String.format(Locale.US, "%.1f m/s²", rt.shakeGForce),
            "加速度手摇"
        )
        FlashlightMode.PITCH -> Triple(AppIcons.Pitch, "${rt.pitchAngle.toInt()}°", "仰亮俯灭")
        FlashlightMode.COMPASS -> Triple(
            AppIcons.Compass,
            "${rt.azimuthAngle.toInt()}°",
            "目标 ${uiState.compassTargetAzimuth.toInt()}°"
        )
        FlashlightMode.SOS -> Triple(AppIcons.SOS, uiState.morseText.ifBlank { "SOS" }, "摩斯电码")
        FlashlightMode.STROBE -> Triple(AppIcons.Strobe, "${uiState.strobeHz.toInt()} Hz", "定格频闪")
        FlashlightMode.PRESS -> Triple(
            AppIcons.Press,
            if (rt.smoothBrightness > 0.05f) "衰减中" else "按压发光",
            "保持 ${uiState.pressHoldTimeMs}ms · 衰减 ${uiState.pressDecayTimeMs}ms"
        )
        FlashlightMode.NORMAL -> {
            val pct = "${(rt.smoothBrightness * 100f).roundToInt()}%"
            val levelText = when {
                uiState.maxTorchStrengthLevel > 1 && rt.currentTorchLevel > 0 ->
                    "物理级数 ${rt.currentTorchLevel}/${uiState.maxTorchStrengthLevel}"
                uiState.isTorchSupported && uiState.maxTorchStrengthLevel <= 1 ->
                    "硬件仅支持双态 · 点此微调"
                else -> "上下滑动无级调光"
            }
            Triple(AppIcons.FlashlightOn, pct, levelText)
        }
    }

    Box(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .animateContentSize()
            .clip(CircleShape)
            .background(DarkSurface.copy(alpha = 0.72f))
            .border(1.dp, DarkSurfaceVariant, CircleShape)
            .clickable { onOpenModeParams() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = textValue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "($label)",
                fontSize = 11.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            // 使用三横杠推子微调图标，一眼区分右上角齿轮全局设置
            Icon(
                imageVector = AppIcons.Tune,
                contentDescription = "模式参数微调",
                tint = NeonGold.copy(alpha = 0.85f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun ScreenFallbackBanner() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(DarkSurface.copy(alpha = 0.88f))
                .border(1.dp, NeonGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = AppIcons.FlashlightOn,
                contentDescription = null,
                tint = NeonGold,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "未检测到后置闪光灯 · 已自动启用屏幕高亮度补光",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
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
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceVariant),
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

private fun toneBaseColor(tone: ScreenLightTone): Color = when (tone) {
    ScreenLightTone.AMBER -> Color(0xFFFFF6E0)
    ScreenLightTone.DAYLIGHT -> Color(0xFFFFFFFF)
    ScreenLightTone.RED_NIGHT -> Color(0xFFD92B2B)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
