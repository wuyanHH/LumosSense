package com.example.lumossense.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.lumossense.ui.theme.AmberOrange
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 旗舰级触感能量电源核心大按钮
 *
 * 优化亮点：
 * 1. 按需启动呼吸动画：仅在点亮态运行无限过渡，熄灭态零帧空转；
 * 2. 原味还原按压手电：按下即刻触发 [onPressTrigger] 脉冲亮起（按住不放期间每 120ms 轻柔续充，松手自然保持并慢衰减）；
 * 3. 增加弹性按压微缩放反馈 (`0.94f -> 1.0f`)，点击紧致顺滑。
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
    val scope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }

    val glowAlpha = if (smoothBrightness > 0.01f) smoothBrightness.coerceIn(0.2f, 0.95f) else 0f

    val scaleFactor by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            smoothBrightness > 0.05f -> 1.05f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "powerButtonScale"
    )

    val breathingPulse = if (smoothBrightness > 0.08f) {
        val infiniteTransition = rememberInfiniteTransition(label = "powerHaloTransition")
        val pulse by infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathingPulse"
        )
        pulse
    } else {
        1.0f
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(230.dp)
            .drawBehind {
                if (glowAlpha > 0.01f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonGold.copy(alpha = (glowAlpha * 0.72f).coerceIn(0f, 0.82f)),
                                AmberOrange.copy(alpha = (glowAlpha * 0.32f).coerceIn(0f, 0.42f)),
                                Color.Transparent
                            ),
                            center = center,
                            radius = (size.minDimension / 2f) * breathingPulse
                        ),
                        radius = (size.minDimension / 2f) * scaleFactor * breathingPulse
                    )
                }
            }
    ) {
        Box(
            modifier = Modifier
                .size(172.dp)
                .background(DarkSurfaceVariant.copy(alpha = 0.58f), CircleShape)
                .border(
                    width = 2.dp,
                    color = if (smoothBrightness > 0.05f) NeonGold.copy(alpha = 0.85f) else DarkSurfaceVariant,
                    shape = CircleShape
                )
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(148.dp)
                .scale(scaleFactor)
                .clip(CircleShape)
                .background(
                    brush = if (smoothBrightness > 0.05f) {
                        Brush.radialGradient(
                            colors = listOf(
                                NeonGold,
                                AmberOrange,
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
                            isPressed = true
                            if (isPressMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPressTrigger()
                                // 按住期间轻柔续充脉冲，松手即刻自然进入保持与慢衰减
                                val repeatJob = scope.launch {
                                    delay(160L)
                                    while (isPressed) {
                                        onPressTrigger()
                                        delay(120L)
                                    }
                                }
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    isPressed = false
                                    repeatJob.cancel()
                                }
                            } else {
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    isPressed = false
                                }
                            }
                        },
                        onTap = {
                            if (!isPressMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onClick()
                            }
                        }
                    )
                }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (isPressMode) AppIcons.Press else AppIcons.Power,
                    contentDescription = "Power",
                    tint = if (smoothBrightness > 0.05f) DarkBackground else TextMuted,
                    modifier = Modifier.size(50.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isPressMode) {
                        if (smoothBrightness > 0.05f) "衰减中" else "按压发光"
                    } else {
                        if (isPowerOn) "${(smoothBrightness * 100f).roundToInt()}%" else "点击开启"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = if (smoothBrightness > 0.05f) DarkBackground else TextMuted
                )
            }
        }
    }
}

/**
 * 紧凑型仪器控制台电源开关胶囊
 * 专用于 [COMPASS] 与 [PITCH] 模式置于仪表盘下方，彻底解除中心遮挡。
 */
@Composable
fun CompactInstrumentPowerButton(
    isPowerOn: Boolean,
    smoothBrightness: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLit = smoothBrightness > 0.05f
    val percent = (smoothBrightness * 100f).roundToInt()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(
                if (isLit) {
                    Brush.horizontalGradient(listOf(NeonGold, AmberOrange))
                } else {
                    Brush.horizontalGradient(listOf(DarkSurfaceVariant, DarkSurface))
                }
            )
            .border(
                width = 1.dp,
                color = if (isLit) NeonGold else DarkSurfaceVariant,
                shape = CircleShape
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 24.dp, vertical = 11.dp)
    ) {
        Icon(
            imageVector = AppIcons.Power,
            contentDescription = "电源开关",
            tint = if (isLit) DarkBackground else if (isPowerOn) NeonGold else TextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = when {
                isLit -> "照明中 · $percent%"
                isPowerOn -> "待机等待触发"
                else -> "点击开启手电"
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isLit) DarkBackground else TextPrimary
        )
    }
}
