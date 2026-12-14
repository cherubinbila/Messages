package org.fossify.messages.helpers

import android.content.Context
import org.fossify.messages.R

/** The reactions offered on a message, those iPhones know as tapbacks first. */
val SENDABLE_REACTIONS = listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "👎")

private const val MAX_QUOTED_LENGTH = 100
private const val ELLIPSIS = "…"
private val WHITESPACE = Regex("\\s+")

/**
 * The SMS that sends [emoji] as a reaction to the message [body]. It is written the way iPhones
 * send their reactions ("Liked “…”", in the language of the app), which Google Messages and
 * iPhones show as a reaction, and anyone else can still read.
 */
fun Context.buildReactionText(emoji: String, body: String): String {
    val quoted = quoteForReaction(body)

    val tapback = when (emoji) {
        "❤️" -> R.string.reaction_loved
        "👍" -> R.string.reaction_liked
        "👎" -> R.string.reaction_disliked
        "😂" -> R.string.reaction_laughed
        else -> null
    }
    return if (tapback != null) getString(tapback, quoted) else getString(R.string.reaction_with_emoji, emoji, quoted)
}

/** The SMS that takes back the reaction [emoji] sent to the message [body]: "Removed 👍 from “…”". */
fun Context.buildReactionRemovalText(emoji: String, body: String): String {
    return getString(R.string.reaction_removed, emoji, quoteForReaction(body))
}

private fun quoteForReaction(body: String): String {
    val oneLine = body.replace(WHITESPACE, " ").trim()
    return if (oneLine.length > MAX_QUOTED_LENGTH) {
        oneLine.take(MAX_QUOTED_LENGTH).trimEnd() + ELLIPSIS
    } else {
        oneLine
    }
}
