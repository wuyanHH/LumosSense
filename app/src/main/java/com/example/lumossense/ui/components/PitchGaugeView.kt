package com.example.lumossense.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 航空陀螺仪级俯仰姿态地平仪表盘 (Attitude Horizon Indicator)
 *
 * 优化亮点：
 * 1. 预缓存阶梯角度标签 [TextLayoutResult]，避免 60FPS 姿态更新时重复排版分配；
 * 2. 完整呈现 +60° ~ -60° 俯仰阶梯线与中心飞机姿态参考十字翼（配合外置紧凑按钮彻底零遮挡）。
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun PitchGaugeView(
    pitchAngle: Float,
    modifier: Modifier = Modifier.size(260.dp)
) {
    val textMeasurer = rememberTextMeasurer()
    val ladderRungs = remember { listOf(60f, 45f, 30f, 15f, 0f, -15f, -30f, -45f, -60f) }

    // 预缓存主阶梯标签，消除高频 Canvas 绘制时的文本测量分配
    val rungLabelLayouts = remember(textMeasurer) {
        ladderRungs.filter { it != 0f && it % 30f == 0f }.associateWith { rung ->
            textMeasurer.measure(
                text = "${rung.toInt()}°",
                style = TextStyle(
                    color = if (rung > 0f) NeonGold.copy(alpha = 0.72f) else TextMuted.copy(alpha = 0.6f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = size.width / 2f - 4.dp.toPx()
        val isLit = pitchAngle > -10f

        // 1. 外部高精陀螺仪外壳盘面
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DarkSurfaceVariant.copy(alpha = 0.55f),
                    DarkSurface.copy(alpha = 0.92f),
                    Color.Black.copy(alpha = 0.95f)
                ),
                center = center,
                radius = outerRadius
            ),
            radius = outerRadius,
            center = center
        )

        drawCircle(
            color = if (isLit) NeonGold.copy(alpha = 0.85f) else DarkSurfaceVariant,
            radius = outerRadius,
            center = center,
            style = Stroke(width = if (isLit) 2.5.dp.toPx() else 1.5.dp.toPx())
        )

        // 2. 外部 360° 姿态参考微刻度
        for (deg in 0 until 360 step 10) {
            val rad = Math.toRadians(deg.toDouble() - 90.0)
            val isMajor = (deg % 30 == 0)
            val lineLen = if (isMajor) 7.dp.toPx() else 3.5.dp.toPx()
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()
            drawLine(
                color = if (isMajor) {
                    if (isLit) NeonGold.copy(alpha = 0.7f) else TextMuted.copy(alpha = 0.5f)
                } else {
                    TextMuted.copy(alpha = 0.25f)
                },
                start = Offset(center.x + (outerRadius - lineLen) * cosR, center.y + (outerRadius - lineLen) * sinR),
                end = Offset(center.x + outerRadius * cosR, center.y + outerRadius * sinR),
                strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
            )
        }

        // 3. 航空俯仰阶梯标尺 (+60° ~ -60°)
        val clampedPitch = pitchAngle.coerceIn(-90f, 90f)
        val scaleRadius = outerRadius - 28.dp.toPx()

        for (rung in ladderRungs) {
            val relativeDiff = rung - clampedPitch
            val yOffset = center.y - (relativeDiff / 90f) * scaleRadius

            if (yOffset in (center.y - scaleRadius)..(center.y + scaleRadius)) {
                val isZero = (rung == 0f)
                val isMajor = (rung % 30f == 0f)
                val rungHalfWidth = if (isZero) 46.dp.toPx() else if (isMajor) 28.dp.toPx() else 18.dp.toPx()
                val rungColor = if (isZero) {
                    if (isLit) NeonGold else CyanAccent
                } else if (rung > 0f) {
                    NeonGold.copy(alpha = 0.65f)
                } else {
                    TextMuted.copy(alpha = 0.48f)
                }

                drawLine(
                    color = rungColor,
                    start = Offset(center.x - rungHalfWidth, yOffset),
                    end = Offset(center.x - 14.dp.toPx(), yOffset),
                    strokeWidth = if (isZero) 2.5.dp.toPx() else 1.5.dp.toPx()
                )
                drawLine(
                    color = rungColor,
                    start = Offset(center.x + 14.dp.toPx(), yOffset),
                    end = Offset(center.x + rungHalfWidth, yOffset),
                    strokeWidth = if (isZero) 2.5.dp.toPx() else 1.5.dp.toPx()
                )

                if (!isZero && isMajor) {
                    val hookDir = if (rung > 0f) 4.dp.toPx() else -4.dp.toPx()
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

                    rungLabelLayouts[rung]?.let { labelLayout ->
                        drawText(
                            textLayoutResult = labelLayout,
                            topLeft = Offset(
                                center.x + rungHalfWidth + 4.dp.toPx(),
                                yOffset - labelLayout.size.height / 2f
                            )
                        )
                    }
                }
            }
        }

        // 4. 固定中心飞机姿态参考十字架
        val aircraftColor = if (isLit) NeonGold else CyanAccent
        drawLine(
            color = aircraftColor,
            start = Offset(center.x - 58.dp.toPx(), center.y),
            end = Offset(center.x - 22.dp.toPx(), center.y),
            strokeWidth = 3.dp.toPx()
        )
        drawLine(
            color = aircraftColor,
            start = Offset(center.x - 22.dp.toPx(), center.y),
            end = Offset(center.x - 22.dp.toPx(), center.y + 8.dp.toPx()),
            strokeWidth = 3.dp.toPx()
        )
        drawLine(
            color = aircraftColor,
            start = Offset(center.x + 22.dp.toPx(), center.y),
            end = Offset(center.x + 58.dp.toPx(), center.y),
            strokeWidth = 3.dp.toPx()
        )
        drawLine(
            color = aircraftColor,
            start = Offset(center.x + 22.dp.toPx(), center.y),
            end = Offset(center.x + 22.dp.toPx(), center.y + 8.dp.toPx()),
            strokeWidth = 3.dp.toPx()
        )
        drawCircle(
            color = aircraftColor,
            radius = 3.5.dp.toPx(),
            center = center
        )

        // 5. 顶部实时姿态角度读数
        val angleStr = "${pitchAngle.roundToInt()}°"
        val angleLayout = textMeasurer.measure(
            text = angleStr,
            style = TextStyle(
                color = if (isLit) NeonGold else TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
        )
        drawText(
            textLayoutResult = angleLayout,
            topLeft = Offset(
                center.x - angleLayout.size.width / 2f,
                center.y - outerRadius + 10.dp.toPx()
            )
        )
    }
}
