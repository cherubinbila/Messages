package org.fossify.messages.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReactionParserTest {

    @Test
    fun parsesReactions() {
        val cases = mapOf(
            "Liked “See you at 8”" to Reaction("👍", "See you at 8"),
            "Loved \"Happy birthday!\"" to Reaction("❤️", "Happy birthday!"),
            "Laughed at “That's so funny”" to Reaction("😂", "That's so funny"),
            "Emphasized “Don't forget the keys”" to Reaction("‼️", "Don't forget the keys"),
            "Questioned “Tomorrow?”" to Reaction("❓", "Tomorrow?"),
            "Disliked “Meeting moved”" to Reaction("👎", "Meeting moved"),
            "A aimé « On se voit demain »" to Reaction("👍", "On se voit demain"),
            "N’a pas aimé « Il pleut »" to Reaction("👎", "Il pleut"),
            "A ri de « Trop drôle »" to Reaction("😂", "Trop drôle"),
            "\u200BA adoré « Bon anniversaire »\u200B" to Reaction("❤️", "Bon anniversaire"),
            "Reacted 🔥 to “New car!”" to Reaction("🔥", "New car!"),
            "Reacted with 😮 to “I got the job”" to Reaction("😮", "I got the job"),
            "A réagi avec 🎉 à « J'ai réussi »" to Reaction("🎉", "J'ai réussi"),
            "Removed a like from “See you at 8”" to Reaction(null, "See you at 8", isRemoval = true),
            "A retiré un j’aime de « On se voit demain »" to
                Reaction(null, "On se voit demain", isRemoval = true),
        )
        cases.forEach { (body, reaction) ->
            assertEquals(body, reaction, ReactionParser.parse(body))
        }
    }

    @Test
    fun ignoresOrdinaryMessages() {
        listOf(
            "Liked it a lot, thanks",
            "J'ai aimé « Le film »  et toi ?",
            "Il a dit « bonjour »",
            "Reacted badly to “the news”",
            "Liked “”",
            "",
        ).forEach { body ->
            assertNull(body, ReactionParser.parse(body))
        }
    }

    @Test
    fun matchesQuotedMessages() {
        assertTrue(ReactionParser.matches("See you at 8", "See you at 8"))
        assertTrue(ReactionParser.matches("See you  at 8", "See you at 8 "))
        assertTrue(ReactionParser.matches("A long message that…", "A long message that goes on"))
        assertFalse(ReactionParser.matches("See you at 9", "See you at 8"))
        assertFalse(ReactionParser.matches("…", "See you at 8"))
    }

    @Test
    fun parsesTheReactionsThisAppSends() {
        val sent = mapOf(
            "A adoré « On se voit demain ? »" to "❤️",
            "A aimé « On se voit demain ? »" to "👍",
            "N’a pas aimé « On se voit demain ? »" to "👎",
            "A ri de « On se voit demain ? »" to "😂",
            "A réagi avec 😮 à « On se voit demain ? »" to "😮",
            "Loved “On se voit demain ?”" to "❤️",
            "Reacted 🙏 to “On se voit demain ?”" to "🙏",
        )
        sent.forEach { (text, emoji) ->
            val reaction = ReactionParser.parse(text)
            assertEquals(text, emoji, reaction?.emoji)
            assertEquals(text, "On se voit demain ?", reaction?.quotedText)
        }
    }

    @Test
    fun parsesTheRemovalsThisAppSends() {
        listOf("A retiré 👍 de « On se voit demain ? »", "Removed ❤️ from “On se voit demain ?”").forEach { text ->
            assertEquals(text, Reaction(null, "On se voit demain ?", isRemoval = true), ReactionParser.parse(text))
        }
    }
}
