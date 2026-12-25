package com.example.lumossense.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [MorseCodeUtil] 摩斯电码时序与可视化码元同步单元测试
 */
class MorseCodeUtilTest {

    @Test
    fun `SOS 时序数组为偶数长度且与码元索引严格对齐`() {
        val sequence = MorseCodeUtil.textToMorseSequence("SOS")
        assertEquals(0, sequence.timings.size % 2)
        // S(...) O(---) S(...) 共 9 个亮灯符号 + 2 个字母间隔符
        val activeTokens = sequence.tokens.filter { it.timingIndex != null }
        assertEquals(9, activeTokens.size)
        activeTokens.forEach { token ->
            val idx = token.timingIndex!!
            assertEquals("timingIndex 必须为偶数亮灯位", 0, idx % 2)
            val expectedDuration = if (token.symbol == '-') 450L else 150L
            assertEquals(expectedDuration, sequence.timings[idx])
        }
        // 末尾保留标准单词间隔 900ms
        assertEquals(900L, sequence.timings.last())
    }

    @Test
    fun `空文本与纯非法字符自动回退默认 SOS`() {
        val sos = MorseCodeUtil.textToTimingPattern("SOS")
        assertTrue(sos.contentEquals(MorseCodeUtil.textToTimingPattern("")))
        assertTrue(sos.contentEquals(MorseCodeUtil.textToTimingPattern("   ")))
        assertTrue(sos.contentEquals(MorseCodeUtil.textToTimingPattern("@@@###")))
    }

    @Test
    fun `多单词输入严格保持亮灭交替偶数序列`() {
        val sequence = MorseCodeUtil.textToMorseSequence("HELP 911")
        assertEquals(0, sequence.timings.size % 2)
        assertTrue(sequence.tokens.any { it.symbol == ' ' && it.timingIndex == null })
    }
}
