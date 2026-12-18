package org.fossify.messages.applock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {
    @Test
    fun rightCodeIsAcceptedAndWrongOneRefused() {
        val record = PinHasher.hash("482915")
        assertTrue(PinHasher.verify("482915", record))
        assertFalse(PinHasher.verify("482916", record))
        assertFalse(PinHasher.verify("", record))
        assertFalse(PinHasher.isLegacy(record))
    }

    @Test
    fun sameCodeGivesDifferentRecords() {
        assertNotEquals(PinHasher.hash("1234"), PinHasher.hash("1234"))
    }

    @Test
    fun recordNeverHoldsTheCode() {
        assertFalse(PinHasher.hash("13579").contains("13579"))
    }

    @Test
    fun olderSha1CodesAreStillRecognized() {
        // SHA-1 of "1234", as older versions stored it
        val record = PinHasher.legacyRecord("7110EDA4D09E062AA5E4A390B0A572AC0D2C0220")
        assertTrue(PinHasher.isLegacy(record))
        assertTrue(PinHasher.verify("1234", record))
        assertFalse(PinHasher.verify("1235", record))
    }

    @Test
    fun brokenRecordsAreRefused() {
        assertFalse(PinHasher.verify("1234", ""))
        assertFalse(PinHasher.verify("1234", "pbkdf2\$abc\$!!\$!!"))
        assertFalse(PinHasher.verify("1234", "md5\$81dc9bdb52d04dc20036dbd8313ed055"))
    }

    @Test
    fun pausesGrowAfterEachSeriesOfMistakes() {
        assertEquals(0L, LockoutPolicy.pauseMs(0))
        assertEquals(0L, LockoutPolicy.pauseMs(2))
        assertEquals(30_000L, LockoutPolicy.pauseMs(3))
        assertEquals(30_000L, LockoutPolicy.pauseMs(5))
        assertEquals(60_000L, LockoutPolicy.pauseMs(6))
        assertEquals(120_000L, LockoutPolicy.pauseMs(9))
        assertEquals(3_600_000L, LockoutPolicy.pauseMs(300))
    }
}
