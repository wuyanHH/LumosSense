package com.example.lumossense.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.CyanAccent
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import kotlin.math.roundToInt

/**
 * 航空陀螺仪级俯仰姿态地平仪表盘 (Attitude Horizon Indicator)
 *
 * 核心特性：
 * 1. 360° 外部微度分划刻度圈；
 * 2. +60° 到 -60° 航空标准梯级俯仰阶梯线 (Pitch Ladder)；
 * 3. 固定中心飞机姿态参考十字基准十字架与水平翼；
 * 4. 抬头角度实时发光徽标胶囊。
 *
 * @param pitchAngle 实时俯仰角 [-90°, +90°]
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun PitchGaugeView(
    pitchAngle: Float,
    modifier: Modifier = Modifier.size(290.dp)
) {

    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = size.width / 2f - 4.dp.toPx()
        val isLit = pitchAngle > 0f

        // 1. 外部高精陀螺仪外壳盘面
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DarkSurfaceVariant.copy(alpha = 0.6f),
                    DarkSurface.copy(alpha = 0.9f),
                    Color.Black.copy(alpha = 0.95f)
                ),
                center = center,
                radius = outerRadius
            ),
            radius = outerRadius,
            center = center
        )

        // 外圆环
        drawCircle(
            color = if (isLit) NeonGold.copy(alpha = 0.8f) else DarkSurfaceVariant,
            radius = outerRadius,
            center = center,
            style = Stroke(width = if (isLit) 2.5.dp.toPx() else 1.5.dp.toPx())
        )

        // 2. 外部 360° 姿态参考微刻度 (每 30° 一大刻度，每 10° 一小刻度)
        for (deg in 0 until 360 step 10) {
            val rad = Math.toRadians(deg.toDouble() - 90.0)
            val isMajor = (deg % 30 == 0)
            val lineLen = if (isMajor) 7.dp.toPx() else 3.5.dp.toPx()
            val startP = Offset(
                (center.x + (outerRadius - lineLen) * kotlin.math.cos(rad)).toFloat(),
                (center.y + (outerRadius - lineLen) * kotlin.math.sin(rad)).toFloat()
            )
            val endP = Offset(
                (center.x + outerRadius * kotlin.math.cos(rad)).toFloat(),
                (center.y + outerRadius * kotlin.math.sin(rad)).toFloat()
            )
            drawLine(
                color = if (isMajor) (if (isLit) NeonGold.copy(alpha = 0.7f) else TextMuted.copy(alpha = 0.5f)) else TextMuted.copy(alpha = 0.25f),
                start = startP,
                end = endP,
                strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
            )
        }

        // 3. 航空俯仰阶梯标尺 (+60°, +30°, 0°, -30°, -60°)
        val ladderRungs = listOf(60f, 45f, 30f, 15f, 0f, -15f, -30f, -45f, -60f)
        val clampedPitch = pitchAngle.coerceIn(-90f, 90f)
        val scaleRadius = outerRadius - 28.dp.toPx()

        for (rung in ladderRungs) {
            // 当前梯级相对中心游标的位置
            val relativeDiff = rung - clampedPitch
            val yOffset = center.y - (relativeDiff / 90f) * scaleRadius

            // 只在圆盘可视范围内绘制
            if (yOffset in (center.y - scaleRadius)..(center.y + scaleRadius)) {
                val isZero = (rung == 0f)
                val isMajor = (rung % 30f == 0f)
                val rungHalfWidth = if (isZero) 36.dp.toPx() else if (isMajor) 22.dp.toPx() else 14.dp.toPx()
                val rungColor = if (isZero) {
                    if (isLit) NeonGold else CyanAccent
                } else if (rung > 0) {
                    NeonGold.copy(alpha = 0.6f)
                } else {
                    TextMuted.copy(alpha = 0.45f)
                }

                // 绘制左侧横线与右侧横线 (中央留空给飞机姿态基准)
                drawLine(
                    color = rungColor,
                    start = Offset(center.x - rungHalfWidth, yOffset),
                    end = Offset(center.x - 12.dp.toPx(), yOffset),
                    strokeWidth = if (isZero) 2.5.dp.toPx() else 1.5.dp.toPx()
                )
                drawLine(
                    color = rungColor,
                    start = Offset(center.x + 12.dp.toPx(), yOffset),
                    end = Offset(center.x + rungHalfWidth, yOffset),
                    strokeWidth = if (isZero) 2.5.dp.toPx() else 1.5.dp.toPx()
                )

                // 阶梯两端小弯折脚 (标准航空地平仪符号)
                if (!isZero && isMajor) {
                    val hookDir = if (rung > 0) 4.dp.toPx() else -4.dp.toPx()
                    drawLine(
                        color = rungColor,
                        start = Offset(center.x - rungHalfWidth, yOffset),
                        end = Offset(center.x - rungHalfWidth, yOffset + hookDir),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = rungColor,
                        start = Offset(center.x + rungHalfWidth, yOffset),
                        end = Offset(center.x + rungHalfWidth, yOffset + hookDir),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    // 绘制阶梯角度文字
                    val label = "${rung.toInt()}°"
                    val labelLayout = textMeasurer.measure(
                        text = label,
                        style = TextStyle(
                            color = rungColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    drawText(
                        textLayoutResult = labelLayout,
                        topLeft = Offset(
                            center.x + rungHalfWidth + 3.dp.toPx(),
                            yOffset - labelLayout.size.height / 2f
                        )
                    )
                }
            }
        }

        // 4. 固定中心飞机姿态参考十字架 (Fixed Aircraft Attitude Symbol)
        val aircraftColor = if (isLit) NeonGold else CyanAccent
        // 左水平翼
        drawLine(
            color = aircraftColor,
            start = Offset(center.x - 55.dp.toPx(), center.y),
            end = Offset(center.x - 22.dp.toPx(), center.y),
            strokeWidth = 3.dp.toPx()
        )
        drawLine(
            color = aircraftColor,
            start = Offset(center.x - 22.dp.toPx(), center.y),
            end = Offset(center.x - 22.dp.toPx(), center.y + 7.dp.toPx()),
            strokeWidth = 3.dp.toPx()
        )
        // 右水平翼
        drawLine(
            color = aircraftColor,
            start = Offset(center.x + 22.dp.toPx(), center.y),
            end = Offset(center.x + 55.dp.toPx(), center.y),
            strokeWidth = 3.dp.toPx()
        )
        drawLine(
            color = aircraftColor,
            start = Offset(center.x + 22.dp.toPx(), center.y),
            end = Offset(center.x + 22.dp.toPx(), center.y + 7.dp.toPx()),
            strokeWidth = 3.dp.toPx()
        )
        // 中心发光瞄准点
        drawCircle(
            color = aircraftColor,
            radius = 3.dp.toPx(),
            center = center
        )

        // 5. 顶部姿态角度读数胶囊
        val angleStr = "${pitchAngle.roundToInt()}°"
        val angleLayout = textMeasurer.measure(
            text = angleStr,
            style = TextStyle(
                color = if (isLit) NeonGold else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
        )
        drawText(
            textLayoutResult = angleLayout,
            topLeft = Offset(
                center.x - angleLayout.size.width / 2f,
                center.y - outerRadius + 8.dp.toPx()
            )
        )
    }
}

