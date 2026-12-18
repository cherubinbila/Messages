package org.fossify.messages.helpers

import java.text.Normalizer

/**
 * The GSM 7-bit alphabet of SMS. A single character outside it, such as the typographic apostrophe
 * ’ or the narrow no-break space keyboards put before "?" in French, makes the whole SMS use UCS-2:
 * 70 characters per SMS instead of 160, so a message can cost two or three times as much.
 */
object GsmCharset {

    private const val BASIC =
        "@£$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?" +
            "¡ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà"

    // Sent with an escape character, so they count twice
    private const val EXTENSION = "\u000C^{}\\[~]|€"

    private val GSM_CHARS = (BASIC + EXTENSION).toSet()

    private val REPLACEMENTS = mapOf(
        '’' to "'", '‘' to "'", '‚' to "'", '‛' to "'", '′' to "'", '´' to "'", '`' to "'",
        '“' to "\"", '”' to "\"", '„' to "\"", '‟' to "\"", '″' to "\"", '«' to "\"", '»' to "\"",
        '…' to "...",
        '–' to "-", '—' to "-", '―' to "-", '‐' to "-", '‑' to "-", '−' to "-",
        '\u00A0' to " ", '\u202F' to " ", '\u2009' to " ", '\u2007' to " ", '\u200A' to " ",
        '\t' to " ",
        'œ' to "oe", 'Œ' to "OE", 'ﬁ' to "fi", 'ﬂ' to "fl",
        '•' to "-", '·' to ".", '×' to "x", '÷' to "/",
        '\u200B' to "", '\u200E' to "", '\u200F' to "", '\uFEFF' to "",
    )

    fun isGsm(text: CharSequence) = text.all { it in GSM_CHARS }

    /**
     * Replaces the characters that make [text] cost more, keeping the accents the GSM alphabet has
     * (é, è, à, ù…). Returns [text] unchanged when something else, such as an emoji, would make it
     * UCS-2 anyway: then the replacements would change the text for nothing.
     */
    fun toGsmIfCheaper(text: String): String {
        if (isGsm(text)) {
            return text
        }

        val folded = StringBuilder(text.length)
        for (char in text) {
            folded.append(fold(char))
        }
        return if (isGsm(folded)) folded.toString() else text
    }

    private fun fold(char: Char): String {
        if (char in GSM_CHARS) {
            return char.toString()
        }
        REPLACEMENTS[char]?.let { return it }

        // ê → e, ç → c, Â → A: drop the accent the GSM alphabet lacks
        val base = Normalizer.normalize(char.toString(), Normalizer.Form.NFD)
            .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
        return if (base.isNotEmpty() && isGsm(base)) base else char.toString()
    }
}
