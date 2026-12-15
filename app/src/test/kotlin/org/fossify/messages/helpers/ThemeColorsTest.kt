package org.fossify.messages.helpers

import org.fossify.messages.helpers.ThemeColors.Palette
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeColorsTest {
    private val palettes = mapOf(
        ThemeChoice.LIGHT to Palette(0xFF333333.toInt(), 0xFFFFFFFF.toInt()),
        ThemeChoice.DARK to Palette(0xFFEEEEEE.toInt(), 0xFF161616.toInt()),
        ThemeChoice.BLACK to Palette(0xFFFFFFFF.toInt(), 0xFF000000.toInt()),
    )

    @Test
    fun theWallpaperColorsComeFirst() {
        assertEquals(ThemeChoice.SYSTEM, ThemeColors.detect(true, 0xFF333333.toInt(), 0xFFFFFFFF.toInt(), palettes))
    }

    @Test
    fun eachFixedThemeIsRecognizedByItsTextAndPage() {
        assertEquals(ThemeChoice.LIGHT, ThemeColors.detect(false, 0xFF333333.toInt(), 0xFFFFFFFF.toInt(), palettes))
        assertEquals(ThemeChoice.DARK, ThemeColors.detect(false, 0xFFEEEEEE.toInt(), 0xFF161616.toInt(), palettes))
        assertEquals(ThemeChoice.BLACK, ThemeColors.detect(false, 0xFFFFFFFF.toInt(), 0xFF000000.toInt(), palettes))
    }

    @Test
    fun anyOtherPairIsCustom() {
        assertEquals(ThemeChoice.CUSTOM, ThemeColors.detect(false, 0xFF333333.toInt(), 0xFF000000.toInt(), palettes))
        assertEquals(ThemeChoice.CUSTOM, ThemeColors.detect(false, 0xFF123456.toInt(), 0xFFABCDEF.toInt(), palettes))
    }
}
