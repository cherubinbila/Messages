package org.fossify.messages.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageQuoteTest {
    @Test
    fun findsSwipeReplyQuote() {
        val body = "« On se voit demain ? »\nOui, à 10h"
        val quote = MessageQuote.find(body)!!
        assertEquals("On se voit demain ?", quote.excerpt)
        assertEquals("« On se voit demain ? »\n", body.substring(0, quote.end))
    }

    @Test
    fun findsMailQuote() {
        val body = "> Tu as le code ?\n> C'est urgent\nOui : 1234"
        val quote = MessageQuote.find(body)!!
        assertEquals("Tu as le code ? C'est urgent", quote.excerpt)
        assertEquals("Oui : 1234", body.substring(quote.end))
    }

    @Test
    fun ignoresTextThatIsNotAQuote() {
        assertNull(MessageQuote.find("« Bonjour »"))
        assertNull(MessageQuote.find("« Bonjour »\n   "))
        assertNull(MessageQuote.find("Il a dit « bonjour »\npuis il est parti"))
        assertNull(MessageQuote.find("« Bonjour\nà tous »\nSalut"))
        assertNull(MessageQuote.find("> seulement une citation"))
        assertNull(MessageQuote.find(">\nSalut"))
        assertNull(MessageQuote.find("Bonjour"))
    }

    @Test
    fun recognizesTheQuotedMessage() {
        val quote = MessageQuote.find("« Rendez-vous devant la gare à 18h, prends ton billet et ton… »\nOk")!!
        assertTrue(quote.isQuoting("Rendez-vous devant la gare à 18h, prends ton billet et ton passeport"))
        assertTrue(quote.isQuoting("Rendez-vous devant la gare\nà 18h, prends ton billet et ton passeport"))
        assertFalse(quote.isQuoting("Rendez-vous ailleurs"))
    }

    @Test
    fun comparesRepliesWithoutTheirOwnQuote() {
        assertEquals("Oui, à 10h", MessageQuote.withoutQuote("« On se voit demain ? »\nOui, à 10h"))
        assertEquals("Bonjour", MessageQuote.withoutQuote("Bonjour"))
        val quote = MessageQuote.find("« Oui, à 10h »\nParfait")!!
        assertTrue(quote.isQuoting("« On se voit demain ? »\nOui, à 10h"))
    }
}
