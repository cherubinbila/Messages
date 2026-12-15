package org.fossify.messages.helpers

import org.fossify.commons.models.PhoneNumber
import org.fossify.commons.models.SimpleContact
import org.junit.Assert.assertEquals
import org.junit.Test

class SuggestedContactsTest {
    private fun contact(name: String, number: String) = SimpleContact(
        rawId = 0,
        contactId = 0,
        name = name,
        photoUri = "",
        phoneNumbers = arrayListOf(PhoneNumber(number, 0, "", number)),
        birthdays = ArrayList(),
        anniversaries = ArrayList(),
    )

    @Test
    fun aPersonWithTwoNumbersIsSuggestedOnceWithTheLatestNumber() {
        val suggestions = listOf(
            contact("Bae", "+22670000001"),
            contact("Bila", "+22670000002"),
            contact("Bae", "+22670000003"),
        ).oncePerPerson()
        assertEquals(listOf("Bae", "Bila"), suggestions.map { it.name })
        assertEquals("+22670000001", suggestions.first().phoneNumbers.first().value)
    }

    @Test
    fun namesDifferingOnlyByCaseOrSpacesAreTheSamePerson() {
        val suggestions = listOf(contact("Eliel", "1"), contact(" eliel ", "2")).oncePerPerson()
        assertEquals(1, suggestions.size)
    }

    @Test
    fun differentPeopleAreAllKept() {
        val suggestions = listOf(contact("A", "1"), contact("B", "2"), contact("C", "3")).oncePerPerson()
        assertEquals(3, suggestions.size)
    }
}
