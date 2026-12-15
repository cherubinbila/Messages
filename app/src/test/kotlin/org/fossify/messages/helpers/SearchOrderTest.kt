package org.fossify.messages.helpers

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchOrderTest {
    private data class Hit(val id: Long, val date: Int)

    @Test
    fun newestHitsComeFirst() {
        val hits = listOf(Hit(1, 100), Hit(2, 300), Hit(3, 200))
        assertEquals(listOf(2L, 3L, 1L), hits.newestFirst({ it.date }, { it.id }).map { it.id })
    }

    @Test
    fun hitsOfTheSameSecondKeepTheNewestIdFirst() {
        val hits = listOf(Hit(4, 500), Hit(9, 500), Hit(6, 500))
        assertEquals(listOf(9L, 6L, 4L), hits.newestFirst({ it.date }, { it.id }).map { it.id })
    }

    @Test
    fun anEmptySearchStaysEmpty() {
        assertEquals(emptyList<Hit>(), emptyList<Hit>().newestFirst({ it.date }, { it.id }))
    }
}
