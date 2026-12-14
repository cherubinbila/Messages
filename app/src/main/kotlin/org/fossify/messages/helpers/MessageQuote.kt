package org.fossify.messages.helpers

/**
 * A quote at the start of a message: the `« excerpt »` line that replying with a swipe adds, or
 * the `> text` lines of e-mail style quoting. [end] is where the quote stops in the body, and
 * [excerpt] the quoted text, without its marks.
 */
data class MessageQuote(val end: Int, val excerpt: String) {
    /** Whether [body], once on one line, is the message this quote comes from. */
    fun isQuoting(body: String): Boolean {
        val oneLine = withoutQuote(body).replace(WHITESPACE, " ").trim()
        val quoted = excerpt.removeSuffix(ELLIPSIS).trimEnd()
        return quoted.isNotEmpty() && oneLine.startsWith(quoted)
    }

    companion object {
        private const val OPENING = "« "
        private const val CLOSING = " »\n"
        private const val ELLIPSIS = "…"
        private const val MAIL_QUOTE_MARK = '>'
        private val WHITESPACE = Regex("\\s+")

        /** [body] without the quote it starts with: what its sender wrote. */
        fun withoutQuote(body: String): String = find(body)?.let { body.substring(it.end) } ?: body

        /** The quote [body] starts with, if it has one and a reply after it. */
        fun find(body: String): MessageQuote? = findGuillemetQuote(body) ?: findMailQuote(body)

        private fun findGuillemetQuote(body: String): MessageQuote? {
            if (!body.startsWith(OPENING)) return null
            val closing = body.indexOf(CLOSING)
            if (closing <= OPENING.length || body.substring(0, closing).contains('\n')) return null

            val end = closing + CLOSING.length
            if (body.substring(end).isBlank()) return null
            return MessageQuote(end, body.substring(OPENING.length, closing).trim())
        }

        private fun findMailQuote(body: String): MessageQuote? {
            val lines = body.split('\n')
            val quoteLines = lines.takeWhile { it.startsWith(MAIL_QUOTE_MARK) }
            if (quoteLines.isEmpty() || quoteLines.size == lines.size) return null
            if (lines.drop(quoteLines.size).joinToString("\n").isBlank()) return null

            val end = quoteLines.sumOf { it.length + 1 }
            val excerpt = quoteLines.joinToString(" ") { it.trimStart(MAIL_QUOTE_MARK).trim() }.trim()
            return if (excerpt.isEmpty()) null else MessageQuote(end, excerpt)
        }
    }
}
