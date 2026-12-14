package org.fossify.messages.activities

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.messages.helpers.SETTING_TEXTS
import org.fossify.messages.helpers.SearchTextMatcher
import org.fossify.messages.helpers.SettingsCategory
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.SettingsHomeScreen
import org.fossify.messages.ui.settings.SettingsSearchResult

/**
 * The settings home, drawn with Compose: the categories as cards, each opening the settings
 * screen showing its rows, and a search over every setting.
 */
class SettingsHomeActivity : SimpleActivity() {

    private class SearchEntry(val text: String, val result: SettingsSearchResult)

    private val searchIndex by lazy { buildSearchIndex() }
    private var query by mutableStateOf("")

    override fun onResume() {
        super.onResume()
        // Set again on every return, so colors changed meanwhile are taken into account
        setMessagesContent {
            SettingsHomeScreen(
                groups = GROUPS,
                query = query,
                results = search(query),
                onQueryChange = { query = it },
                onOpen = ::openCategory,
                onBack = ::finish,
            )
        }
    }

    private fun search(query: String): List<SettingsSearchResult> {
        val normalized = SearchTextMatcher.normalizeQuery(query)
        if (normalized.isEmpty()) {
            return emptyList()
        }
        return searchIndex.filter { SearchTextMatcher.contains(it.text, normalized) }.map { it.result }
    }

    private fun openCategory(category: SettingsCategory, row: Int?) {
        Intent(this, SettingsActivity::class.java).apply {
            putExtra(SettingsCategory.EXTRA_CATEGORY, category.name)
            row?.let { putExtra(SettingsCategory.EXTRA_HIGHLIGHT_ROW, it) }
            startActivity(this)
        }
    }

    /** Every setting's short name and explanation, by category. */
    private fun buildSearchIndex(): List<SearchEntry> = SettingsCategory.entries.flatMap { category ->
        category.rows.mapNotNull { rowId ->
            val settingText = SETTING_TEXTS[rowId] ?: return@mapNotNull null
            val title = getString(settingText.titleRes)
            val hint = settingText.hintRes?.let(::getString).orEmpty()
            SearchEntry("$title $hint", SettingsSearchResult(title, category, rowId))
        }
    }

    companion object {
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
