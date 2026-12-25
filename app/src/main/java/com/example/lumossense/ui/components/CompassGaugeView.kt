package com.example.lumossense.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 航海级精密旋转罗盘仪表盘 (Nautical Magnetic Compass View)
 *
 * 优化亮点：
 * 1. 修复南北磁针延伸线方向笔误（由中心 14dp 正确延伸至箭头尾部，不再穿回箭头内部）；
 * 2. 预缓存 12 个方位/度数 [TextLayoutResult] 并复用 [Path] 对象，彻底消除 60FPS 旋转时的堆分配与 GC 抖动；
 * 3. 配合底部紧凑电源开关胶囊，完整展示罗盘中央双色磁针与实时度数。
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun CompassGaugeView(
    currentAzimuth: Float,
    targetAzimuth: Float,
    modifier: Modifier = Modifier.size(270.dp)
) {
    val textMeasurer = rememberTextMeasurer()

    // 预缓存 12 个方位文字测量结果
    val degreeLayouts = remember(textMeasurer) {
        val degreeLabels = listOf(
            "N" to 0f, "30°" to 30f, "60°" to 60f,
            "E" to 90f, "120°" to 120f, "150°" to 150f,
            "S" to 180f, "210°" to 210f, "240°" to 240f,
            "W" to 270f, "300°" to 300f, "330°" to 330f
        )
        degreeLabels.map { (label, angle) ->
            val isCardinal = label in listOf("N", "E", "S", "W")
            val textColor = when (label) {
                "N" -> Color(0xFFFF3B30)
                "E", "S", "W" -> NeonGold
                else -> TextMuted
            }
            val layout = textMeasurer.measure(
                text = label,
                style = TextStyle(
                    color = textColor,
                    fontSize = if (isCardinal) 12.sp else 8.5.sp,
                    fontWeight = if (isCardinal) FontWeight.Black else FontWeight.Bold
                )
            )
            Triple(layout, angle, label)
        }
    }

    // 复用 Path 实例，避免每帧分配对象
    val northNeedlePath = remember { Path() }
    val southNeedlePath = remember { Path() }
    val topArrowPath = remember { Path() }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = size.width / 2f - 4.dp.toPx()
        val textRadius = outerRadius - 18.dp.toPx()
        val needleMaxRadius = outerRadius - 32.dp.toPx()
        val needleBaseRadius = (needleMaxRadius - 16.dp.toPx()).coerceAtLeast(24.dp.toPx())
        val innerHubRadius = 18.dp.toPx()

        val rawDiff = abs(currentAzimuth - targetAzimuth)
        val shortestDiff = if (rawDiff > 180f) 360f - rawDiff else rawDiff
        val isAligned = shortestDiff <= 15f

        // 1. 黑金金属表盘底色
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(DarkSurfaceVariant.copy(alpha = 0.7f), DarkSurface, Color.Black),
                center = center,
                radius = outerRadius
            ),
            radius = outerRadius,
            center = center
        )

        drawCircle(
            color = if (isAligned) NeonGold else DarkSurfaceVariant,
            radius = outerRadius,
            center = center,
            style = Stroke(width = if (isAligned) 3.dp.toPx() else 1.5.dp.toPx())
        )

        // 2. 随当前方位反向旋转的 360° 罗盘盘面
        rotate(-currentAzimuth, pivot = center) {
            // A. 72 条精密刻度线
            for (i in 0 until 72) {
                val angleDeg = i * 5f
                val rad = Math.toRadians(angleDeg.toDouble() - 90.0)
                val isMajor = (i % 6 == 0)
                val isMedium = (i % 3 == 0)
                val lineLen = if (isMajor) 10.dp.toPx() else if (isMedium) 6.dp.toPx() else 3.5.dp.toPx()
                val cosR = cos(rad).toFloat()
                val sinR = sin(rad).toFloat()

                val strokeColor = if (isMajor) {
                    if (i == 0) Color(0xFFFF3B30) else NeonGold
                } else if (isMedium) {
                    TextPrimary.copy(alpha = 0.8f)
                } else {
                    TextMuted.copy(alpha = 0.35f)
                }

                drawLine(
                    color = strokeColor,
                    start = Offset(center.x + (outerRadius - lineLen) * cosR, center.y + (outerRadius - lineLen) * sinR),
                    end = Offset(center.x + outerRadius * cosR, center.y + outerRadius * sinR),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx()
                )
            }

            // B. 切线平行方位文字
            for ((layout, angle, _) in degreeLayouts) {
                val rad = Math.toRadians(angle.toDouble() - 90.0)
                val textCenter = Offset(
                    (center.x + textRadius * cos(rad)).toFloat(),
                    (center.y + textRadius * sin(rad)).toFloat()
                )
                rotate(angle, pivot = textCenter) {
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(
                            textCenter.x - layout.size.width / 2f,
                            textCenter.y - layout.size.height / 2f
                        )
                    )
                }
            }

            // C. 北极 N 红色磁针（修复延伸线坐标：由内环 hub 准确连向箭头底边）
            northNeedlePath.reset()
            northNeedlePath.moveTo(center.x, center.y - needleMaxRadius)
            northNeedlePath.lineTo(center.x - 4.5.dp.toPx(), center.y - needleBaseRadius)
            northNeedlePath.lineTo(center.x + 4.5.dp.toPx(), center.y - needleBaseRadius)
            northNeedlePath.close()
            drawPath(path = northNeedlePath, color = Color(0xFFFF3B30))
            drawLine(
                color = Color(0xFFFF3B30),
                start = Offset(center.x, center.y - innerHubRadius),
                end = Offset(center.x, center.y - needleBaseRadius),
                strokeWidth = 2.4.dp.toPx()
            )

            // D. 南极 S 冷银磁针（修复延伸线坐标：由内环 hub 准确连向箭头底边）
            southNeedlePath.reset()
            southNeedlePath.moveTo(center.x, center.y + needleMaxRadius)
            southNeedlePath.lineTo(center.x - 4.5.dp.toPx(), center.y + needleBaseRadius)
            southNeedlePath.lineTo(center.x + 4.5.dp.toPx(), center.y + needleBaseRadius)
            southNeedlePath.close()
            drawPath(path = southNeedlePath, color = Color(0xFF9AA0AA))
            drawLine(
                color = Color(0xFF9AA0AA),
                start = Offset(center.x, center.y + innerHubRadius),
                end = Offset(center.x, center.y + needleBaseRadius),
                strokeWidth = 2.4.dp.toPx()
            )

            // E. 目标发光方位指示扣
            val targetRad = Math.toRadians(targetAzimuth.toDouble() - 90.0)
            val targetPos = Offset(
                (center.x + outerRadius * cos(targetRad)).toFloat(),
                (center.y + outerRadius * sin(targetRad)).toFloat()
            )
            drawCircle(
                color = NeonGold.copy(alpha = 0.28f),
                radius = 9.dp.toPx(),
                center = targetPos
            )
            drawCircle(
                color = NeonGold,
                radius = 4.5.dp.toPx(),
                center = targetPos
            )
        }

        // 3. 中心精致表盘枢纽（展示实时方位角读数）
        drawCircle(
            color = DarkSurface,
            radius = innerHubRadius + 6.dp.toPx(),
            center = center
        )
        drawCircle(
            color = if (isAligned) NeonGold else DarkSurfaceVariant,
            radius = innerHubRadius + 6.dp.toPx(),
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        val centerDegLayout = textMeasurer.measure(
            text = "${currentAzimuth.roundToInt()}°",
            style = TextStyle(
                color = if (isAligned) NeonGold else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
        )
        drawText(
            textLayoutResult = centerDegLayout,
            topLeft = Offset(
                center.x - centerDegLayout.size.width / 2f,
                center.y - centerDegLayout.size.height / 2f
            )
        )

        // 4. 顶部固定主视角定位准星
        val pointerColor = if (isAligned) NeonGold else CyanAccent
        topArrowPath.reset()
        topArrowPath.moveTo(center.x, center.y - outerRadius - 1.dp.toPx())
        topArrowPath.lineTo(center.x - 6.dp.toPx(), center.y - outerRadius + 10.dp.toPx())
        topArrowPath.lineTo(center.x + 6.dp.toPx(), center.y - outerRadius + 10.dp.toPx())
        topArrowPath.close()
        drawPath(path = topArrowPath, color = pointerColor)
    }
}
