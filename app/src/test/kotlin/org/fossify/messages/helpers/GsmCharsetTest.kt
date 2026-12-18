package org.fossify.messages.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GsmCharsetTest {

    @Test
    fun keepsTheAccentsOfTheGsmAlphabet() {
        val text = "Été à la rivière, où ça ? Ça va."
        assertEquals("Été à la rivière, où ca ? Ça va.", GsmCharset.toGsmIfCheaper(text))
    }

    @Test
    fun replacesTypographicCharacters() {
        val text = "C’est l’heure\u202F! « Bientôt »… œuvre – fête"
        val result = GsmCharset.toGsmIfCheaper(text)
        assertEquals("C'est l'heure ! \" Bientot \"... oeuvre - fete", result)
        assertTrue(GsmCharset.isGsm(result))
    }

    @Test
    fun leavesTextThatStaysUnicodeAlone() {
        val text = "C’est super 😂"
        assertEquals(text, GsmCharset.toGsmIfCheaper(text))
    }

    @Test
    fun leavesGsmTextAlone() {
        val text = "Rendez-vous à 8h [salle 2] 10€"
        assertEquals(text, GsmCharset.toGsmIfCheaper(text))
    }
}
