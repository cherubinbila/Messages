package org.fossify.messages.helpers

/**
 * A reaction sent as a plain SMS by apps that cannot send real reactions to this phone, such as
 * iPhone tapbacks ("Liked “See you at 8”") or "Reacted 😂 to “…”".
 *
 * @param emoji the reaction, or null when [isRemoval] is true
 * @param quotedText the text of the message reacted to, as quoted by the sender
 */
data class Reaction(val emoji: String?, val quotedText: String, val isRemoval: Boolean = false)

object ReactionParser {

    private const val OPENING_QUOTES = "“\"«‘'„"
    private const val CLOSING_QUOTES = "”\"»’'“"
    private const val ELLIPSIS = "…"
    private const val INVISIBLE_CHARS = "\u200B\u200E\u200F\uFEFF"

    private const val HEART = "❤️"
    private const val THUMBS_UP = "👍"
    private const val THUMBS_DOWN = "👎"
    private const val LAUGH = "😂"
    private const val EMPHASIS = "‼️"
    private const val QUESTION = "❓"

    // Fixed tapbacks, English then French. "N’a pas aimé" must not be read as "A aimé".
    private val TAPBACKS = listOf(
        "loved" to HEART,
        "liked" to THUMBS_UP,
        "disliked" to THUMBS_DOWN,
        "laughed at" to LAUGH,
        "emphasized" to EMPHASIS,
        "emphasised" to EMPHASIS,
        "questioned" to QUESTION,
        "a adoré" to HEART,
        "a aimé" to THUMBS_UP,
        "n’a pas aimé" to THUMBS_DOWN,
        "n'a pas aimé" to THUMBS_DOWN,
        "a ri de" to LAUGH,
        "a ri à" to LAUGH,
        "a mis en évidence" to EMPHASIS,
        "a souligné" to EMPHASIS,
        "a mis en doute" to QUESTION,
        "a remis en question" to QUESTION,
    )

    // A reaction with any emoji: "Reacted 😂 to", "Reacted with 😂 to", "A réagi avec 😂 à"
    private val EMOJI_REACTION_REGEX = Regex(
        "^(?:reacted(?: with)?|a réagi(?: avec)?(?: un)?)\\s+(\\S+)\\s+(?:to|à)\\s+(.+)$",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    // "Removed a like from “…”", "Removed 😂 from “…”", "A retiré un j’aime de « … »"
    private val REMOVAL_REGEX = Regex(
        "^(?:removed\\s+.{1,30}?\\s+from|a retiré\\s+.{1,30}?\\s+(?:de|à|sur))\\s+(.+)$",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    fun parse(body: String): Reaction? {
        val text = body.filterNot { it in INVISIBLE_CHARS }.trim()
        if (text.isEmpty() || text.last() !in CLOSING_QUOTES) {
            return null
        }
        return parseTapback(text) ?: parseRemoval(text) ?: parseEmojiReaction(text)
    }

    private fun parseTapback(text: String): Reaction? {
        val lowercase = text.lowercase()
        val (phrase, emoji) = TAPBACKS.firstOrNull { lowercase.startsWith("${it.first} ") } ?: return null
        return unquote(text.substring(phrase.length))?.let { Reaction(emoji, it) }
    }

    private fun parseRemoval(text: String): Reaction? {
        val match = REMOVAL_REGEX.find(text) ?: return null
        return unquote(match.groupValues[1])?.let { Reaction(null, it, isRemoval = true) }
    }

    private fun parseEmojiReaction(text: String): Reaction? {
        val match = EMOJI_REACTION_REGEX.find(text) ?: return null
        val emoji = match.groupValues[1]
        if (EmojiDetector.countEmojisOnly(emoji) != 1) {
            return null
        }
        return unquote(match.groupValues[2])?.let { Reaction(emoji, it) }
    }

    /** Whether [messageBody] is the message [quotedText] refers to. A long text can be cut with "…". */
    fun matches(quotedText: String, messageBody: String): Boolean {
        val quoted = normalize(quotedText)
        val body = normalize(messageBody)
        if (quoted.isEmpty() || body.isEmpty()) {
            return false
        }

        if (quoted == body) {
            return true
        }

        val cut = quoted.removeSuffix(ELLIPSIS).removeSuffix("...").trimEnd()
        return cut.length < quoted.length && cut.isNotEmpty() && body.startsWith(cut)
    }

    private fun unquote(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.length < 2 || trimmed.first() !in OPENING_QUOTES || trimmed.last() !in CLOSING_QUOTES) {
            return null
        }
        return trimmed.substring(1, trimmed.length - 1).trim().ifEmpty { null }
    }

    private fun normalize(text: String): String {
        return text.filterNot { it in INVISIBLE_CHARS }.trim().replace(Regex("\\s+"), " ")
    }
}
