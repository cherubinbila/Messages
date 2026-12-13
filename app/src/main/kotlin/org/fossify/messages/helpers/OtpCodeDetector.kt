package org.fossify.messages.helpers

import kotlin.math.abs

/**
 * Finds the one-time code of a verification SMS ("Your code is 123456", "G-482913 est votre code
 * de validation Google").
 *
 * A message counts only when it names a code with one of [KEYWORDS], and the code is the number of
 * 4 to 8 digits closest to that word. Amounts, dates, times and phone numbers are skipped.
 */
object OtpCodeDetector {

    private const val MAX_BODY_LENGTH = 500

    private val KEYWORDS = listOf(
        "code", "otp", "pin", "passcode", "password", "mot de passe", "verification",
        "vérification", "verify", "validation", "authentication", "authentification",
        "one-time", "usage unique", "2fa", "código", "codice", "kode", "kod", "код", "token",
    )

    // 4 to 8 digits, or two groups of 3 ("123 456", "123-456"), not touching other digits or a
    // date or time separator followed by a digit
    private val CANDIDATE_REGEX = Regex(
        "(?<![\\p{L}\\d]|\\d[/.,:])(\\d{3}[ -]\\d{3}|\\d{4,8})(?![\\p{L}\\d]|[/.,:]\\d)"
    )

    // Amounts, percentages and durations that follow a number
    private val UNIT_AFTER_REGEX = Regex(
        "^\\s?(€|\\$|£|%|eur|euro|usd|fcfa|xof|cfa|dh|mad|h\\b|min|mn|sec|ko|mo|go|kb|mb|gb)",
        RegexOption.IGNORE_CASE
    )

    private val CURRENCY_BEFORE_REGEX = Regex("(€|\\$|£)\\s?$")

    fun findCode(body: String): String? {
        if (body.length > MAX_BODY_LENGTH) {
            return null
        }

        val lowercase = body.lowercase()
        val keywordPositions = KEYWORDS.flatMap { keyword ->
            Regex("(?<!\\p{L})${Regex.escape(keyword)}").findAll(lowercase).map { it.range.first }
        }
        if (keywordPositions.isEmpty()) {
            return null
        }

        return CANDIDATE_REGEX.findAll(body)
            .filterNot { isAmountOrUnit(body, it.range) }
            .minByOrNull { candidate ->
                keywordPositions.minOf { abs(it - candidate.range.first) }
            }
            ?.value
            ?.filter { it.isDigit() }
    }

    private fun isAmountOrUnit(body: String, range: IntRange): Boolean {
        val after = body.substring(range.last + 1)
        val before = body.substring(0, range.first)
        return UNIT_AFTER_REGEX.containsMatchIn(after) || CURRENCY_BEFORE_REGEX.containsMatchIn(before)
    }
}
