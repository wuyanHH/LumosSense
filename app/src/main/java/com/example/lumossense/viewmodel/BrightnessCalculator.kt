package com.example.lumossense.viewmodel

import kotlin.math.abs

/**
 * 各玩法模式的纯数学亮度映射与时序计算器
 *
 * 将核心公式从 ViewModel 与传感器中彻底解耦，确保：
 * 1. 用户自定义的上下限阈值 100% 生效（不被硬编码归一化比例覆盖）；
 * 2. 0°/360° 罗盘环绕角度差与按压长按保持/衰减逻辑准确可测；
 * 3. 无 Android 框架依赖，支持快速 JVM 单元测试覆盖。
 */
object BrightnessCalculator {

    /**
     * 计算光能模式目标亮度
     */
    fun calculateSolarTarget(
        lux: Float,
        minLux: Float,
        maxLux: Float,
        inverted: Boolean,
        cap: Float
    ): Float {
        val safeSpan = (maxLux - minLux).coerceAtLeast(1f)
        val ratio = ((lux - minLux) / safeSpan).coerceIn(0f, 1f)
        val mapped = if (inverted) 1.0f - ratio else if (lux < minLux) 0f else ratio
        return mapped * cap.coerceIn(0f, 1f)
    }

    /**
     * 计算风能模式输入能量比率 [0.0f, 1.0f]
     * 完全尊重用户自定义 [minDb] ~ [maxDb] 区间，不再叠加硬编码上限覆盖。
     */
    fun calculateWindInput(
        db: Float,
        minDb: Float,
        maxDb: Float
    ): Float {
        if (db < minDb) return 0f
        val safeSpan = (maxDb - minDb).coerceAtLeast(1f)
        return ((db - minDb) / safeSpan).coerceIn(0f, 1f)
    }

    /**
     * 计算手摇模式输入能量比率 [0.0f, 1.0f]
     * 完全尊重用户自定义 [minG] ~ [maxG] 区间，不再叠加硬编码上限覆盖。
     */
    fun calculateShakeInput(
        gForce: Float,
        minG: Float,
        maxG: Float
    ): Float {
        if (gForce < minG) return 0f
        val safeSpan = (maxG - minG).coerceAtLeast(0.5f)
        return ((gForce - minG) / safeSpan).coerceIn(0f, 1f)
    }

    /**
     * 计算俯仰模式目标亮度：-10° 以下熄灭，+45° 以上满亮
     */
    fun calculatePitchTarget(
        pitchAngle: Float,
        cap: Float
    ): Float {
        if (pitchAngle <= -10f) return 0f
        val ratio = ((pitchAngle + 10f) / 55f).coerceIn(0f, 1f)
        return ratio * cap.coerceIn(0f, 1f)
    }

    /**
     * 计算指南针模式目标亮度：与目标方位角最短圆弧偏差 <= 45° 时线性增强
     */
    fun calculateCompassTarget(
        currentAzimuth: Float,
        targetAzimuth: Float,
        cap: Float
    ): Float {
        val normCurrent = ((currentAzimuth % 360f) + 360f) % 360f
        val normTarget = ((targetAzimuth % 360f) + 360f) % 360f
        var diff = abs(normCurrent - normTarget)
        if (diff > 180f) diff = 360f - diff
        val ratio = (1.0f - (diff / 45f)).coerceIn(0f, 1f)
        return ratio * cap.coerceIn(0f, 1f)
    }

    /**
     * 计算原版「按压手电」脉冲包络因子 [0.0f, 1.0f]
     *
     * 手感完全还原 v1.0 原味：
     * - 按下后 [attackTimeMs]（默认 50ms）内极速线性冲高至 100%；
     * - 随后保持 [holdTimeMs] 毫秒满亮；
     * - 之后在 [decayTimeMs] 毫秒内按平方曲线优雅慢衰减至 0%。
     * 按住连发或多次轻按会不断刷新触发时间戳，自然续充高亮！
     */
    fun calculatePressPulseFactor(
        elapsedSinceTriggerMs: Long,
        holdTimeMs: Long,
        decayTimeMs: Long,
        attackTimeMs: Long = 50L
    ): Float {
        if (elapsedSinceTriggerMs < 0L) return 0f
        if (elapsedSinceTriggerMs < attackTimeMs) {
            return (elapsedSinceTriggerMs.toFloat() / attackTimeMs.toFloat()).coerceIn(0f, 1f)
        }
        if (elapsedSinceTriggerMs < attackTimeMs + holdTimeMs) {
            return 1.0f
        }
        val decayElapsed = (elapsedSinceTriggerMs - (attackTimeMs + holdTimeMs)).toFloat()
        val safeDecay = decayTimeMs.coerceAtLeast(1L).toFloat()
        val ratio = (1.0f - (decayElapsed / safeDecay)).coerceIn(0f, 1f)
        return ratio * ratio
    }
}
