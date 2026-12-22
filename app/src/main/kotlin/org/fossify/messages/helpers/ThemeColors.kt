package org.fossify.messages.helpers

import android.content.Context
import android.graphics.Color
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.helpers.isSPlus

/** The themes "Colors and theme" offers; [CUSTOM] when the text and page colors match none. */
enum class ThemeChoice { LIGHT, DARK, BLACK, SYSTEM, CUSTOM }

/** The text and page colors of the themes, and how a choice is read and saved in Fossify's settings. */
object ThemeColors {
    /** The main colors offered as swatches, after the app's own ochre. */
    val MAIN_COLORS = listOf(
        0xFF1565C0.toInt(), 0xFF00796B.toInt(), 0xFFE65100.toInt(), 0xFFC62828.toInt(), 0xFF6A1B9A.toInt(),
    )

    /** The swatches to show: the app's ochre, the others, and [current] when it is none of them. */
    fun swatches(context: Context, current: Int): List<Int> =
        swatches(context.getColor(org.fossify.messages.R.color.kibaru_primary), current)

    /** Pure, for the tests: [appColor] first, then the main colors, then [current] if missing. */
    fun swatches(appColor: Int, current: Int): List<Int> {
        val offered = (listOf(appColor) + MAIN_COLORS).distinct()
        return if (current in offered) offered else offered + current
    }

    /** Starting points for custom text and page colors: whites, greys and blacks. */
    val PAGE_COLORS = listOf(
        0xFFFFFFFF.toInt(), 0xFFF5F5F5.toInt(), 0xFFE0E0E0.toInt(), 0xFF9E9E9E.toInt(),
        0xFF424242.toInt(), 0xFF212121.toInt(), 0xFF161616.toInt(), 0xFF000000.toInt(),
    )

    private const val BLACK_BUBBLE = 0xFF1B1C20.toInt()
    private const val LIGHT_BUBBLE = 0xFFEEF0F5.toInt()
    private const val DARK_BUBBLE = 0xFF2E323B.toInt()

    /** The text and page colors of a theme, as Fossify defines them, for the fixed themes. */
    class Palette(val text: Int, val background: Int)

    fun palettes(context: Context) = mapOf(
        ThemeChoice.LIGHT to Palette(
            context.getColor(org.fossify.commons.R.color.theme_light_text_color),
            context.getColor(org.fossify.commons.R.color.theme_light_background_color),
        ),
        ThemeChoice.DARK to Palette(
            context.getColor(org.fossify.commons.R.color.theme_dark_text_color),
            context.getColor(org.fossify.commons.R.color.theme_dark_background_color),
        ),
        ThemeChoice.BLACK to Palette(Color.WHITE, Color.BLACK),
    )

    /** Which theme the saved colors make. */
    fun current(context: Context): ThemeChoice {
        val config = context.baseConfig
        val isSystem = config.isSystemThemeEnabled && isSPlus()
        return detect(isSystem, config.textColor, config.backgroundColor, palettes(context))
    }

    /** Which theme [text] on [background] makes, [isSystem] first; pure, for the tests. */
    fun detect(isSystem: Boolean, text: Int, background: Int, palettes: Map<ThemeChoice, Palette>): ThemeChoice {
        if (isSystem) {
            return ThemeChoice.SYSTEM
        }
        return palettes.entries.firstOrNull { it.value.text == text && it.value.background == background }?.key
            ?: ThemeChoice.CUSTOM
    }

    /** Saves a theme; a fixed one keeps the main color, unless it was the black or white of old themes. */
    fun apply(context: Context, choice: ThemeChoice) {
        val config = context.baseConfig
        if (choice == ThemeChoice.SYSTEM) {
            config.isSystemThemeEnabled = true
            return
        }
        val palette = palettes(context)[choice] ?: return
        config.isSystemThemeEnabled = false
        config.textColor = palette.text
        config.backgroundColor = palette.background
        if (config.primaryColor == Color.WHITE || config.primaryColor == Color.BLACK) {
            config.primaryColor = context.getColor(org.fossify.messages.R.color.kibaru_primary)
        }
    }

    /** Saves the main color, which leaves the wallpaper's colors. */
    fun setMainColor(context: Context, color: Int) {
        val config = context.baseConfig
        config.isSystemThemeEnabled = false
        config.primaryColor = color
    }

    /** The page and bubble colors a theme's tile shows. */
    fun tilePreview(context: Context, choice: ThemeChoice): Pair<Int, Int> = when (choice) {
        ThemeChoice.LIGHT -> palettes(context).getValue(choice).background to LIGHT_BUBBLE
        ThemeChoice.DARK -> palettes(context).getValue(choice).background to DARK_BUBBLE
        ThemeChoice.BLACK -> Color.BLACK to BLACK_BUBBLE
        ThemeChoice.SYSTEM -> Color.WHITE to LIGHT_BUBBLE
        ThemeChoice.CUSTOM -> context.baseConfig.backgroundColor to LIGHT_BUBBLE
    }
}
