package org.fossify.messages.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedContentTest {
    private fun item(name: String, mime: String, date: Int) = SharedAttachment("content://$name", mime, name, date)

    @Test
    fun attachmentsAreSortedByKindNewestFirst() {
        val content = collectSharedContent(
            listOf(
                item("a.jpg", "image/jpeg", 10),
                item("b.mp4", "video/mp4", 30),
                item("c.pdf", "application/pdf", 20),
                item("d.vcf", "text/x-vcard", 5),
                item("e.jpg", "image/jpeg", 40),
            ),
            emptyList(),
        )
        assertEquals(listOf("e.jpg", "b.mp4", "a.jpg"), content.media.map { it.filename })
        assertEquals(listOf("c.pdf"), content.files.map { it.filename })
        assertEquals(listOf("d.vcf"), content.contacts.map { it.filename })
    }

    @Test
    fun theMmsOwnPartsAreNotAttachments() {
        val content = collectSharedContent(
            listOf(item("text_0.txt", "text/plain", 1), item("smil.xml", "application/smil", 1)),
            emptyList(),
        )
        assertTrue(content.isEmpty)
    }

    @Test
    fun linksAreFoundOnceNewestFirstWithoutTrailingPunctuation() {
        val content = collectSharedContent(
            emptyList(),
            listOf(
                1 to "Voir https://exemple.bf/a.",
                5 to "Le site www.moov-money.bf, et https://exemple.bf/a",
                3 to "Rien ici",
            ),
        )
        assertEquals(listOf("www.moov-money.bf", "https://exemple.bf/a"), content.links)
    }
}
