package com.example.lumossense.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.CyanAccent
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import kotlin.math.cos
import kotlin.math.sin

/**
 * 极客级发光精密多刻度环形仪表盘
 *
 * 核心特性：
 * 1. 240° 宽广发光动力弧轨，配合 Spring 无超调弹簧动态阻尼；
 * 2. 25 条精密外圈刻度分划线 (含主刻度、中刻度与微刻度)；
 * 3. 动态高能尖端发光追踪光球与流光渐变。
 *
 * @param valueRatio 仪表盘填充比率 [0.0f, 1.0f]
 * @param displayValue 主数值文案 (如 "240 Lux")
 * @param label 主标签名 (如 "环境光强")
 * @param subLabel 副状态或提示说明
 * @param accentColor 主题强调色
 */
@Composable
fun DashboardGauge(
    valueRatio: Float,       // 0.0f .. 1.0f
    displayValue: String,    // 例如 "240 Lux"
    label: String,           // 例如 "环境光强"
    subLabel: String = "",
    accentColor: Color = NeonGold,
    modifier: Modifier = Modifier
) {

    val animatedRatio by animateFloatAsState(
        targetValue = valueRatio.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "gaugeRatio"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(210.dp)
    ) {
        Canvas(modifier = Modifier.size(200.dp)) {
            val strokeWidth = 12.dp.toPx()
            val radius = (size.width - strokeWidth) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
            val arcSize = Size(radius * 2f, radius * 2f)

            // 1. 底层深色半透明圆盘衬底
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(DarkSurfaceVariant.copy(alpha = 0.3f), DarkSurface.copy(alpha = 0.8f)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // 2. 背景弧形 (240度跨度: 150° ~ 390°)
            drawArc(
                color = DarkSurfaceVariant.copy(alpha = 0.8f),
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // 3. 25 条精密外圈刻度线
            val tickRadius = radius + 10.dp.toPx()
            for (i in 0..24) {
                val tickRatio = i / 24f
                val angleDeg = 150f + 240f * tickRatio
                val rad = Math.toRadians(angleDeg.toDouble())
                val isMajor = (i % 6 == 0) // 0%, 25%, 50%, 75%, 100%
                val isMedium = (i % 3 == 0)
                val lineLen = if (isMajor) 7.dp.toPx() else if (isMedium) 4.5.dp.toPx() else 2.5.dp.toPx()

                val startP = Offset(
                    (center.x + (tickRadius - lineLen) * cos(rad)).toFloat(),
                    (center.y + (tickRadius - lineLen) * sin(rad)).toFloat()
                )
                val endP = Offset(
                    (center.x + tickRadius * cos(rad)).toFloat(),
                    (center.y + tickRadius * sin(rad)).toFloat()
                )

                val isLit = tickRatio <= animatedRatio
                val tickColor = if (isLit) {
                    if (isMajor) accentColor else CyanAccent.copy(alpha = 0.85f)
                } else {
                    if (isMajor) TextMuted.copy(alpha = 0.6f) else DarkSurfaceVariant
                }

                drawLine(
                    color = tickColor,
                    start = startP,
                    end = endP,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx()
                )
            }

            // 4. 前景动态渐变弧
            if (animatedRatio > 0.01f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to accentColor.copy(alpha = 0.8f),
                        0.4f to accentColor,
                        0.8f to CyanAccent,
                        1.0f to Color.White
                    ),
                    startAngle = 150f,
                    sweepAngle = 240f * animatedRatio,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // 当前数值尖端发光指示光球
                val currentAngleRad = Math.toRadians((150f + 240f * animatedRatio).toDouble())
                val headPos = Offset(
                    (center.x + radius * cos(currentAngleRad)).toFloat(),
                    (center.y + radius * sin(currentAngleRad)).toFloat()
                )
                drawCircle(
                    color = Color.White,
                    radius = (strokeWidth / 2f) + 1.5.dp.toPx(),
                    center = headPos
                )
                drawCircle(
                    color = accentColor,
                    radius = (strokeWidth / 2f) - 1.5.dp.toPx(),
                    center = headPos
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                color = TextMuted,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = displayValue,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = TextPrimary
            )
            if (subLabel.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subLabel,
                    fontSize = 11.sp,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

