package org.fossify.messages.activities

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.messages.R
import org.fossify.messages.applock.LockStore
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.getActiveSims
import org.fossify.messages.extensions.isCustomSmscEnabled
import org.fossify.messages.helpers.SETTING_TEXTS
import org.fossify.messages.helpers.SearchTextMatcher
import org.fossify.messages.helpers.SettingsCategory
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.SettingsHomeScreen
import org.fossify.messages.ui.settings.SettingsSearchResult
import java.util.Locale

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
        return searchIndex.filter { SearchTextMatcher.contains(it.text, normalized) }.mapNotNull { entry ->
            val result = entry.result
            shownRow(result.row)?.let { SettingsSearchResult(result.title, result.category, it) }
        }
    }

    /**
     * The line a result points to: the setting itself when this device shows it, the switch it
     * depends on while that one is off, or null when this device never shows it.
     */
    private fun shownRow(row: Int): Int? = when (row) {
        R.id.settings_language_holder -> row.takeIf { isTiramisuPlus() }
        R.id.settings_use_english_holder -> row.takeIf { isUseEnglishShown() }
        R.id.settings_custom_smsc_holder, R.id.settings_smsc_sims -> smscRow(row)
        R.id.settings_empty_recycle_bin_holder ->
            if (config.useRecycleBin) row else R.id.settings_use_recycle_bin_holder
        in LOCK_ROWS -> lockRow(row)
        in AUTO_BACKUP_ROWS ->
            if (config.autoBackup && config.autoBackupTreeUri.isNotEmpty()) row else R.id.settings_auto_backup_holder
        else -> row
    }

    /** The service center lines, shown only with a SIM, the numbers only with custom ones on. */
    private fun smscRow(row: Int): Int? = when {
        getActiveSims().isEmpty() -> null
        row == R.id.settings_custom_smsc_holder || isCustomSmscEnabled() -> row
        else -> R.id.settings_custom_smsc_holder
    }

    /** A line of the lock, shown only while the lock is on, some only with the app's code. */
    private fun lockRow(row: Int): Int {
        val store = LockStore(this)
        val needsPin = row == R.id.settings_lock_change_code_holder || row == R.id.settings_lock_biometrics_holder
        val isShown = store.isEnabled && (!needsPin || store.method == LockStore.METHOD_PIN)
        return if (isShown) row else R.id.settings_app_password_protection_holder
    }

    private fun isUseEnglishShown() =
        (config.wasUseEnglishToggled || Locale.getDefault().language != "en") && !isTiramisuPlus()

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
        private val LOCK_ROWS = setOf(
            R.id.settings_lock_method_holder, R.id.settings_lock_change_code_holder,
            R.id.settings_lock_biometrics_holder, R.id.settings_lock_relock_after_holder,
        )
        private val AUTO_BACKUP_ROWS = setOf(
            R.id.settings_auto_backup_folder_holder, R.id.settings_auto_backup_frequency_holder,
            R.id.settings_auto_backup_keep_holder, R.id.settings_auto_backup_now_holder,
        )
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
