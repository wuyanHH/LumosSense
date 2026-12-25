package com.example.lumossense.data.torch

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 手电筒物理调光映射曲线枚举
 *
 * 用于适配不同 Android 13+ / OriginOS 7 机型暴露的物理调光级数差异：
 * - [ADAPTIVE]：低档位（<=10级）采用线性映射消除暗部死区；高档位（>10级）采用温和 Gamma 1.45 柔滑过渡。
 * - [PERCEPTUAL]：采用人眼感知 Gamma 1.6 曲线，暗部微光过渡更细腻，降低低亮刺眼感。
 * - [LINEAR]：1:1 跟随系统/OriginOS 硬件物理步进，不做非线性压缩。
 */
enum class DimmingCurve(val title: String, val subtitle: String) {
    ADAPTIVE("智能自适应", "低档位线性均匀，高级数无级柔滑过渡"),
    PERCEPTUAL("人眼感知", "暗部微光过渡更细腻，降低低亮刺眼感"),
    LINEAR("硬件线性", "1:1 跟随系统/OriginOS 硬件物理步进")
}

/**
 * 归一化亮度 [0.0f, 1.0f] 与 Android 13+ 物理闪光灯强度等级 [1, maxStrengthLevel] 之间的纯函数双向映射器
 *
 * 无 Android 框架依赖，便于 JVM 单元测试完整覆盖边界与对称性。
 */
object TorchBrightnessMapper {
    /**
     * 物理 LED 起亮死区阈值：低于或等于该值时物理闪光灯熄灭（由屏幕柔和补光接管）
     */
    const val MIN_HARDWARE_BRIGHTNESS = 0.02f

    /**
     * 计算当前曲线与硬件最大级数下的幂指数
     */
    private fun gammaFor(maxStrengthLevel: Int, curve: DimmingCurve): Double = when (curve) {
        DimmingCurve.LINEAR -> 1.0
        DimmingCurve.PERCEPTUAL -> 1.6
        DimmingCurve.ADAPTIVE -> if (maxStrengthLevel <= 10) 1.0 else 1.45
    }

    /**
     * 将归一化亮度 [brightness] 映射为硬件物理强度等级 [1, maxStrengthLevel]
     *
     * 使用 [roundToInt] 替代向下取整 `.toInt()`，避免 99% 亮度即掉档以及低亮区过度堆叠。
     */
    fun brightnessToLevel(
        brightness: Float,
        maxStrengthLevel: Int,
        curve: DimmingCurve = DimmingCurve.ADAPTIVE
    ): Int {
        if (maxStrengthLevel <= 1) return 1

        val clamped = brightness.coerceIn(MIN_HARDWARE_BRIGHTNESS, 1.0f)
        val normalized = ((clamped - MIN_HARDWARE_BRIGHTNESS) / (1.0f - MIN_HARDWARE_BRIGHTNESS)).coerceIn(0.0f, 1.0f)
        val gamma = gammaFor(maxStrengthLevel, curve)
        val curved = if (gamma == 1.0) normalized else normalized.toDouble().pow(gamma).toFloat()
        return ((curved * (maxStrengthLevel - 1)).roundToInt() + 1).coerceIn(1, maxStrengthLevel)
    }

    /**
     * 将外部（如 OriginOS 7 控制中心无级滑块）回调的物理强度等级 [level] 反向换算为 UI 归一化亮度 [0.05f, 1.0f]
     */
    fun levelToBrightness(
        level: Int,
        maxStrengthLevel: Int,
        curve: DimmingCurve = DimmingCurve.ADAPTIVE
    ): Float {
        if (maxStrengthLevel <= 1) return 1.0f

        val clampedLevel = level.coerceIn(1, maxStrengthLevel)
        val curved = ((clampedLevel - 1).toFloat() / (maxStrengthLevel - 1).toFloat()).coerceIn(0.0f, 1.0f)
        val gamma = gammaFor(maxStrengthLevel, curve)
        val normalized = if (gamma == 1.0) curved else curved.toDouble().pow(1.0 / gamma).toFloat()
        val brightness = MIN_HARDWARE_BRIGHTNESS + normalized * (1.0f - MIN_HARDWARE_BRIGHTNESS)
        return brightness.coerceIn(0.05f, 1.0f)
    }
}
