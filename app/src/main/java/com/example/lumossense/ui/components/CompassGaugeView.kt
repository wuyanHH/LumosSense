package com.example.lumossense.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import kotlin.math.sin

/**
 * 航海级精密旋转罗盘仪表盘 (Nautical Magnetic Compass View)
 *
 * 核心特性：
 * 1. 随设备物理指向 360° 动态旋转的航海罗盘盘面；
 * 2. 72 条高精分度刻度线与 12 个平行切线对齐的基数方位/度数文字；
 * 3. 经典红/银磁极针与目标锁定金色感应标；
 * 4. 旋转至预设方位角 15° 阈值内时触发对齐高能锁定光效。
 *
 * @param currentAzimuth 当前设备实际指向方位角 [0°, 360°)
 * @param targetAzimuth 预设触发手电探照的目标方位角 [0°, 360°)
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun CompassGaugeView(
    currentAzimuth: Float,
    targetAzimuth: Float,
    modifier: Modifier = Modifier.size(310.dp)
) {

    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = size.width / 2f - 4.dp.toPx()
        val textRadius = outerRadius - 16.dp.toPx()
        val needleMaxRadius = outerRadius - 28.dp.toPx() // 指针收缩在内圈，绝不遮挡刻度

        val diff = abs(currentAzimuth - targetAzimuth)
        val isAligned = diff < 15f || diff > 345f

        // 1. 最外围高奢黑金金属圆环
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(DarkSurfaceVariant, DarkSurface, Color.Black),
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

        // 2. 随当前方位旋转的 360° 罗盘盘面
        rotate(-currentAzimuth, pivot = center) {

            // A. 绘制 72 条高精度刻度线
            for (i in 0 until 72) {
                val angleDeg = i * 5f
                val rad = Math.toRadians(angleDeg.toDouble() - 90.0)

                val isMajor = (i % 6 == 0) // 每 30° 一大刻度
                val isMedium = (i % 3 == 0) // 每 15° 一中刻度
                val lineLen = if (isMajor) 10.dp.toPx() else if (isMedium) 6.dp.toPx() else 4.dp.toPx()

                val startP = Offset(
                    (center.x + (outerRadius - lineLen) * cos(rad)).toFloat(),
                    (center.y + (outerRadius - lineLen) * sin(rad)).toFloat()
                )
                val endP = Offset(
                    (center.x + outerRadius * cos(rad)).toFloat(),
                    (center.y + outerRadius * sin(rad)).toFloat()
                )

                val strokeColor = if (isMajor) {
                    if (i == 0) Color(0xFFFF3B30) else NeonGold
                } else if (isMedium) {
                    TextPrimary.copy(alpha = 0.8f)
                } else {
                    TextMuted.copy(alpha = 0.35f)
                }

                drawLine(
                    color = strokeColor,
                    start = startP,
                    end = endP,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx()
                )
            }

            // B. 绘制切线平行的 12 个方位/度数数字 (N, 30°, 60°, E, 120°, 150°, S, 210°, 240°, W, 300°, 330°)
            val degreeLabels = listOf(
                "N" to 0f, "30°" to 30f, "60°" to 60f,
                "E" to 90f, "120°" to 120f, "150°" to 150f,
                "S" to 180f, "210°" to 210f, "240°" to 240f,
                "W" to 270f, "300°" to 300f, "330°" to 330f
            )

            for ((label, angle) in degreeLabels) {
                val rad = Math.toRadians(angle.toDouble() - 90.0)
                val textCenterOffset = Offset(
                    (center.x + textRadius * cos(rad)).toFloat(),
                    (center.y + textRadius * sin(rad)).toFloat()
                )

                val isCardinal = label in listOf("N", "E", "S", "W")
                val textColor = when (label) {
                    "N" -> Color(0xFFFF3B30)
                    "E", "S", "W" -> NeonGold
                    else -> TextMuted
                }

                val fontSize = if (isCardinal) 11.sp else 8.5.sp
                val fontWeight = if (isCardinal) FontWeight.Black else FontWeight.Bold

                val textLayoutResult = textMeasurer.measure(
                    text = label,
                    style = TextStyle(
                        color = textColor,
                        fontSize = fontSize,
                        fontWeight = fontWeight
                    )
                )

                // 核心关键点：围绕文字中心旋转 angle，使数字的基线与圆弧切线平行！
                rotate(angle, pivot = textCenterOffset) {
                    drawText(
                        textLayoutResult = textLayoutResult,
                        topLeft = Offset(
                            textCenterOffset.x - textLayoutResult.size.width / 2f,
                            textCenterOffset.y - textLayoutResult.size.height / 2f
                        )
                    )
                }
            }

            // C. 精工细线型指北/指南针极针 (仅在内圈延伸，绝不上移遮挡刻度)
            // 1. 北极 N 细针 (鲜红细长发光线条 + 细长尖头)
            val northNeedlePath = Path().apply {
                moveTo(center.x, center.y - needleMaxRadius) // 尖端 (止于刻度圈下方)
                lineTo(center.x - 3.5.dp.toPx(), center.y - (needleMaxRadius - 18.dp.toPx()))
                lineTo(center.x + 3.5.dp.toPx(), center.y - (needleMaxRadius - 18.dp.toPx()))
                close()
            }
            drawPath(path = northNeedlePath, color = Color(0xFFFF3B30))

            // 北极延伸主细线
            drawLine(
                color = Color(0xFFFF3B30),
                start = Offset(center.x, center.y - (needleMaxRadius - 18.dp.toPx())),
                end = Offset(center.x, center.y - 120.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )

            // 2. 南极 S 细针 (冷银线型指针)
            val southNeedlePath = Path().apply {
                moveTo(center.x, center.y + needleMaxRadius) // 尖端
                lineTo(center.x - 3.5.dp.toPx(), center.y + (needleMaxRadius - 18.dp.toPx()))
                lineTo(center.x + 3.5.dp.toPx(), center.y + (needleMaxRadius - 18.dp.toPx()))
                close()
            }
            drawPath(path = southNeedlePath, color = Color(0xFF8E8E93))

            // 南极延伸主细线
            drawLine(
                color = Color(0xFF8E8E93),
                start = Offset(center.x, center.y + (needleMaxRadius - 18.dp.toPx())),
                end = Offset(center.x, center.y + 120.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )

            // D. 目标发光方位指示扣 (Target Azimuth Spot)
            val targetRad = Math.toRadians(targetAzimuth.toDouble() - 90.0)
            val targetPos = Offset(
                (center.x + outerRadius * cos(targetRad)).toFloat(),
                (center.y + outerRadius * sin(targetRad)).toFloat()
            )
            drawCircle(
                color = NeonGold,
                radius = 4.dp.toPx(),
                center = targetPos
            )
        }

        // 3. 顶部固定主视角定位准星
        val pointerColor = if (isAligned) NeonGold else CyanAccent
        val topArrowPath = Path().apply {
            moveTo(center.x, center.y - outerRadius - 1.dp.toPx())
            lineTo(center.x - 6.dp.toPx(), center.y - outerRadius + 10.dp.toPx())
            lineTo(center.x + 6.dp.toPx(), center.y - outerRadius + 10.dp.toPx())
            close()
        }
        drawPath(path = topArrowPath, color = pointerColor)
    }
}
