package com.example.lumossense.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.CyanAccent
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted

/**
 * 旗舰级触感能量电源核心大按钮
 *
 * 核心动效与交互：
 * 1. 动能光晕：手电筒点亮时，按钮周围激活动态脉冲呼吸能量环；
 * 2. 触觉震动：点按、长按、按压模式均触发系统级触觉震动反馈；
 * 3. 模式适配：按压模式显示触觉按键，其余模式显示电源总开关与百分比亮度。
 *
 * @param isPowerOn 当前手电电源开关状态
 * @param smoothBrightness 60FPS 平滑插值后的当前实际输出亮度
 * @param isPressMode 是否处于按压手电模式
 * @param onClick 开关点击回调
 * @param onPressTrigger 按压手电触发回调
 */
@Composable
fun PowerButton(
    isPowerOn: Boolean,
    smoothBrightness: Float,
    isPressMode: Boolean = false,
    onClick: () -> Unit = {},
    onPressTrigger: () -> Unit = {},
    modifier: Modifier = Modifier
) {

    val haptic = LocalHapticFeedback.current
    val glowAlpha = if (smoothBrightness > 0.01f) smoothBrightness.coerceIn(0.2f, 0.95f) else 0f
    
    val scaleFactor by animateFloatAsState(
        targetValue = if (smoothBrightness > 0.05f) 1.05f else 1.0f,
        animationSpec = tween(durationMillis = 180),
        label = "powerButtonScale"
    )

    // 呼吸光晕微动动画
    val infiniteTransition = rememberInfiniteTransition(label = "powerHaloTransition")
    val breathingPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathingPulse"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(240.dp)
            .drawBehind {
                if (glowAlpha > 0.01f) {
                    val currentPulse = if (smoothBrightness > 0.1f) breathingPulse else 1.0f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonGold.copy(alpha = (glowAlpha * 0.75f).coerceIn(0f, 0.85f)),
                                CyanAccent.copy(alpha = (glowAlpha * 0.35f).coerceIn(0f, 0.45f)),
                                Color.Transparent
                            ),
                            center = center,
                            radius = (size.minDimension / 2f) * currentPulse
                        ),
                        radius = (size.minDimension / 2f) * scaleFactor * currentPulse
                    )
                }
            }
    ) {
        Box(
            modifier = Modifier
                .size(175.dp)
                .background(DarkSurfaceVariant.copy(alpha = 0.6f), CircleShape)
                .border(
                    width = 2.dp,
                    color = if (smoothBrightness > 0.05f) NeonGold.copy(alpha = 0.85f) else DarkSurfaceVariant,
                    shape = CircleShape
                )
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(152.dp)
                .scale(scaleFactor)
                .clip(CircleShape)
                .background(
                    brush = if (smoothBrightness > 0.05f) {
                        Brush.radialGradient(
                            colors = listOf(
                                NeonGold,
                                Color(0xFFE5A100),
                                DarkSurface
                            )
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(
                                DarkSurfaceVariant,
                                DarkSurface
                            )
                        )
                    }
                )
                .pointerInput(isPressMode) {
                    detectTapGestures(
                        onPress = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isPressMode) {
                                onPressTrigger()
                            }
                        },
                        onTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isPressMode) {
                                onPressTrigger()
                            } else {
                                onClick()
                            }
                        }
                    )
                }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (isPressMode) AppIcons.Press else AppIcons.Power,
                    contentDescription = "Power",
                    tint = if (smoothBrightness > 0.05f) DarkBackground else TextMuted,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isPressMode) {
                        if (smoothBrightness > 0.05f) "衰减中" else "按压发光"
                    } else {
                        if (isPowerOn) "${(smoothBrightness * 100).toInt()}%" else "点击开启"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = if (smoothBrightness > 0.05f) DarkBackground else TextMuted
                )
            }
        }
    }
}

