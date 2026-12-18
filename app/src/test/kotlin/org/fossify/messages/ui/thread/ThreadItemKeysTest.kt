package org.fossify.messages.ui.thread

import org.fossify.messages.models.ThreadItem.ThreadDateTime
import org.fossify.messages.models.ThreadItem.ThreadError
import org.fossify.messages.models.ThreadItem.ThreadSending
import org.junit.Assert.assertEquals
import org.junit.Test

class ThreadItemKeysTest {
    @Test
    fun keysAreNeverRepeated() {
        // An SMS and an MMS with the same id both failed, and the same date pill came twice
        val items = listOf(
            ThreadDateTime(100, "1"),
            ThreadError(7, "a"),
            ThreadError(7, "b"),
            ThreadSending(7),
            ThreadDateTime(100, "1"),
        )
        val keys = threadItemKeys(items)
        assertEquals(items.size, keys.toSet().size)
    }

    @Test
    fun keysStayTheSameWhenNothingRepeats() {
        val items = listOf(ThreadDateTime(100, "1"), ThreadSending(3), ThreadError(4, "x"))
        assertEquals(listOf("d100_1", "s3", "e4"), threadItemKeys(items))
    }

    @Test
    fun aRepeatedKeyKeepsItsFirstFormAndNumbersTheNextOnes() {
        val items = listOf(ThreadSending(5), ThreadSending(5), ThreadSending(5))
        assertEquals(listOf("s5", "s5#2", "s5#3"), threadItemKeys(items))
    }
}
