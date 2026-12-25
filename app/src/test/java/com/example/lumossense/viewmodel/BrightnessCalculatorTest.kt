package com.example.lumossense.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [BrightnessCalculator] 核心映射公式与边界条件单元测试
 */
class BrightnessCalculatorTest {

    @Test
    fun `风能与手摇自定义上限阈值完全生效不被硬编码覆盖`() {
        // 用户将满亮上限调高至 88 dB 时，65 dB 不应被提前拉满
        val windRatio = BrightnessCalculator.calculateWindInput(db = 65f, minDb = 45f, maxDb = 88f)
        assertEquals(20f / 43f, windRatio, 0.001f)
        assertEquals(0f, BrightnessCalculator.calculateWindInput(db = 44f, minDb = 45f, maxDb = 88f), 0.001f)
        assertEquals(1f, BrightnessCalculator.calculateWindInput(db = 90f, minDb = 45f, maxDb = 88f), 0.001f)

        // 用户将手摇满亮阈值调高至 36 m/s² 时，20 m/s² 不应被旧的 18f 提前拉满
        val shakeRatio = BrightnessCalculator.calculateShakeInput(gForce = 20f, minG = 6f, maxG = 36f)
        assertEquals(14f / 30f, shakeRatio, 0.001f)
        assertEquals(0f, BrightnessCalculator.calculateShakeInput(gForce = 5f, minG = 6f, maxG = 36f), 0.001f)
        assertEquals(1f, BrightnessCalculator.calculateShakeInput(gForce = 40f, minG = 6f, maxG = 36f), 0.001f)
    }

    @Test
    fun `光能模式支持正向与暗处反转`() {
        assertEquals(0f, BrightnessCalculator.calculateSolarTarget(10f, 20f, 600f, inverted = false, cap = 1f), 0.001f)
        assertEquals(1f, BrightnessCalculator.calculateSolarTarget(600f, 20f, 600f, inverted = false, cap = 1f), 0.001f)
        assertEquals(0.8f, BrightnessCalculator.calculateSolarTarget(10f, 20f, 600f, inverted = true, cap = 0.8f), 0.001f)
        assertEquals(0f, BrightnessCalculator.calculateSolarTarget(650f, 20f, 600f, inverted = true, cap = 0.8f), 0.001f)
    }

    @Test
    fun `指南针正确处理 0 度与 360 度跨零点最短夹角`() {
        assertEquals(1f, BrightnessCalculator.calculateCompassTarget(359f, 359f, 1f), 0.001f)
        // 350° 到 10° 最短夹角为 20°
        val expected = 1f - (20f / 45f)
        assertEquals(expected, BrightnessCalculator.calculateCompassTarget(350f, 10f, 1f), 0.001f)
        assertEquals(0f, BrightnessCalculator.calculateCompassTarget(180f, 0f, 1f), 0.001f)
    }

    @Test
    fun `手压发电储能支持反复充能叠加与保持后平滑衰减`() {
        // 连续 3 次按压逐步充能叠加并钳位至 1.0
        val e1 = BrightnessCalculator.calculatePressChargeAdd(0f)
        assertEquals(0.36f, e1, 0.001f)
        val e2 = BrightnessCalculator.calculatePressChargeAdd(e1)
        assertEquals(0.72f, e2, 0.001f)
        val e3 = BrightnessCalculator.calculatePressChargeAdd(e2)
        assertEquals(1.0f, e3, 0.001f)

        // 保持期内能量不衰减
        assertEquals(
            0.72f,
            BrightnessCalculator.calculatePressDecayStep(0.72f, elapsedSinceLastPressMs = 300L, holdTimeMs = 500L, decayTimeMs = 1500L, deltaMs = 16L),
            0.001f
        )

        // 超过保持期后按帧间隔放电下降
        val decayed = BrightnessCalculator.calculatePressDecayStep(
            currentEnergy = 0.72f,
            elapsedSinceLastPressMs = 800L,
            holdTimeMs = 500L,
            decayTimeMs = 1500L,
            deltaMs = 30L
        )
        assertEquals(true, decayed < 0.72f && decayed > 0f)

        // 能量为 0 时保持为 0
        assertEquals(
            0f,
            BrightnessCalculator.calculatePressDecayStep(0f, elapsedSinceLastPressMs = 1000L, holdTimeMs = 500L, decayTimeMs = 1500L, deltaMs = 16L),
            0.001f
        )
    }
}
