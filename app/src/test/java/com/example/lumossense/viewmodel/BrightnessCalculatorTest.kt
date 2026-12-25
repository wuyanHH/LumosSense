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
    fun `按压模式按原版脉冲曲线冲高保持并平方衰减`() {
        // 冲高阶段 (25ms / 50ms)
        assertEquals(0.5f, BrightnessCalculator.calculatePressPulseFactor(25L, 500L, 1000L), 0.001f)
        // 高亮保持期 (50ms ~ 550ms)
        assertEquals(1.0f, BrightnessCalculator.calculatePressPulseFactor(50L, 500L, 1000L), 0.001f)
        assertEquals(1.0f, BrightnessCalculator.calculatePressPulseFactor(400L, 500L, 1000L), 0.001f)
        // 衰减过半 (50 + 500 + 500 = 1050ms) -> (1 - 0.5)^2 = 0.25
        assertEquals(0.25f, BrightnessCalculator.calculatePressPulseFactor(1050L, 500L, 1000L), 0.001f)
        // 衰减结束
        assertEquals(0f, BrightnessCalculator.calculatePressPulseFactor(1600L, 500L, 1000L), 0.001f)
        // 负数安全防护
        assertEquals(0f, BrightnessCalculator.calculatePressPulseFactor(-10L, 500L, 1000L), 0.001f)
    }
}
