package org.fossify.messages.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.widget.doAfterTextChanged
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.messages.databinding.ActivitySettingsBinding
import org.fossify.messages.databinding.ActivitySettingsHomeBinding
import org.fossify.messages.databinding.ItemSettingsCategoryBinding
import org.fossify.messages.helpers.SETTING_TEXTS
import org.fossify.messages.helpers.SearchTextMatcher
import org.fossify.messages.helpers.SettingsCategory
import org.fossify.messages.helpers.getSurfaceColor
import org.fossify.messages.helpers.roundedBackground
import org.fossify.messages.helpers.styleAsCard

/**
 * The settings home: the categories as cards, each opening the settings screen showing its rows,
 * and a search over every setting.
 */
class SettingsHomeActivity : SimpleActivity() {

    private class SearchEntry(val text: String, val title: String, val category: SettingsCategory, val row: Int)

    private val binding by viewBinding(ActivitySettingsHomeBinding::inflate)
    private val searchIndex by lazy { buildSearchIndex() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.settingsHomeScrollview))
        setupMaterialScrollListener(
            scrollingView = binding.settingsHomeScrollview,
            topAppBar = binding.settingsHomeAppbar
        )
        binding.settingsSearch.doAfterTextChanged { showSearch(it?.toString().orEmpty()) }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.settingsHomeAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.settingsHomeScrollview)
        binding.settingsSearchPill.background = roundedBackground(getSurfaceColor(), PILL_RADIUS_DP)
        binding.settingsSearchIcon.applyColorFilter(getProperTextColor())
        showCategories()
        showSearch(binding.settingsSearch.text?.toString().orEmpty())
    }

    private fun showCategories() {
        val container = binding.settingsCategories
        container.removeAllViews()
        val isDark = ColorUtils.calculateLuminance(getProperBackgroundColor()) < DARK_LUMINANCE
        GROUPS.forEachIndexed { groupIndex, group ->
            val rows = group.map { category ->
                ItemSettingsCategoryBinding.inflate(layoutInflater, container, false).apply {
                    bindCategory(this, category, isDark)
                    root.setOnClickListener { openCategory(category, null) }
                    container.addView(root)
                }.root
            }
            styleAsCard(rows, topMarginDp = if (groupIndex == 0) 0f else GROUP_GAP_DP)
        }
    }

    private fun bindCategory(row: ItemSettingsCategoryBinding, category: SettingsCategory, isDark: Boolean) {
        // The tones hold the light tile and icon colors, then the dark ones
        val offset = if (isDark) DARK_TONES_OFFSET else 0
        val tileColor = category.tones[offset]
        val iconColor = category.tones[offset + 1]
        row.settingsCategoryIcon.apply {
            setImageResource(category.iconRes)
            applyColorFilter(iconColor)
            background = roundedBackground(tileColor, TILE_RADIUS_DP)
        }
        row.settingsCategoryTitle.setText(category.titleRes)
        row.settingsCategorySummary.setText(category.summaryRes)
        val textColor = getProperTextColor()
        row.settingsCategoryTitle.setTextColor(textColor)
        row.settingsCategorySummary.setTextColor(textColor)
        row.settingsCategoryChevron.applyColorFilter(textColor)
    }

    private fun showSearch(query: String) {
        val normalized = SearchTextMatcher.normalizeQuery(query)
        val isSearching = normalized.isNotEmpty()
        binding.settingsCategories.beVisibleIf(!isSearching)

        val results = binding.settingsSearchResults
        results.removeAllViews()
        val matches = if (isSearching) {
            searchIndex.filter { SearchTextMatcher.contains(it.text, normalized) }
        } else {
            emptyList()
        }
        results.beVisibleIf(matches.isNotEmpty())
        binding.settingsNoResults.beVisibleIf(isSearching && matches.isEmpty())

        val isDark = ColorUtils.calculateLuminance(getProperBackgroundColor()) < DARK_LUMINANCE
        val rows = matches.map { entry ->
            ItemSettingsCategoryBinding.inflate(layoutInflater, results, false).apply {
                bindCategory(this, entry.category, isDark)
                settingsCategoryTitle.text = entry.title
                settingsCategorySummary.setText(entry.category.titleRes)
                root.setOnClickListener { openCategory(entry.category, entry.row) }
                results.addView(root)
            }.root
        }
        styleAsCard(rows)
    }

    private fun openCategory(category: SettingsCategory, row: Int?) {
        Intent(this, SettingsActivity::class.java).apply {
            putExtra(SettingsCategory.EXTRA_CATEGORY, category.name)
            row?.let { putExtra(SettingsCategory.EXTRA_HIGHLIGHT_ROW, it) }
            startActivity(this)
        }
    }

    /** Every setting's words, read from the settings layout itself so the index never goes stale. */
    private fun buildSearchIndex(): List<SearchEntry> {
        val layout = ActivitySettingsBinding.inflate(layoutInflater).root
        return SettingsCategory.entries.flatMap { category ->
            category.rows.mapNotNull { rowId ->
                val texts = layout.findViewById<View>(rowId)?.let(::collectTexts).orEmpty()
                val settingText = SETTING_TEXTS[rowId]
                val title = settingText?.let { getString(it.titleRes) } ?: texts.firstOrNull() ?: return@mapNotNull null
                val hint = settingText?.hintRes?.let(::getString).orEmpty()
                SearchEntry((texts + title + hint).joinToString(" "), title, category, rowId)
            }
        }
    }

    private fun collectTexts(view: View): List<String> = when (view) {
        is TextView -> listOfNotNull(view.text?.toString()?.takeIf { it.isNotBlank() })
        is ViewGroup -> (0 until view.childCount).flatMap { collectTexts(view.getChildAt(it)) }
        else -> emptyList()
    }

    companion object {
        private const val PILL_RADIUS_DP = 999f
        private const val TILE_RADIUS_DP = 13f
        private const val GROUP_GAP_DP = 14f
        private const val DARK_LUMINANCE = 0.5
        private const val DARK_TONES_OFFSET = 2

        private val GROUPS = listOf(
            listOf(
                SettingsCategory.APPEARANCE, SettingsCategory.CONVERSATIONS,
                SettingsCategory.SENDING, SettingsCategory.NOTIFICATIONS,
            ),
            listOf(
                SettingsCategory.BLOCKING, SettingsCategory.BACKUP,
                SettingsCategory.ARCHIVE, SettingsCategory.SECURITY,
            ),
        )
    }
}
