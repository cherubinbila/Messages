package org.fossify.messages.activities

import android.content.ActivityNotFoundException
import android.graphics.Typeface
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.formatTime
import org.fossify.commons.extensions.getAppIconColors
import org.fossify.commons.extensions.getFilenameFromUri
import org.fossify.commons.extensions.getTextSize
import org.fossify.commons.extensions.isFontFile
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.FONT_TYPE_CUSTOM
import org.fossify.commons.helpers.FONT_TYPE_MONOSPACE
import org.fossify.commons.helpers.FONT_TYPE_SYSTEM_DEFAULT
import org.fossify.commons.helpers.FontHelper
import org.fossify.commons.helpers.isSPlus
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.commons.R as CommonsR
import org.fossify.messages.dialogs.ConfirmationDialog
import org.fossify.messages.dialogs.RadioGroupDialog
import org.fossify.messages.helpers.ThemeChoice
import org.fossify.messages.helpers.ThemeColors
import org.fossify.messages.ui.dialogs.showColorPicker
import org.fossify.messages.ui.dialogs.showSwatchPicker
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.SettingItem
import org.fossify.messages.ui.settings.SettingsPageScreen
import org.fossify.messages.ui.settings.SettingsSection
import org.fossify.messages.ui.settings.ThemeHeader
import org.fossify.messages.ui.settings.ThemeHeaderActions
import org.fossify.messages.ui.settings.ThemeHeaderModel
import org.fossify.messages.ui.settings.ThemeTile
import org.fossify.messages.ui.updateSystemBars
import org.fossify.messages.helpers.safeFontName
import org.fossify.messages.helpers.applyAppIconColor
import org.fossify.messages.helpers.shownAppIconColor
import java.io.File
import java.io.IOException

/**
 * "Colors and theme", drawn with Compose in place of Fossify's screen: the bubbles as they look,
 * the themes as tiles, the main color, the wallpaper's colors, custom text and page colors, the
 * app icon's color and the font. Every change applies at once, to this screen too.
 */
@Suppress("TooManyFunctions") // One page: each setting and the dialog that changes it
class ThemeActivity : SimpleActivity() {
    private var version by mutableIntStateOf(0)

