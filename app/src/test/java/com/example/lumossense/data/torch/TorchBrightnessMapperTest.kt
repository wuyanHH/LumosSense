package com.example.lumossense.data.torch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [TorchBrightnessMapper] 物理亮度档位双向映射单元测试
 */
class TorchBrightnessMapperTest {

    @Test
    fun `maxStrengthLevel 为 1 时始终返回 1`() {
        assertEquals(1, TorchBrightnessMapper.brightnessToLevel(0.1f, 1, DimmingCurve.ADAPTIVE))
        assertEquals(1, TorchBrightnessMapper.brightnessToLevel(0.5f, 1, DimmingCurve.LINEAR))
        assertEquals(1, TorchBrightnessMapper.brightnessToLevel(1.0f, 1, DimmingCurve.PERCEPTUAL))
        assertEquals(1.0f, TorchBrightnessMapper.levelToBrightness(1, 1, DimmingCurve.ADAPTIVE), 0.001f)
    }

    @Test
    fun `使用四舍五入后高亮度不会在接近满档时过早掉档`() {
        // 100 级无级调光机型（如 OriginOS 7）
        assertEquals(100, TorchBrightnessMapper.brightnessToLevel(1.0f, 100, DimmingCurve.LINEAR))
        assertEquals(100, TorchBrightnessMapper.brightnessToLevel(0.996f, 100, DimmingCurve.LINEAR))
        assertEquals(100, TorchBrightnessMapper.brightnessToLevel(0.997f, 100, DimmingCurve.ADAPTIVE))
        assertEquals(1, TorchBrightnessMapper.brightnessToLevel(0.02f, 100, DimmingCurve.ADAPTIVE))
    }

    @Test
    fun `低档位机型 Adaptive 曲线自动线性映射避免暗部死区`() {
        // maxStrengthLevel = 5（<= 10），应等价于 LINEAR
        val adaptiveMid = TorchBrightnessMapper.brightnessToLevel(0.51f, 5, DimmingCurve.ADAPTIVE)
        val linearMid = TorchBrightnessMapper.brightnessToLevel(0.51f, 5, DimmingCurve.LINEAR)
        assertEquals(linearMid, adaptiveMid)
        assertEquals(3, adaptiveMid)
    }

    @Test
    fun `高级数机型正反向映射具有高度对称性`() {
        for (curve in DimmingCurve.entries) {
            val level = 64
            val brightness = TorchBrightnessMapper.levelToBrightness(level, 100, curve)
            val roundTrip = TorchBrightnessMapper.brightnessToLevel(brightness, 100, curve)
            assertTrue("curve=$curve level=$level roundTrip=$roundTrip", kotlin.math.abs(roundTrip - level) <= 1)
        }
    }

    @Test
    fun `亮度随输入单调不减`() {
        for (curve in DimmingCurve.entries) {
            var prev = 0
            for (step in 2..100) {
                val b = step / 100f
                val level = TorchBrightnessMapper.brightnessToLevel(b, 50, curve)
                assertTrue("curve=$curve b=$b prev=$prev level=$level", level >= prev)
                prev = level
            }
        }
    }
}
