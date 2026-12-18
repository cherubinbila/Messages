package org.fossify.messages.helpers

import org.fossify.messages.helpers.ReplyContext.APOLOGY
import org.fossify.messages.helpers.ReplyContext.CALL
import org.fossify.messages.helpers.ReplyContext.CONGRATS
import org.fossify.messages.helpers.ReplyContext.GOOD_NIGHT
import org.fossify.messages.helpers.ReplyContext.GREETING
import org.fossify.messages.helpers.ReplyContext.HOW_ARE_YOU
import org.fossify.messages.helpers.ReplyContext.OPEN_QUESTION
import org.fossify.messages.helpers.ReplyContext.QUESTION
import org.fossify.messages.helpers.ReplyContext.THANKS
import org.fossify.messages.helpers.ReplyContext.WHERE_ARE_YOU
import org.junit.Assert.assertEquals
import org.junit.Test

class ReplyContextDetectorTest {

    @Test
    fun detectsContexts() {
        val cases = mapOf(
            "T'es où ?" to listOf(WHERE_ARE_YOU),
            "Tu arrives bientôt ?" to listOf(WHERE_ARE_YOU),
            "Where are you?" to listOf(WHERE_ARE_YOU),
            "Rappelle-moi stp" to listOf(CALL),
            "Merci beaucoup !" to listOf(THANKS),
            "Bonne nuit" to listOf(GOOD_NIGHT),
            "Joyeux anniversaire 🎉" to listOf(CONGRATS),
            "Désolé pour hier" to listOf(APOLOGY),
            "Coucou" to listOf(GREETING),
            "Salut, tu viens ce soir ?" to listOf(WHERE_ARE_YOU, GREETING),
            "On mange ensemble demain ?" to listOf(QUESTION),
            "Comment tu vas ?" to listOf(HOW_ARE_YOU),
            "Salut ! Ça va ?" to listOf(HOW_ARE_YOU, GREETING),
            "Sava ?" to listOf(HOW_ARE_YOU),
            "How are you?" to listOf(HOW_ARE_YOU),
            "Ça va aller, courage" to emptyList(),
            "Tu rentres quand ?" to listOf(OPEN_QUESTION),
            "What time is the meeting?" to listOf(OPEN_QUESTION),
            "Thé ou café ?" to listOf(QUESTION),
            "Le colis est arrivé" to emptyList(),
            "Ton code est 4417" to emptyList(),
            "" to emptyList(),
        )
        cases.forEach { (body, contexts) ->
            assertEquals(body, contexts, ReplyContextDetector.detect(body))
        }
    }

    @Test
    fun ignoresGreetingsInLongMessages() {
        val body = "Bonjour, votre rendez-vous chez le dentiste est confirmé pour mardi à 10 h."
        assertEquals(emptyList<ReplyContext>(), ReplyContextDetector.detect(body))
    }
}
