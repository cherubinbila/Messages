package org.fossify.messages.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SafeFileNameTest {
    @Test
    fun aPlainNameIsKept() {
        assertEquals("Inter.ttf", safeFontName("Inter.ttf"))
    }

    @Test
    fun foldersAreDropped() {
        assertEquals("evil.ttf", safeFontName("../../shared_prefs/evil.ttf"))
        assertEquals("evil.ttf", safeFontName("/data/data/app/evil.ttf"))
        assertEquals("evil.ttf", safeFontName("..\\..\\evil.ttf"))
    }

    @Test
    fun namesThatPointNowhereAreRefused() {
        assertNull(safeFontName(""))
        assertNull(safeFontName(".."))
        assertNull(safeFontName("."))
        assertNull(safeFontName("fonts/.."))
    }
}
