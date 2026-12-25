package com.example.lumossense.util

/**
 * 摩斯电码可视化码元实体
 *
 * @param symbol 显示符号：'.'（滴）、'-'（嗒）、' '（字母/词间隔分隔符）
 * @param timingIndex 对应 [MorseSequence.timings] 中的亮灯偶数索引；分隔符为 null
 */
data class MorseToken(
    val symbol: Char,
    val timingIndex: Int?
)

/**
 * 摩斯电码时序与可视化码元序列组合结果
 */
data class MorseSequence(
    val timings: LongArray,
    val tokens: List<MorseToken>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MorseSequence) return false
        return timings.contentEquals(other.timings) && tokens == other.tokens
    }

    override fun hashCode(): Int {
        var result = timings.contentHashCode()
        result = 31 * result + tokens.hashCode()
        return result
    }
}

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
        '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----."
    )

    private const val DOT_DURATION = 150L
    private const val DASH_DURATION = 450L
    private const val SYMBOL_SPACE = 150L
    private const val LETTER_SPACE = 450L
    private const val WORD_SPACE = 900L

    /**
     * 将任意输入文本转化为毫秒级高低电平交替序列 [亮Ms, 灭Ms, 亮Ms, 灭Ms...]
     */
    fun textToTimingPattern(text: String): LongArray = textToMorseSequence(text).timings

    /**
     * 将任意输入文本同时转化为时序数组与可视化点划码元列表，供主界面节奏条同步高亮
     */
    fun textToMorseSequence(text: String): MorseSequence {
        val cleanText = text.uppercase().trim()
        val validWords = cleanText
            .split(Regex("\\s+"))
            .map { word -> word.filter { MORSE_MAP.containsKey(it) } }
            .filter { it.isNotEmpty() }

        val wordsToEncode = if (validWords.isEmpty()) listOf("SOS") else validWords
        val patternList = mutableListOf<Long>()
        val tokenList = mutableListOf<MorseToken>()

        for (wIdx in wordsToEncode.indices) {
            val word = wordsToEncode[wIdx]
            for (cIdx in word.indices) {
                val code = MORSE_MAP[word[cIdx]] ?: continue
                for (sIdx in code.indices) {
                    val symbol = code[sIdx]
                    val timingIndex = patternList.size
                    patternList.add(if (symbol == '-') DASH_DURATION else DOT_DURATION)
                    tokenList.add(MorseToken(symbol = symbol, timingIndex = timingIndex))
                    if (sIdx < code.lastIndex) {
                        patternList.add(SYMBOL_SPACE)
                    }
                }
                if (cIdx < word.lastIndex) {
                    patternList.add(LETTER_SPACE)
                    tokenList.add(MorseToken(symbol = ' ', timingIndex = null))
                }
            }
            // 每个单词结束（含整句循环末尾）统一追加标准单词间隔（灭灯时长）
            patternList.add(WORD_SPACE)
            if (wIdx < wordsToEncode.lastIndex) {
                tokenList.add(MorseToken(symbol = ' ', timingIndex = null))
            }
        }

        return MorseSequence(
            timings = patternList.toLongArray(),
            tokens = tokenList
        )
    }
}