    private val fontPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::useFontFile)
    }

    override fun onResume() {
        super.onResume()
        setMessagesContent(themeKey = { version }) { Page() }
    }

    @Composable
    private fun Page() {
        val shown = version
        val density = LocalDensity.current
        val textSize = remember(shown) { with(density) { getTextSize().toSp() } }
        val time = remember { System.currentTimeMillis().formatTime(this) }
        val choice = remember(shown) { ThemeColors.current(this) }
        SettingsPageScreen(
            title = getString(R.string.theme_screen_title),
            sections = remember(shown) { buildSections(choice) },
            highlightId = null,
            onBack = ::finish,
            header = { ThemeHeader(headerModel(choice), headerActions, textSize, time) },
        )
    }

    private fun headerModel(choice: ThemeChoice): ThemeHeaderModel {
        val tiles = buildList {
            add(tile(ThemeChoice.LIGHT, CommonsR.string.light_theme))
            add(tile(ThemeChoice.DARK, CommonsR.string.dark_theme))
            add(tile(ThemeChoice.BLACK, R.string.theme_black))
            if (isSPlus()) add(tile(ThemeChoice.SYSTEM, R.string.theme_system))
            if (choice == ThemeChoice.CUSTOM) add(tile(ThemeChoice.CUSTOM, R.string.theme_custom))
        }
        return ThemeHeaderModel(
            tiles = tiles,
            selectedTile = choice.ordinal,
            swatches = ThemeColors.swatches(this, baseConfig.primaryColor),
            primary = baseConfig.primaryColor,
            materialYou = if (isSPlus()) baseConfig.isSystemThemeEnabled else null,
        )
    }

    private fun tile(choice: ThemeChoice, labelRes: Int): ThemeTile {
        val (background, bubble) = ThemeColors.tilePreview(this, choice)
        return ThemeTile(choice.ordinal, getString(labelRes), background, bubble)
    }

    private val headerActions = ThemeHeaderActions(
        onTile = { id -> changed { ThemeColors.apply(this, ThemeChoice.entries[id]) } },
        onSwatch = { color -> changed { ThemeColors.setMainColor(this, color) } },
        onOtherColor = {
            val title = getString(CommonsR.string.primary_color)
            showColorPicker(title, baseConfig.primaryColor, ThemeColors.swatches(this, baseConfig.primaryColor)) {
                changed { ThemeColors.setMainColor(this, it) }
            }
        },
        onMaterialYou = { on -> changed { baseConfig.isSystemThemeEnabled = on } },
    )

    private fun buildSections(choice: ThemeChoice): List<SettingsSection> = buildList {
        if (choice != ThemeChoice.SYSTEM) {
            add(
                SettingsSection(
                    getString(R.string.theme_custom_colors),
                    listOf(
                        colorRow(TEXT_ROW, CommonsR.string.text_color, baseConfig.textColor) {
                            pickCustom(CommonsR.string.text_color, baseConfig.textColor) { baseConfig.textColor = it }
                        },
                        colorRow(BACKGROUND_ROW, CommonsR.string.background_color, baseConfig.backgroundColor) {
                            pickCustom(CommonsR.string.background_color, baseConfig.backgroundColor) {
                                baseConfig.backgroundColor = it
                            }
                        },
                    ),
                )
            )
        }
        add(
            SettingsSection(
                getString(R.string.theme_icon_and_font),
                listOf(
                    colorRow(ICON_ROW, CommonsR.string.app_icon_color, shownAppIconColor()) { pickIconColor() },
                    SettingItem(FONT_ROW, getString(CommonsR.string.app_font), value = fontName()) { pickFont() },
                ),
            )
        )
    }

    private fun colorRow(id: Int, titleRes: Int, color: Int, onClick: () -> Unit) =
        SettingItem(id, getString(titleRes), onClick = onClick).apply { swatch = color }

    private fun pickCustom(titleRes: Int, initial: Int, save: (Int) -> Unit) {
        showColorPicker(getString(titleRes), initial, ThemeColors.PAGE_COLORS) { color ->
            changed {
                baseConfig.isSystemThemeEnabled = false
                save(color)
            }
        }
    }

    private fun pickIconColor() {
        val pick = {
            val title = getString(CommonsR.string.app_icon_color)
            showSwatchPicker(title, getAppIconColors(), shownAppIconColor()) {
                changed {
                    baseConfig.appIconColor = it
                    applyAppIconColor(it)
                }
            }
        }
        if (baseConfig.wasAppIconCustomizationWarningShown) {
            pick()
        } else {
            val warning = CommonsR.string.app_icon_color_warning
            ConfirmationDialog(this, messageId = warning, positive = CommonsR.string.ok, negative = 0) {
                baseConfig.wasAppIconCustomizationWarningShown = true
                pick()
            }
        }
    }

    private fun fontName() = when (baseConfig.fontType) {
        FONT_TYPE_MONOSPACE -> getString(org.fossify.commons.R.string.font_monospace)
        FONT_TYPE_CUSTOM -> baseConfig.fontName.ifEmpty { getString(CommonsR.string.system_default) }
        else -> getString(org.fossify.commons.R.string.system_default)
    }

    private fun pickFont() {
        val items = arrayListOf(
            RadioItem(FONT_TYPE_SYSTEM_DEFAULT, getString(org.fossify.commons.R.string.system_default)),
            RadioItem(FONT_TYPE_MONOSPACE, getString(org.fossify.commons.R.string.font_monospace)),
            RadioItem(FONT_TYPE_CUSTOM, getString(org.fossify.commons.R.string.select_font_file)),
        )
        RadioGroupDialog(this, items, baseConfig.fontType) { type ->
            if (type == FONT_TYPE_CUSTOM) {
                try {
                    fontPicker.launch(FONT_TYPES)
                } catch (ignored: ActivityNotFoundException) {
                    toast(org.fossify.commons.R.string.system_service_disabled)
                }
            } else {
                changed {
                    baseConfig.fontType = type as Int
                    baseConfig.fontName = ""
                }
            }
        }
    }

    /**
     * Keeps a font file the user picked, once it proved to be a readable font. The name comes from
     * whichever app provides the file, so only its last part is kept: it can never point elsewhere.
     */
    private fun useFontFile(uri: Uri) {
        val fileName = safeFontName(getFilenameFromUri(uri))?.takeIf { it.isFontFile() }
        val data = runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        val saved = fileName != null && data != null && isReadableFont(data) &&
            FontHelper.saveFontData(this, data, fileName)
        if (!saved || fileName == null) {
            toast(CommonsR.string.invalid_font_file)
            return
        }
        changed {
            baseConfig.fontType = FONT_TYPE_CUSTOM
            baseConfig.fontName = fileName
        }
    }

    /** Whether [data] opens as a font, tried in a temporary file of the app's own naming. */
    private fun isReadableFont(data: ByteArray): Boolean {
        var probe: File? = null
        return try {
            probe = File.createTempFile("font", ".probe", cacheDir).apply { writeBytes(data) }
            Typeface.createFromFile(probe) != null
        } catch (ignored: IOException) {
            false
        } catch (ignored: RuntimeException) {
            false
        } finally {
            probe?.delete()
        }
    }

    /** Applies a change, then draws this screen, its bars and its font again in the new look. */
    private fun changed(change: () -> Unit) {
        change()
        FontHelper.clearCache()
        version++
        updateSystemBars()
    }

    companion object {
        private const val TEXT_ROW = 1
        private const val BACKGROUND_ROW = 2
        private const val ICON_ROW = 3
        private const val FONT_ROW = 4
        private val FONT_TYPES = arrayOf(
            "font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "*/*",
        )
    }
}
