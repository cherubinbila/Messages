package org.fossify.messages.ui.settings

import org.fossify.messages.helpers.SettingsCategory

/** A setting found by the search: its name, the category holding it, and its row there. */
class SettingsSearchResult(val title: String, val category: SettingsCategory, val row: Int)
