package com.example.lumossense.util

/**
 * 国际通用摩斯电码转换与时序序列计算工具类
 *
 * 时序规范：
 * - 滴 (Dot '.')：1 个标准时基单元 (150ms)
 * - 嗒 (Dash '-')：3 个标准时基单元 (450ms)
 * - 符内间隔 (Symbol Space)：1 个标准时基单元 (150ms)
 * - 字母间隔 (Letter Space)：3 个标准时基单元 (450ms)
 * - 单词间隔 (Word Space)：6 个标准时基单元 (900ms)
 */
object MorseCodeUtil {
    private val MORSE_MAP = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.",
        'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..",
        'M' to "--", 'N' to "-.", 'O' to "---", 'P' to ".--.", 'Q' to "--.-", 'R' to ".-.",
        'S' to "...", 'T' to "-", 'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-",
        'Y' to "-.--", 'Z' to "--..",
        '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
        '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
        ' ' to " "
    )

    /**
     * 将任意输入文本转化为毫秒级高低电平交替序列 [亮Ms, 灭Ms, 亮Ms, 灭Ms...]
     *
     * @param text 用户输入的任意英文字符串
     * @return 毫秒级闪烁延迟数组
     */
    fun textToTimingPattern(text: String): LongArray {

        val cleanText = text.uppercase().trim()
        if (cleanText.isEmpty()) return longArrayOf(150, 150, 150, 150, 150, 450, 450, 150, 450, 150, 450, 450, 150, 150, 150, 150, 150, 800)

        val patternList = mutableListOf<Long>()
        val dotDuration = 150L
        val dashDuration = 450L
        val symbolSpace = 150L
        val letterSpace = 450L
        val wordSpace = 900L

        for (i in cleanText.indices) {
            val char = cleanText[i]
            if (char == ' ') {
                if (patternList.isNotEmpty()) {
                    patternList[patternList.size - 1] = wordSpace
                }
                continue
            }

            val code = MORSE_MAP[char] ?: continue
            for (j in code.indices) {
                val symbol = code[j]
                if (symbol == '.') {
                    patternList.add(dotDuration)
                } else if (symbol == '-') {
                    patternList.add(dashDuration)
                }

                if (j < code.length - 1) {
                    patternList.add(symbolSpace)
                }
            }

            if (i < cleanText.length - 1 && cleanText[i + 1] != ' ') {
                patternList.add(letterSpace)
            }
        }

        if (patternList.isEmpty()) {
            return longArrayOf(150, 150, 150, 150, 150, 450, 450, 150, 450, 150, 450, 450, 150, 150, 150, 150, 150, 800)
        }

        patternList.add(wordSpace)
        return patternList.toLongArray()
    }
}
