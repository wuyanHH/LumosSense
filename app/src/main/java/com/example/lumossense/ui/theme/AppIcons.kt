package com.example.lumossense.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {
    // 1. 常规手电筒图标 (Tactical Torch with Head Bezel & Focused Beam Cone)
    val FlashlightOn: ImageVector by lazy {
        ImageVector.Builder(
            name = "FlashlightOn",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 筒身与灯头
            path(fill = SolidColor(Color.White)) {
                // 灯头外沿
                moveTo(7f, 3f)
                lineTo(17f, 3f)
                lineTo(15.5f, 6.5f)
                lineTo(14.5f, 7f)
                lineTo(14.5f, 20f)
                curveTo(14.5f, 21.1f, 13.6f, 22f, 12.5f, 22f)
                lineTo(11.5f, 22f)
                curveTo(10.4f, 22f, 9.5f, 21.1f, 9.5f, 20f)
                lineTo(9.5f, 7f)
                lineTo(8.5f, 6.5f)
                close()
            }
            // 防滑纹与聚光发光点
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round
            ) {
                // 顶部聚光发散光束
                moveTo(12f, 1f); lineTo(12f, 2f)
                moveTo(6.5f, 1.5f); lineTo(8f, 2.5f)
                moveTo(17.5f, 1.5f); lineTo(16f, 2.5f)
                // 筒身防滑纹路
                moveTo(10.5f, 11f); lineTo(13.5f, 11f)
                moveTo(10.5f, 14f); lineTo(13.5f, 14f)
                moveTo(10.5f, 17f); lineTo(13.5f, 17f)
            }
        }.build()
    }

    // 2. 光能手电图标 (Solar Energy Sun Core & 8 Radiant Flare Beams)
    val Solar: ImageVector by lazy {
        ImageVector.Builder(
            name = "Solar",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 太阳核心光核
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 7.5f)
                curveTo(9.51f, 7.5f, 7.5f, 9.51f, 7.5f, 12f)
                curveTo(7.5f, 14.49f, 9.51f, 16.5f, 12f, 16.5f)
                curveTo(14.49f, 16.5f, 16.5f, 14.49f, 16.5f, 12f)
                curveTo(16.5f, 9.51f, 14.49f, 7.5f, 12f, 7.5f)
                close()
            }
            // 8 向高能辐射光束
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                // 正交十字光芒
                moveTo(12f, 2f); lineTo(12f, 4.8f)
                moveTo(12f, 19.2f); lineTo(12f, 22f)
                moveTo(2f, 12f); lineTo(4.8f, 12f)
                moveTo(19.2f, 12f); lineTo(22f, 12f)
                // 45度斜向光芒
                moveTo(4.93f, 4.93f); lineTo(6.91f, 6.91f)
                moveTo(17.09f, 17.09f); lineTo(19.07f, 19.07f)
                moveTo(19.07f, 4.93f); lineTo(17.09f, 6.91f)
                moveTo(6.91f, 17.09f); lineTo(4.93f, 19.07f)
            }
        }.build()
    }

    // 3. 风能手电吹气图标 (Aerodynamic Airflow Gust Wave Vortex)
    val Wind: ImageVector by lazy {
        ImageVector.Builder(
            name = "Wind",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // 上层吹气流线
                moveTo(2.5f, 6.5f)
                lineTo(14.5f, 6.5f)
                curveTo(16.4f, 6.5f, 18f, 5.1f, 18f, 3.5f)
                curveTo(18f, 1.9f, 16.4f, 1.5f, 15f, 1.5f)
                curveTo(13.6f, 1.5f, 12.8f, 2.5f, 13f, 3.5f)

                // 中层强脉冲主风道
                moveTo(1.5f, 12f)
                lineTo(17.5f, 12f)
                curveTo(19.4f, 12f, 21.5f, 13.4f, 21.5f, 15.5f)
                curveTo(21.5f, 17.6f, 19.4f, 19f, 17.5f, 19f)
                curveTo(15.6f, 19f, 14.5f, 17.8f, 14.8f, 16.2f)

                // 下层微风气流
                moveTo(3.5f, 17.5f)
                lineTo(10.5f, 17.5f)
                curveTo(12f, 17.5f, 13.5f, 18.6f, 13.5f, 20.2f)
                curveTo(13.5f, 21.8f, 12f, 22.5f, 10.8f, 22.5f)
            }
        }.build()
    }

    // 4. 手摇手电摇晃图标 (Mobile Kinetic Acceleration & Oscillation Shockwaves)
    val Shake: ImageVector by lazy {
        ImageVector.Builder(
            name = "Shake",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 手机主结构
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 4f)
                curveTo(8.5f, 2.9f, 9.4f, 2f, 10.5f, 2f)
                lineTo(13.5f, 2f)
                curveTo(14.6f, 2f, 15.5f, 2.9f, 15.5f, 4f)
                lineTo(15.5f, 20f)
                curveTo(15.5f, 21.1f, 14.6f, 22f, 13.5f, 22f)
                lineTo(10.5f, 22f)
                curveTo(9.4f, 22f, 8.5f, 21.1f, 8.5f, 20f)
                close()
            }
            // 听筒与 Home 指示
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(11f, 4.5f); lineTo(13f, 4.5f)
                moveTo(11.5f, 19.5f); lineTo(12.5f, 19.5f)
            }
            // 两侧加速度冲击震荡弧波 (G-Force Waves)
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                // 左侧震荡波
                moveTo(5f, 7.5f); curveTo(3.8f, 9.5f, 3.8f, 14.5f, 5f, 16.5f)
                moveTo(2f, 9.5f); curveTo(1.2f, 11f, 1.2f, 13f, 2f, 14.5f)
                // 右侧震荡波
                moveTo(19f, 7.5f); curveTo(20.2f, 9.5f, 20.2f, 14.5f, 19f, 16.5f)
                moveTo(22f, 9.5f); curveTo(22.8f, 11f, 22.8f, 13f, 22f, 14.5f)
            }
        }.build()
    }

    // 5. 按压手电图标 (Tactile Push Switch with Haptic Pressure Impulse Arcs)
    val Press: ImageVector by lazy {
        ImageVector.Builder(
            name = "Press",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 按压核心按键
            path(fill = SolidColor(Color.White)) {
                moveTo(7f, 10f)
                curveTo(7f, 7.24f, 9.24f, 5f, 12f, 5f)
                curveTo(14.76f, 5f, 17f, 7.24f, 17f, 10f)
                lineTo(17f, 14f)
                curveTo(17f, 16.76f, 14.76f, 19f, 12f, 19f)
                curveTo(9.24f, 19f, 7f, 16.76f, 7f, 14f)
                close()
            }
            // 顶部向下按压指示箭头与触觉脉冲弧
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // 垂直向下按压力度线
                moveTo(12f, 1.5f); lineTo(12f, 4f)
                // 两侧向内按压压力冲击波
                moveTo(3.5f, 12f); curveTo(4.5f, 9.5f, 4.5f, 14.5f, 3.5f, 12f)
                moveTo(2f, 8.5f); curveTo(4f, 12f, 4f, 12f, 2f, 15.5f)
                moveTo(20.5f, 8.5f); curveTo(18.5f, 12f, 18.5f, 12f, 20.5f, 15.5f)
                // 底部基座弹簧托盘
                moveTo(6f, 21.5f); lineTo(18f, 21.5f)
            }
        }.build()
    }

    // 6. 俯仰姿态图标 (Aeronautical Horizon & Gyro Attitude Gauge Indicator)
    val Pitch: ImageVector by lazy {
        ImageVector.Builder(
            name = "Pitch",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 外圈姿态刻度圆环
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
            }
            // 航空地平线与俯仰标尺 (Horizon Line & Pitch Wings)
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                // 左翼水平线
                moveTo(4.5f, 12f); lineTo(8.5f, 12f)
                // 右翼水平线
                moveTo(15.5f, 12f); lineTo(19.5f, 12f)
                // 上俯仰阶梯 (+30°)
                moveTo(9.5f, 8f); lineTo(14.5f, 8f)
                // 下俯仰阶梯 (-30°)
                moveTo(9.5f, 16f); lineTo(14.5f, 16f)
            }
            // 中心姿态十字瞄准点
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 10.5f)
                lineTo(13.5f, 12f)
                lineTo(12f, 13.5f)
                lineTo(10.5f, 12f)
                close()
            }
        }.build()
    }

    // 7. 指南针手电图标 (Nautical Compass Rose with 8-Point Star Needle)
    val Compass: ImageVector by lazy {
        ImageVector.Builder(
            name = "Compass",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 罗盘外刻度圈
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
            }
            // 北极指针 (实心高光针)
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 4f)
                lineTo(14.5f, 12f)
                lineTo(12f, 10.5f)
                lineTo(9.5f, 12f)
                close()
            }
            // 南极指针 (空心轮廓针)
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20f)
                lineTo(14.5f, 12f)
                lineTo(12f, 13.5f)
                lineTo(9.5f, 12f)
                close()
            }
            // 中心枢纽固定螺栓
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 11f)
                curveTo(11.45f, 11f, 11f, 11.45f, 11f, 12f)
                curveTo(11f, 12.55f, 11.45f, 13f, 12f, 13f)
                curveTo(12.55f, 13f, 13f, 12.55f, 13f, 12f)
                curveTo(13f, 11.45f, 12.55f, 11f, 12f, 11f)
                close()
            }
        }.build()
    }

    // 8. SOS 求救信号图标 (Emergency Signal Tower with Morse Dots & Dashes Pulse)
    val SOS: ImageVector by lazy {
        ImageVector.Builder(
            name = "SOS",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 中央救援发射塔台与求救信号核
            path(fill = SolidColor(Color.White)) {
                // 顶部发射天线球
                moveTo(12f, 3f)
                curveTo(10.9f, 3f, 10f, 3.9f, 10f, 5f)
                curveTo(10f, 5.7f, 10.4f, 6.3f, 11f, 6.7f)
                lineTo(10.5f, 14f)
                lineTo(13.5f, 14f)
                lineTo(13f, 6.7f)
                curveTo(13.6f, 6.3f, 14f, 5.7f, 14f, 5f)
                curveTo(14f, 3.9f, 13.1f, 3f, 12f, 3f)
                close()
            }
            // 塔身三角支撑架
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 13f); lineTo(7f, 21.5f)
                moveTo(12f, 13f); lineTo(17f, 21.5f)
                moveTo(8.5f, 18f); lineTo(15.5f, 18f)
            }
            // 摩斯电码声光广播脉冲弧 (. . . - - - . . .)
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                // 内圈短点波 (Dot)
                moveTo(7.5f, 4.5f); curveTo(6.5f, 5.8f, 6.5f, 8.2f, 7.5f, 9.5f)
                moveTo(16.5f, 4.5f); curveTo(17.5f, 5.8f, 17.5f, 8.2f, 16.5f, 9.5f)
                // 外圈长划波 (Dash)
                moveTo(4f, 2.5f); curveTo(2f, 5f, 2f, 9.5f, 4f, 12f)
                moveTo(20f, 2.5f); curveTo(22f, 5f, 22f, 9.5f, 20f, 12f)
            }
        }.build()
    }

    // 9. 定格爆闪脉冲图标 (High-Frequency Strobe Photon Pulse Discharge Emitter)
    val Strobe: ImageVector by lazy {
        ImageVector.Builder(
            name = "Strobe",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 高能闪电频闪脉冲核心
            path(fill = SolidColor(Color.White)) {
                moveTo(13.5f, 1.5f)
                lineTo(6.5f, 12f)
                lineTo(11.5f, 12f)
                lineTo(9.5f, 22.5f)
                lineTo(17.5f, 10.5f)
                lineTo(12.5f, 10.5f)
                close()
            }
            // 四向高速频闪定格光栅 (Strobe Blades)
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(2f, 6f); lineTo(5f, 6f)
                moveTo(2f, 17f); lineTo(5f, 17f)
                moveTo(19f, 6f); lineTo(22f, 6f)
                moveTo(19f, 17f); lineTo(22f, 17f)
            }
        }.build()
    }

    // 电源按钮图标
    val Power: ImageVector by lazy {
        ImageVector.Builder(
            name = "Power",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round
            ) {
                // 顶部垂直通电触针
                moveTo(12f, 2.5f); lineTo(12f, 11.5f)
                // 270度优雅开机圆弧环
                moveTo(17.65f, 5.85f)
                curveTo(19.7f, 7.35f, 21f, 9.8f, 21f, 12.5f)
                curveTo(21f, 17.2f, 17f, 21f, 12f, 21f)
                curveTo(7f, 21f, 3f, 17.2f, 3f, 12.5f)
                curveTo(3f, 9.8f, 4.3f, 7.35f, 6.35f, 5.85f)
            }
        }.build()
    }

    val Settings: ImageVector by lazy {
        ImageVector.Builder(
            name = "Settings",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19.14f, 12.94f)
                curveTo(19.18f, 12.63f, 19.2f, 12.32f, 19.2f, 12f)
                curveTo(19.2f, 11.68f, 19.18f, 11.37f, 19.14f, 11.06f)
                lineTo(21.16f, 9.48f)
                lineTo(19.26f, 6.19f)
                lineTo(16.88f, 7.15f)
                curveTo(16.39f, 6.78f, 15.86f, 6.47f, 15.29f, 6.23f)
                lineTo(14.93f, 3.7f)
                lineTo(11.13f, 3.7f)
                lineTo(10.77f, 6.23f)
                curveTo(10.2f, 6.47f, 9.67f, 6.78f, 9.18f, 7.15f)
                lineTo(6.8f, 6.19f)
                lineTo(4.9f, 9.48f)
                lineTo(6.92f, 11.06f)
                curveTo(6.88f, 11.37f, 6.86f, 11.69f, 6.86f, 12f)
                curveTo(6.86f, 12.31f, 6.88f, 12.63f, 6.92f, 12.94f)
                lineTo(4.9f, 14.52f)
                lineTo(6.8f, 17.81f)
                lineTo(9.18f, 16.85f)
                curveTo(9.67f, 17.22f, 10.2f, 17.53f, 10.77f, 17.77f)
                lineTo(11.13f, 20.3f)
                lineTo(14.93f, 20.3f)
                lineTo(15.29f, 17.77f)
                curveTo(15.86f, 17.53f, 16.39f, 17.22f, 16.88f, 16.85f)
                lineTo(19.26f, 17.81f)
                lineTo(21.16f, 14.52f)
                close()
                moveTo(13.03f, 15.5f)
                curveTo(11.1f, 15.5f, 9.53f, 13.93f, 9.53f, 12f)
                curveTo(9.53f, 10.07f, 11.1f, 8.5f, 13.03f, 8.5f)
                curveTo(14.96f, 8.5f, 16.53f, 10.07f, 16.53f, 12f)
                curveTo(16.53f, 13.93f, 14.96f, 15.5f, 13.03f, 15.5f)
                close()
            }
        }.build()
    }

    val Close: ImageVector by lazy {
        ImageVector.Builder(
            name = "Close",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }.build()
    }

    // 历史更新记录图标
    val History: ImageVector by lazy {
        ImageVector.Builder(
            name = "History",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.05f, 13f)
                curveTo(3.55f, 17.5f, 7.37f, 21f, 12f, 21f)
                curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                curveTo(8.55f, 3f, 5.56f, 4.95f, 4.09f, 7.8f)
                moveTo(3f, 4f); lineTo(4f, 8f); lineTo(8f, 8f)
                moveTo(12f, 7f); lineTo(12f, 12f); lineTo(15.5f, 14f)
            }
        }.build()
    }

    // 检查更新图标
    val Update: ImageVector by lazy {
        ImageVector.Builder(
            name = "Update",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(8.07f, 21f, 4.77f, 18.47f, 3.49f, 14.93f)
                moveTo(3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                curveTo(15.93f, 3f, 19.23f, 5.53f, 20.51f, 9.07f)
                moveTo(21f, 4f); lineTo(21f, 9f); lineTo(16f, 9f)
                moveTo(3f, 20f); lineTo(3f, 15f); lineTo(8f, 15f)
            }
        }.build()
    }
}

