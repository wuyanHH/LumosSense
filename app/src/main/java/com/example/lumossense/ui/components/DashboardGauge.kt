package com.example.lumossense.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.lumossense.ui.theme.CyanAccent
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import kotlin.math.cos
import kotlin.math.sin

/**
 * 极客级发光精密多刻度环形能量仪 (SensorEnergyRing)
 *
 * 围绕中央电源按钮外圈渲染，专门用于 [SOLAR] / [WIND] / [SHAKE] 等连续传感器模式，
 * 直观可视化实时光强、声压气流或手摇动能的蓄能进度与 25 条外圈分度刻度。
 */
@Composable
fun SensorEnergyRing(
    valueRatio: Float,
    accentColor: Color = NeonGold,
    modifier: Modifier = Modifier.size(276.dp)
) {
    val animatedRatio by animateFloatAsState(
        targetValue = valueRatio.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sensorEnergyRatio"
    )

    Canvas(modifier = modifier) {
        val strokeWidth = 6.dp.toPx()
        val inset = 16.dp.toPx()
        val radius = (size.minDimension - strokeWidth - inset * 2f) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        // 1. 背景弧轨（240° 跨度：150° ~ 390°）
        drawArc(
            color = DarkSurfaceVariant.copy(alpha = 0.72f),
            startAngle = 150f,
            sweepAngle = 240f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // 2. 25 条精密外圈刻度线
        val tickRadius = radius + 11.dp.toPx()
        for (i in 0..24) {
            val tickRatio = i / 24f
            val angleDeg = 150f + 240f * tickRatio
            val rad = Math.toRadians(angleDeg.toDouble())
            val isMajor = (i % 6 == 0)
            val isMedium = (i % 3 == 0)
            val lineLen = if (isMajor) 7.dp.toPx() else if (isMedium) 4.5.dp.toPx() else 2.5.dp.toPx()
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()

            val isLit = tickRatio <= animatedRatio && animatedRatio > 0.01f
            val tickColor = if (isLit) {
                if (isMajor) accentColor else CyanAccent.copy(alpha = 0.85f)
            } else {
                if (isMajor) TextMuted.copy(alpha = 0.55f) else DarkSurfaceVariant.copy(alpha = 0.85f)
            }

            drawLine(
                color = tickColor,
                start = Offset(center.x + (tickRadius - lineLen) * cosR, center.y + (tickRadius - lineLen) * sinR),
                end = Offset(center.x + tickRadius * cosR, center.y + tickRadius * sinR),
                strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx()
            )
        }

        // 3. 前景动态渐变弧与尖端追踪光球
        if (animatedRatio > 0.01f) {
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to accentColor.copy(alpha = 0.78f),
                    0.45f to accentColor,
                    0.85f to CyanAccent,
                    1.0f to Color.White
                ),
                startAngle = 150f,
                sweepAngle = 240f * animatedRatio,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            val currentAngleRad = Math.toRadians((150f + 240f * animatedRatio).toDouble())
            val headPos = Offset(
                (center.x + radius * cos(currentAngleRad)).toFloat(),
                (center.y + radius * sin(currentAngleRad)).toFloat()
            )
            drawCircle(
                color = Color.White,
                radius = (strokeWidth / 2f) + 2.dp.toPx(),
                center = headPos
            )
            drawCircle(
                color = accentColor,
                radius = (strokeWidth / 2f),
                center = headPos
            )
        }
    }
}
