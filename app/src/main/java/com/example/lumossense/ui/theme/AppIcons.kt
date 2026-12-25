package com.example.lumossense.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.example.lumossense.viewmodel.FlashlightMode

/**
 * LumosSense 统一精密仪器风格线性图标库（14 枚全量矢量图标）
 *
 * 视觉规范：
 * - 画布尺寸：24 × 24 dp，光学安全区严格控制在 [2, 22] 范围内
 * - 统一风格：纯几何单线描边 (Monoline Outline)，消除实心与空心混搭的割裂感
 * - 统一线宽：1.85 dp，端点与转角统一为 Round，确保 14dp ~ 52dp 任意缩放清晰锐利
 */
object AppIcons {
    private const val STROKE_WIDTH = 1.85f
    private val ICON_BRUSH = SolidColor(Color.White)

    private inline fun buildIcon(
        name: String,
        crossinline block: PathBuilder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = ICON_BRUSH,
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block
            )
        }.build()
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = cx + r, y1 = cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = cx - r, y1 = cy)
    }

    // 1. 常规手电：极简战术手电筒轮廓 + 顶部三向聚光射线 + 开关刻线
    val FlashlightOn: ImageVector by lazy {
        buildIcon("FlashlightOn") {
            // 灯头与筒身一体化轮廓
            moveTo(7.5f, 6.5f)
            lineTo(16.5f, 6.5f)
            lineTo(16.5f, 9f)
            lineTo(14.5f, 11f)
            lineTo(14.5f, 19.5f)
            arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 13f, y1 = 21f)
            lineTo(11f, 21f)
            arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 9.5f, y1 = 19.5f)
            lineTo(9.5f, 11f)
            lineTo(7.5f, 9f)
            close()
            // 顶部三向聚光射线
            moveTo(12f, 2.5f); lineTo(12f, 4f)
            moveTo(6.5f, 3.2f); lineTo(7.7f, 4.4f)
            moveTo(17.5f, 3.2f); lineTo(16.3f, 4.4f)
            // 筒身中置开关刻线
            moveTo(12f, 13.5f); lineTo(12f, 15.8f)
        }
    }

    // 2. 光能手电：几何太阳光核 + 8 向等距射线
    val Solar: ImageVector by lazy {
        buildIcon("Solar") {
            circle(12f, 12f, 4f)
            // 正交四向
            moveTo(12f, 2.8f); lineTo(12f, 5.2f)
            moveTo(12f, 18.8f); lineTo(12f, 21.2f)
            moveTo(2.8f, 12f); lineTo(5.2f, 12f)
            moveTo(18.8f, 12f); lineTo(21.2f, 12f)
            // 45° 四向
            moveTo(5.5f, 5.5f); lineTo(7.2f, 7.2f)
            moveTo(16.8f, 16.8f); lineTo(18.5f, 18.5f)
            moveTo(18.5f, 5.5f); lineTo(16.8f, 7.2f)
            moveTo(7.2f, 16.8f); lineTo(5.5f, 18.5f)
        }
    }

    // 3. 风能手电：三段错落平衡的空气动力学涡旋流线
    val Wind: ImageVector by lazy {
        buildIcon("Wind") {
            // 上层回旋气流
            moveTo(3f, 8.5f)
            lineTo(14.5f, 8.5f)
            arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, x1 = 12.2f, y1 = 5f)
            // 中层主风道
            moveTo(2.5f, 12.5f)
            lineTo(18.5f, 12.5f)
            arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 16.2f, y1 = 16f)
            // 下层尾流
            moveTo(4.5f, 16.5f)
            lineTo(11f, 16.5f)
            arcTo(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 9.2f, y1 = 19.3f)
        }
    }

    // 4. 手摇手电：圆角机身轮廓 + 对称双层动能震荡弧
    val Shake: ImageVector by lazy {
        buildIcon("Shake") {
            // 居中圆角手机机身 (8.5..15.5, 3.5..20.5)
            moveTo(10.3f, 3.5f)
            lineTo(13.7f, 3.5f)
            arcTo(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 15.5f, y1 = 5.3f)
            lineTo(15.5f, 18.7f)
            arcTo(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 13.7f, y1 = 20.5f)
            lineTo(10.3f, 20.5f)
            arcTo(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 8.5f, y1 = 18.7f)
            lineTo(8.5f, 5.3f)
            arcTo(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 10.3f, y1 = 3.5f)
            close()
            // 底部指示横条
            moveTo(11f, 17.8f); lineTo(13f, 17.8f)
            // 左侧对称动能波
            moveTo(5.6f, 8f)
            arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 5.6f, y1 = 16f)
            moveTo(3.2f, 10f)
            arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 3.2f, y1 = 14f)
            // 右侧对称动能波
            moveTo(18.4f, 8f)
            arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 18.4f, y1 = 16f)
            moveTo(20.8f, 10f)
            arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 20.8f, y1 = 14f)
        }
    }

    // 5. 按压手电：机械微动开关剖面 + 垂直下压指示箭头
    val Press: ImageVector by lazy {
        buildIcon("Press") {
            // 底座基准面
            moveTo(4f, 19.5f); lineTo(20f, 19.5f)
            // 开关壳体
            moveTo(6.5f, 19.5f)
            lineTo(6.5f, 16.5f)
            arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 8f, y1 = 15f)
            lineTo(16f, 15f)
            arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 17.5f, y1 = 16.5f)
            lineTo(17.5f, 19.5f)
            // 可按压键帽
            moveTo(9f, 15f)
            lineTo(9f, 12.5f)
            arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 10.5f, y1 = 11f)
            lineTo(13.5f, 11f)
            arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 15f, y1 = 12.5f)
            lineTo(15f, 15f)
            // 顶部向下按压箭头
            moveTo(12f, 3.5f); lineTo(12f, 8.2f)
            moveTo(9.2f, 5.8f); lineTo(12f, 8.5f); lineTo(14.8f, 5.8f)
        }
    }

    // 6. 俯仰姿态：航空人工地平仪外环 + 水平翼标与俯仰阶梯
    val Pitch: ImageVector by lazy {
        buildIcon("Pitch") {
            circle(12f, 12f, 9f)
            // 左右水平翼基准线
            moveTo(4.8f, 12f); lineTo(8.8f, 12f)
            moveTo(15.2f, 12f); lineTo(19.2f, 12f)
            // 上下俯仰刻度线
            moveTo(9.5f, 8.5f); lineTo(14.5f, 8.5f)
            moveTo(9.5f, 15.5f); lineTo(14.5f, 15.5f)
            // 中心姿态准心
            circle(12f, 12f, 1f)
        }
    }

    // 7. 指南针：精密罗盘外圈 + 45° 菱形磁针 + 中轴枢点
    val Compass: ImageVector by lazy {
        buildIcon("Compass") {
            circle(12f, 12f, 9f)
            // 45° 对称菱形指针
            moveTo(15.6f, 8.4f)
            lineTo(13.6f, 13.6f)
            lineTo(8.4f, 15.6f)
            lineTo(10.4f, 10.4f)
            close()
            // 中轴枢点
            circle(12f, 12f, 0.8f)
        }
    }

    // 8. SOS 求救：信标发射塔 + 双层对称广播波纹
    val SOS: ImageVector by lazy {
        buildIcon("SOS") {
            // 顶部发射信标核
            circle(12f, 8.5f, 1.5f)
            // 中轴与三角支撑塔架
            moveTo(12f, 10f); lineTo(12f, 20f)
            moveTo(8.5f, 20f); lineTo(12f, 13.5f); lineTo(15.5f, 20f)
            moveTo(9.8f, 17.5f); lineTo(14.2f, 17.5f)
            // 内圈对称广播弧
            moveTo(8f, 5.5f)
            arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 8f, y1 = 11.5f)
            moveTo(16f, 5.5f)
            arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 16f, y1 = 11.5f)
            // 外圈对称广播弧
            moveTo(5f, 3.5f)
            arcTo(8f, 8f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 5f, y1 = 13.5f)
            moveTo(19f, 3.5f)
            arcTo(8f, 8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 19f, y1 = 13.5f)
        }
    }

    // 9. 定格频闪：锐利线性闪电核心 + 错位定格光栅线
    val Strobe: ImageVector by lazy {
        buildIcon("Strobe") {
            moveTo(13.2f, 3f)
            lineTo(6.2f, 13f)
            lineTo(11.8f, 13f)
            lineTo(10.8f, 21f)
            lineTo(17.8f, 11f)
            lineTo(12.2f, 11f)
            close()
            // 频闪同步光栅
            moveTo(3f, 7.5f); lineTo(5.5f, 7.5f)
            moveTo(18.5f, 16.5f); lineTo(21f, 16.5f)
        }
    }

    // 10. 电源主开关：标准 IEC 60417 几何圆弧 + 顶部通电触针
    val Power: ImageVector by lazy {
        buildIcon("Power") {
            moveTo(12f, 3f); lineTo(12f, 11.5f)
            moveTo(17.2f, 7.2f)
            arcTo(7.8f, 7.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 6.8f, y1 = 7.2f)
        }
    }

    // 11. 设置：严格居中于 (12, 12) 的 6 齿精密仪器齿轮
    val Settings: ImageVector by lazy {
        buildIcon("Settings") {
            // 严格围绕 (12, 12) 旋转对称的 6 齿轮廓（修复旧版中心偏移至 13.03 的几何缺陷）
            moveTo(10.09f, 3.00f)
            lineTo(13.91f, 3.00f)
            lineTo(14.36f, 5.52f)
            lineTo(16.44f, 6.71f)
            lineTo(18.84f, 5.75f)
            lineTo(20.75f, 9.05f)
            lineTo(18.80f, 10.80f)
            lineTo(18.80f, 13.20f)
            lineTo(20.75f, 14.95f)
            lineTo(18.84f, 18.25f)
            lineTo(16.44f, 17.29f)
            lineTo(14.36f, 18.48f)
            lineTo(13.91f, 21.00f)
            lineTo(10.09f, 21.00f)
            lineTo(9.64f, 18.48f)
            lineTo(7.56f, 17.29f)
            lineTo(5.16f, 18.25f)
            lineTo(3.25f, 14.95f)
            lineTo(5.20f, 13.20f)
            lineTo(5.20f, 10.80f)
            lineTo(3.25f, 9.05f)
            lineTo(5.16f, 5.75f)
            lineTo(7.56f, 6.71f)
            lineTo(9.64f, 5.52f)
            close()
            // 严格居中的中轴圆孔
            circle(12f, 12f, 2.8f)
        }
    }

    // 12. 关闭：对称几何叉号
    val Close: ImageVector by lazy {
        buildIcon("Close") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    // 13. 历史更新记录：逆时针圆弧箭头 + 指针
    val History: ImageVector by lazy {
        buildIcon("History") {
            moveTo(4f, 12f)
            arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, x1 = 5.45f, y1 = 7.41f)
            moveTo(4.2f, 4.2f); lineTo(4.8f, 8f); lineTo(8.6f, 7.4f)
            moveTo(12f, 7.5f); lineTo(12f, 12f); lineTo(15.2f, 13.8f)
        }
    }

    // 14. 参数微调滑块：三条精密推子（用于区分模式微调入口与全局设置）
    val Tune: ImageVector by lazy {
        buildIcon("Tune") {
            moveTo(4f, 7f); lineTo(13.5f, 7f)
            moveTo(17.5f, 7f); lineTo(20f, 7f)
            circle(15.5f, 7f, 2f)
            moveTo(4f, 12f); lineTo(6.5f, 12f)
            moveTo(10.5f, 12f); lineTo(20f, 12f)
            circle(8.5f, 12f, 2f)
            moveTo(4f, 17f); lineTo(12.5f, 17f)
            moveTo(16.5f, 17f); lineTo(20f, 17f)
            circle(14.5f, 17f, 2f)
        }
    }

    // 15. 极简向上展开箭头（用于底部悬浮控制坞指示可点击/上滑展开全部玩法）
    val ChevronUp: ImageVector by lazy {
        buildIcon("ChevronUp") {
            moveTo(7f, 14.5f)
            lineTo(12f, 9.5f)
            lineTo(17f, 14.5f)
        }
    }

    // 16. 极简向右箭头（用于设置页扁平导航入口行）
    val ChevronRight: ImageVector by lazy {
        buildIcon("ChevronRight") {
            moveTo(9.5f, 7f)
            lineTo(14.5f, 12f)
            lineTo(9.5f, 17f)
        }
    }

    /**
     * 统一模式到图标的单一数据源映射，避免在多个 UI 组件中重复维护
     */
    fun forMode(mode: FlashlightMode): ImageVector = when (mode) {
        FlashlightMode.NORMAL -> FlashlightOn
        FlashlightMode.SOLAR -> Solar
        FlashlightMode.WIND -> Wind
        FlashlightMode.SHAKE -> Shake
        FlashlightMode.PRESS -> Press
        FlashlightMode.PITCH -> Pitch
        FlashlightMode.COMPASS -> Compass
        FlashlightMode.SOS -> SOS
        FlashlightMode.STROBE -> Strobe
    }
}
