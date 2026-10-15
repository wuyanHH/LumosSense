package com.example.lumossense.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.components.CompassGaugeView
import com.example.lumossense.ui.components.ModeGridListSheet
import com.example.lumossense.ui.components.ModeNavigationBar
import com.example.lumossense.ui.components.ModeSettingsSheet
import com.example.lumossense.ui.components.PitchGaugeView
import com.example.lumossense.ui.components.PowerButton
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightViewModel

/**
 * 趣味手电筒主交互大屏
 *
 * 核心动效与视觉特性：
 * 1. 沉浸式透明状态栏动态适配，避免刘海/挖孔遮挡；
 * 2. 屏幕光晕同频联动渲染：手电筒开启时柔和辐射金蓝粒子漫反射；
 * 3. 核心表盘与操作按钮无缝无生硬切换 ([AnimatedContent] + 缩放淡入淡出)；
 * 4. 标题与状态提示自适应平滑动画 ([animateContentSize])。
 */
@Composable
fun MainScreen(
    viewModel: FlashlightViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startAudioListeningIfPermitted()
        }
    }

    LaunchedEffect(state.selectedMode, state.isPowerOn) {
        if (state.selectedMode == FlashlightMode.WIND && state.isPowerOn) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    var isFullModeSheetVisible by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBackground,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBackground.copy(alpha = 0.85f))
                    .border(
                        width = 1.dp,
                        color = DarkSurfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
            ) {
                ModeNavigationBar(
                    selectedMode = state.selectedMode,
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
                .drawBehind {
                    if (state.isScreenLightEnabled && state.smoothBrightness > 0.01f) {
                        val alpha = (state.smoothBrightness * 0.45f).coerceIn(0f, 0.6f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    NeonGold.copy(alpha = alpha),
                                    NeonGold.copy(alpha = alpha * 0.3f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.7f
                            )
                        )
                    }
                }
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                TopHeaderSection(
                    mode = state.selectedMode,
                    onOpenSettings = { viewModel.openSettingsSheet() }
                )

                Spacer(modifier = Modifier.weight(1f))

                // 中央核心视效区：通过 AnimatedContent 实现多模式间如丝顺滑的跨形态动效切换
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = state.selectedMode,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(280)) + scaleIn(initialScale = 0.92f, animationSpec = tween(280)))
                                .togetherWith(fadeOut(animationSpec = tween(200)) + scaleOut(targetScale = 0.94f, animationSpec = tween(200)))
                        },
                        label = "centerVisualTransition"
                    ) { targetMode ->
                        Box(contentAlignment = Alignment.Center) {
                            when (targetMode) {
                                FlashlightMode.COMPASS -> {
                                    CompassGaugeView(
                                        currentAzimuth = state.azimuthAngle,
                                        targetAzimuth = state.compassTargetAzimuth,
                                        modifier = Modifier.size(310.dp)
                                    )
                                }
                                FlashlightMode.PITCH -> {
                                    PitchGaugeView(
                                        pitchAngle = state.pitchAngle,
                                        modifier = Modifier.size(285.dp)
                                    )
                                }
                                else -> {}
                            }

                            // 永远居中的触感电源核心按钮
                            PowerButton(
                                isPowerOn = state.isPowerOn,
                                smoothBrightness = state.smoothBrightness,
                                isPressMode = (targetMode == FlashlightMode.PRESS),
                                onClick = { viewModel.togglePower() },
                                onPressTrigger = { viewModel.triggerPress() }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SensorValueDisplayCapsule(
                        state = state,
                        onClick = { viewModel.openSettingsSheet() }
                    )
                }

                Spacer(modifier = Modifier.weight(1.2f))
            }
        }

        if (state.isSettingsSheetOpen) {
            ModeSettingsSheet(
                state = state,
                viewModel = viewModel,
                onDismiss = { viewModel.closeSettingsSheet() }
            )
        }

        ModeGridListSheet(
            isVisible = isFullModeSheetVisible,
            currentMode = state.selectedMode,
            onModeSelect = { viewModel.selectMode(it) },
            onDismiss = { isFullModeSheetVisible = false }
        )
    }
}

@Composable
private fun TopHeaderSection(
    mode: FlashlightMode,
    onOpenSettings: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 16.dp, bottom = 12.dp, start = 20.dp, end = 16.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "趣味手电筒",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                color = NeonGold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            
            // 模式标题平滑滑入淡入切换
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    (slideInVertically { height -> height / 2 } + fadeIn(animationSpec = tween(220)))
                        .togetherWith(slideOutVertically { height -> -height / 2 } + fadeOut(animationSpec = tween(160)))
                },
                label = "headerTextTransition"
            ) { targetMode ->
                Column {
                    Text(
                        text = targetMode.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = targetMode.description,
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .clip(CircleShape)
                .background(DarkSurfaceVariant.copy(alpha = 0.6f))
                .border(1.dp, DarkSurfaceVariant, CircleShape)
        ) {
            Icon(
                imageVector = AppIcons.Settings,
                contentDescription = "Settings",
                tint = NeonGold,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}


@Composable
private fun SensorValueDisplayCapsule(
    state: com.example.lumossense.viewmodel.FlashlightUiState,
    onClick: () -> Unit
) {
    if (state.isFlippedDown) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(DarkSurface.copy(alpha = 0.85f))
                .border(1.dp, NeonGold.copy(alpha = 0.8f), CircleShape)
                .clickable { onClick() }
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    color = NeonGold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "(已自动熄灭，拿起恢复)",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
        }
        return
    }

    val (icon, textValue, label) = when (state.selectedMode) {
        FlashlightMode.SOLAR -> Triple(AppIcons.Solar, "${state.solarLux.toInt()} Lux", if (state.solarInverted) "暗处补光" else "光强响应")
        FlashlightMode.WIND -> Triple(AppIcons.Wind, "${state.windDb.toInt()} dB", "对着麦克风吹气")
        FlashlightMode.SHAKE -> Triple(AppIcons.Shake, String.format("%.1f m/s²", state.shakeGForce), "加速度手摇")
        FlashlightMode.PITCH -> Triple(AppIcons.Pitch, "${state.pitchAngle.toInt()}°", "俯仰角度 (仰亮俯灭)")
        FlashlightMode.COMPASS -> Triple(AppIcons.Compass, "${state.azimuthAngle.toInt()}°", "目标: ${state.compassTargetAzimuth.toInt()}°")
        FlashlightMode.SOS -> Triple(AppIcons.SOS, state.morseText, "摩斯自定义文本")
        FlashlightMode.STROBE -> Triple(AppIcons.Strobe, "${state.strobeHz.toInt()} Hz", "定格高频频闪")
        else -> Triple(AppIcons.FlashlightOn, "${(state.smoothBrightness * 100).toInt()}%", "当前输出亮度")
    }

    Box(
        modifier = Modifier
            .animateContentSize()
            .clip(CircleShape)
            .background(DarkSurface.copy(alpha = 0.7f))
            .border(1.dp, DarkSurfaceVariant, CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                color = TextPrimary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "($label)",
                fontSize = 11.sp,
                color = TextMuted
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = AppIcons.Settings,
                contentDescription = "Adjust",
                tint = TextMuted,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

