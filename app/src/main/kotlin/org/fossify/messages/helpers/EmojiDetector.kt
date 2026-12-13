@file:Suppress("MagicNumber") // Unicode code points are the data of this file

package org.fossify.messages.helpers

/** Tells messages made only of emojis, shown larger and without a bubble. */
object EmojiDetector {

    const val MAX_BIG_EMOJIS = 3

    private const val ZERO_WIDTH_JOINER = 0x200D
    private const val VARIATION_SELECTOR_TEXT = 0xFE0E
    private const val VARIATION_SELECTOR_EMOJI = 0xFE0F
    private const val COMBINING_KEYCAP = 0x20E3
    private val REGIONAL_INDICATORS = 0x1F1E6..0x1F1FF
    private val SKIN_TONES = 0x1F3FB..0x1F3FF
    private val TAGS = 0xE0020..0xE007F

    private val EMOJI_RANGES = listOf(
        0x1F000..0x1FAFF, // pictographs, emoticons, transport, symbols, flags
        0x2600..0x27BF, // miscellaneous symbols and dingbats
        0x2300..0x23FF, // technical: ⌚ ⏰ ⏳
        0x2B00..0x2BFF, // arrows and stars: ⭐ ⬆
        0x2190..0x21FF, // arrows
        0x25A0..0x25FF, // geometric shapes
        0x2900..0x297F, // supplemental arrows
    )
    private val SINGLE_EMOJIS = setOf(
        0x00A9, 0x00AE, 0x203C, 0x2049, 0x2122, 0x2139, 0x24C2, 0x3030, 0x303D, 0x3297, 0x3299,
    )
    private val KEYCAP_BASES = "0123456789#*".map { it.code }.toSet()

    /** The number of emojis of [text] when it holds only emojis and spaces, otherwise 0. */
    fun countEmojisOnly(text: String): Int {
        val codePoints = text.codePoints().toArray()
        var count = 0
        var index = 0
        var joinNext = false
        var pendingFlagHalf = false
        while (index < codePoints.size) {
            val codePoint = codePoints[index]
            val next = codePoints.getOrNull(index + 1)
            when {
                Character.isWhitespace(codePoint) -> {
                    joinNext = false
                    pendingFlagHalf = false
                }

                codePoint == ZERO_WIDTH_JOINER -> joinNext = true
                isModifier(codePoint) -> Unit
                codePoint in KEYCAP_BASES && (next == VARIATION_SELECTOR_EMOJI || next == COMBINING_KEYCAP) -> {
                    count++
                }

                codePoint in REGIONAL_INDICATORS -> {
                    // A flag is two regional indicators
                    if (!pendingFlagHalf) {
                        count++
                    }
                    pendingFlagHalf = !pendingFlagHalf
                }

                isEmoji(codePoint) -> {
                    if (!joinNext) {
                        count++
                    }
                    joinNext = false
                }

                else -> return 0
            }
            index++
        }
        return count
    }

    fun isBigEmojiMessage(text: String) = countEmojisOnly(text) in 1..MAX_BIG_EMOJIS

    private fun isModifier(codePoint: Int): Boolean {
        return codePoint == VARIATION_SELECTOR_EMOJI || codePoint == VARIATION_SELECTOR_TEXT ||
            codePoint == COMBINING_KEYCAP || codePoint in SKIN_TONES || codePoint in TAGS
    }

    private fun isEmoji(codePoint: Int): Boolean {
        return codePoint in SINGLE_EMOJIS || EMOJI_RANGES.any { codePoint in it }
    }
}
