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
 * 单个字符与其对应摩斯点划码元的分组（用于界面在点划上方精准对齐显示字符）
 *
 * @param char 原始大写字符（A-Z / 0-9），单词间隔用 `' '` 表示且 [tokens] 为空
 * @param tokens 该字符对应的点划码元列表
 */
data class MorseCharGroup(
    val char: Char,
    val tokens: List<MorseToken>,
    val startTimingIndex: Int = -1,
    val endTimingIndex: Int = -1
)

/**
 * 摩斯电码时序、平铺码元与字符分组的组合结果
 */
data class MorseSequence(
    val timings: LongArray,
    val tokens: List<MorseToken>,
    val groups: List<MorseCharGroup>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MorseSequence) return false
        return timings.contentEquals(other.timings) &&
            tokens == other.tokens &&
            groups == other.groups
    }

    override fun hashCode(): Int {
        var result = timings.contentHashCode()
        result = 31 * result + tokens.hashCode()
        result = 31 * result + groups.hashCode()
        return result
    }
}

/**
 * 国际通用摩斯电码转换与时序序列计算工具类
 *
 * 仅支持国际标准英文字母 A-Z（自动大写）、数字 0-9 与单词间单空格。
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
     * 清洗用户输入：仅保留英文字母（自动转大写）、数字与单空格，并截断至 [maxLength]
     */
    fun sanitizeInput(raw: String, maxLength: Int = 20): String {
        val sb = StringBuilder(maxLength)
        var lastWasSpace = false
        for (ch in raw) {
            val upper = ch.uppercaseChar()
            when {
                MORSE_MAP.containsKey(upper) -> {
                    sb.append(upper)
                    lastWasSpace = false
                }
                ch.isWhitespace() -> {
                    if (sb.isNotEmpty() && !lastWasSpace) {
                        sb.append(' ')
                        lastWasSpace = true
                    }
                }
                // 其余中文及特殊符号直接过滤
            }
            if (sb.length >= maxLength) break
        }
        return sb.toString()
    }

    /**
     * 检测原始输入中是否包含不支持的字符（中文或特殊符号）
     */
    fun hasUnsupportedChars(raw: String): Boolean {
        return raw.any { ch ->
            !ch.isWhitespace() && !MORSE_MAP.containsKey(ch.uppercaseChar())
        }
    }

    /**
     * 将任意输入文本转化为毫秒级高低电平交替序列 [亮Ms, 灭Ms, 亮Ms, 灭Ms...]
     */
    fun textToTimingPattern(text: String): LongArray = textToMorseSequence(text).timings

    /**
     * 将任意输入文本同时转化为时序数组、平铺码元与字符分组，供主界面节奏条在点划上方显示对应字符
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
        val groupList = mutableListOf<MorseCharGroup>()

        for (wIdx in wordsToEncode.indices) {
            val word = wordsToEncode[wIdx]
            for (cIdx in word.indices) {
                val ch = word[cIdx]
                val code = MORSE_MAP[ch] ?: continue
                val charTokens = mutableListOf<MorseToken>()
                for (sIdx in code.indices) {
                    val symbol = code[sIdx]
                    val timingIndex = patternList.size
                    patternList.add(if (symbol == '-') DASH_DURATION else DOT_DURATION)
                    val token = MorseToken(symbol = symbol, timingIndex = timingIndex)
                    tokenList.add(token)
                    charTokens.add(token)
                    if (sIdx < code.lastIndex) {
                        patternList.add(SYMBOL_SPACE)
                    }
                }
                val startIdx = charTokens.firstOrNull()?.timingIndex ?: -1
                val endIdx = charTokens.lastOrNull()?.timingIndex ?: -1
                groupList.add(
                    MorseCharGroup(
                        char = ch,
                        tokens = charTokens,
                        startTimingIndex = startIdx,
                        endTimingIndex = endIdx
                    )
                )
                if (cIdx < word.lastIndex) {
                    patternList.add(LETTER_SPACE)
                    tokenList.add(MorseToken(symbol = ' ', timingIndex = null))
                }
            }
            // 每个单词结束（含整句循环末尾）统一追加标准单词间隔（灭灯时长）
            patternList.add(WORD_SPACE)
            if (wIdx < wordsToEncode.lastIndex) {
                tokenList.add(MorseToken(symbol = ' ', timingIndex = null))
                groupList.add(MorseCharGroup(char = ' ', tokens = emptyList()))
            }
        }

        return MorseSequence(
            timings = patternList.toLongArray(),
            tokens = tokenList,
            groups = groupList
        )
    }
}
