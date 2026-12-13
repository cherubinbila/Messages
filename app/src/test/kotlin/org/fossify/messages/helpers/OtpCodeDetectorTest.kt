package org.fossify.messages.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OtpCodeDetectorTest {

    @Test
    fun findsCodes() {
        val cases = mapOf(
            "G-482913 est votre code de validation Google." to "482913",
            "Your WhatsApp code: 123-456. Don't share this code with others" to "123456",
            "Votre code de vérification est 8841. Il expire dans 10 min." to "8841",
            "Use 739201 as your login code for Facebook" to "739201",
            "<#> Your Uber code: 5521 qlRnn4A1sbt" to "5521",
            "Code : 902 114 - valable 5 minutes" to "902114",
            "Votre mot de passe à usage unique pour le paiement de 49,90 € est 66123901" to "66123901",
            "Telegram code 77310" to "77310",
            "Le code de confirmation de votre opération du 12/05/2026 est 4417" to "4417",
            "Your verification code is 620194. Call 0612345678 if this wasn't you." to "620194",
        )
        cases.forEach { (body, code) ->
            assertEquals(body, code, OtpCodeDetector.findCode(body))
        }
    }

    @Test
    fun ignoresOtherMessages() {
        listOf(
            "On se retrouve à 18:30 devant la gare ?",
            "Ton colis 123456 arrive demain",
            "Promo : -20% avec le code ETE",
            "Votre facture de 1250 € est disponible",
            "Rappelle-moi au 0612345678",
            "Le code promo est valable jusqu'au 31/12/2026",
            "",
        ).forEach { body ->
            assertNull(body, OtpCodeDetector.findCode(body))
        }
    }
}
