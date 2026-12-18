package org.fossify.messages.helpers

import java.text.Normalizer

/** What a received message calls for, to suggest fitting replies. */
enum class ReplyContext {
    HOW_ARE_YOU, WHERE_ARE_YOU, CALL, THANKS, GOOD_NIGHT, CONGRATS, APOLOGY, GREETING, QUESTION,
    OPEN_QUESTION,
}

/** Reads, from a few French and English words, what kind of answer a message expects. */
object ReplyContextDetector {

    private const val MAX_GREETING_LENGTH = 40

    private val KEYWORDS = linkedMapOf(
        ReplyContext.HOW_ARE_YOU to listOf(
            "comment tu vas", "comment vas-tu", "comment vas tu", "comment allez-vous",
            "comment allez vous", "comment ca va", "comment ca se passe", "tu vas bien", "vous allez bien",
            "how are you", "how r u", "how're you", "how is it going", "how's it going", "how are things",
        ),
        ReplyContext.WHERE_ARE_YOU to listOf(
            "t'es ou", "tu es ou", "ou es-tu", "ou es tu", "ou tu es", "tu arrives", "tu es la",
            "t'es la", "tu viens", "on t'attend", "where are you", "are you coming", "how long",
            "when will you", "are you here",
        ),
        ReplyContext.CALL to listOf(
            "appelle", "rappelle", "appel", "telephone-moi", "tel moi", "call me", "call back",
            "give me a call", "phone me",
        ),
        ReplyContext.THANKS to listOf("merci", "mrc", "thanks", "thank you", "thx"),
        ReplyContext.GOOD_NIGHT to listOf("bonne nuit", "dors bien", "good night", "sleep well"),
        ReplyContext.CONGRATS to listOf(
            "anniversaire", "felicitations", "bravo", "bonne annee", "happy birthday", "congrats",
            "congratulations", "happy new year",
        ),
        ReplyContext.APOLOGY to listOf("desole", "pardon", "excuse-moi", "sorry"),
        ReplyContext.GREETING to listOf("bonjour", "salut", "coucou", "bonsoir", "hello", "hi", "hey"),
    )

    fun detect(body: String): List<ReplyContext> {
        val text = normalize(body)
        if (text.isEmpty()) {
            return emptyList()
        }

        val contexts = KEYWORDS.filter { (context, words) ->
            val isShortEnough = context != ReplyContext.GREETING || text.length <= MAX_GREETING_LENGTH
            isShortEnough && words.any { containsWord(text, it) }
        }.keys.toMutableList()

        if ('?' in text) {
            // "Ça va ?" on its own asks how one is; said without a question mark it often is not
            if (ReplyContext.HOW_ARE_YOU !in contexts && SHORT_HOW_ARE_YOU.any { containsWord(text, it) }) {
                contexts.add(0, ReplyContext.HOW_ARE_YOU)
            }
            val isAnswered = contexts.any { it in ANSWERED_QUESTIONS }
            if (!isAnswered) {
                // "Yes" or "No" do not answer "When…?" or "What…?"
                val isOpen = OPEN_QUESTION_WORDS.any { containsWord(text, it) }
                contexts.add(if (isOpen) ReplyContext.OPEN_QUESTION else ReplyContext.QUESTION)
            }
        }
        return contexts
    }

    private val ANSWERED_QUESTIONS = setOf(ReplyContext.HOW_ARE_YOU, ReplyContext.WHERE_ARE_YOU, ReplyContext.CALL)

    private val SHORT_HOW_ARE_YOU = listOf("ca va", "sava", "cv", "ca dit quoi", "wassup", "what's up", "sup")

    private val OPEN_QUESTION_WORDS = listOf(
        "quoi", "quand", "comment", "pourquoi", "combien", "qui", "quel", "quelle", "quels", "quelles",
        "lequel", "laquelle", "what", "when", "why", "who", "which", "how", "where",
    )

    private fun containsWord(text: String, word: String): Boolean {
        return Regex("(?<![\\p{L}\\d])${Regex.escape(word)}(?![\\p{L}\\d])").containsMatchIn(text)
    }

    // Lowercase, without accents and with plain apostrophes: "Où es-tu ?" -> "ou es-tu ?"
    private fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{M}+"), "").replace('’', '\'').trim()
    }
}
