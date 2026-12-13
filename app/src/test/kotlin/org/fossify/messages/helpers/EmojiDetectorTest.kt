package org.fossify.messages.helpers

import org.junit.Assert.assertEquals
import org.junit.Test

class EmojiDetectorTest {

    @Test
    fun countsEmojis() {
        val cases = mapOf(
            "😂" to 1,
            "👍🏽" to 1,
            "❤️" to 1,
            "👨‍👩‍👧‍👦" to 1,
            "🇫🇷" to 1,
            "🇫🇷🇧🇫" to 2,
            "1️⃣" to 1,
            "😂 😂 😂" to 3,
            "🎉🔥" to 2,
            "😂😂😂😂" to 4,
            "ok 👍" to 0,
            "123" to 0,
            "" to 0,
            "   " to 0,
        )
        cases.forEach { (text, count) ->
            assertEquals(text, count, EmojiDetector.countEmojisOnly(text))
        }
    }
}
