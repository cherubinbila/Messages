package org.fossify.messages.helpers

import org.fossify.messages.R

/**
 * The categories of the settings, each with its settings in labelled groups. The settings home
 * lists them; a category opens the settings page showing its groups.
 */
enum class SettingsCategory(
    val titleRes: Int,
    val summaryRes: Int,
    val iconRes: Int,
    /** Tile colors: light background and icon, then dark background and icon. */
    val tones: IntArray,
    val groups: List<SettingsGroup>,
) {
    APPEARANCE(
        R.string.settings_appearance, R.string.settings_appearance_summary, R.drawable.ic_palette_vector,
        intArrayOf(0xFFEDE6FD.toInt(), 0xFF5B21B6.toInt(), 0xFF352B52.toInt(), 0xFFCDB8FA.toInt()),
        listOf(
            SettingsGroup(null, listOf(R.id.settings_color_customization_holder)),
            SettingsGroup(null, listOf(R.id.settings_font_size_holder)),
            SettingsGroup(
                R.string.setting_group_display,
                listOf(
                    R.id.settings_show_reactions_as_emojis_holder, R.id.settings_change_date_time_format_holder,
                    R.id.settings_language_holder, R.id.settings_use_english_holder,
                )
            ),
        )
    ),
    CONVERSATIONS(
        R.string.settings_conversations, R.string.settings_conversations_summary, R.drawable.ic_chat_bubble_vector,
        intArrayOf(0xFFE1EAFD.toInt(), 0xFF1E40AF.toInt(), 0xFF24324F.toInt(), 0xFFAFC6F8.toInt()),
        listOf(
            SettingsGroup(
                R.string.setting_group_gestures,
                listOf(R.id.settings_swipe_right_holder, R.id.settings_swipe_left_holder)
            ),
            SettingsGroup(R.string.setting_group_replies, listOf(R.id.settings_manage_quick_replies_holder)),
        )
    ),
    SENDING(
        R.string.settings_sending, R.string.settings_sending_summary, R.drawable.ic_send_vector,
        intArrayOf(0xFFDDF2E4.toInt(), 0xFF1F6A3A.toInt(), 0xFF1F3A29.toInt(), 0xFF9ED7AE.toInt()),
        listOf(
            SettingsGroup(
                R.string.setting_group_before_sending,
                listOf(
                    R.id.settings_undo_send_holder, R.id.settings_save_sms_characters_holder,
                    R.id.settings_use_simple_characters_holder, R.id.settings_show_character_counter_holder,
                    R.id.settings_send_on_enter_holder,
                )
            ),
            SettingsGroup(
                R.string.setting_group_reliability,
                listOf(
                    R.id.settings_enable_delivery_reports_holder, R.id.settings_auto_retry_sms_holder,
                    R.id.settings_custom_smsc_holder, R.id.settings_smsc_sims,
                )
            ),
            SettingsGroup(
                R.string.setting_group_mms,
                listOf(
                    R.id.settings_send_long_message_mms_holder, R.id.settings_send_group_message_mms_holder,
                    R.id.settings_mms_file_size_limit_holder,
                )
            ),
        )
    ),
    NOTIFICATIONS(
        org.fossify.commons.R.string.notifications, R.string.settings_notifications_summary,
        org.fossify.commons.R.drawable.ic_bell_vector,
        intArrayOf(0xFFFDE8D7.toInt(), 0xFF9A3E0C.toInt(), 0xFF45301F.toInt(), 0xFFF5BF94.toInt()),
        listOf(
            SettingsGroup(
                null,
                listOf(
                    R.id.settings_customize_notifications_holder, R.id.settings_lock_screen_visibility_holder,
                    R.id.settings_quick_replies_in_notifications_holder,
                )
            ),
        )
    ),
    BLOCKING(
        R.string.settings_blocking, R.string.settings_blocking_summary, org.fossify.commons.R.drawable.ic_block_vector,
        intArrayOf(0xFFFBE1E1.toInt(), 0xFFA51D1D.toInt(), 0xFF47262A.toInt(), 0xFFF2A9A9.toInt()),
        listOf(
            SettingsGroup(
                null,
                listOf(
                    R.id.settings_manage_blocked_numbers_holder, R.id.settings_manage_blocked_keywords_holder,
                    R.id.settings_keep_blocked_messages_in_spam_holder,
                )
            ),
        )
    ),
    BACKUP(
        R.string.settings_backup, R.string.settings_backup_summary, R.drawable.ic_backup_vector,
        intArrayOf(0xFFD9F1EE.toInt(), 0xFF0F625A.toInt(), 0xFF1D3B38.toInt(), 0xFF94D8CF.toInt()),
        listOf(
            SettingsGroup(
                R.string.setting_group_auto_backup,
                listOf(
                    R.id.settings_auto_backup_holder, R.id.settings_auto_backup_folder_holder,
                    R.id.settings_auto_backup_frequency_holder, R.id.settings_auto_backup_keep_holder,
                    R.id.settings_auto_backup_now_holder,
                )
            ),
            SettingsGroup(
                R.string.setting_group_transfer,
                listOf(R.id.settings_export_messages_holder, R.id.settings_import_messages_holder)
            ),
        )
    ),
    ARCHIVE(
        R.string.settings_archive_and_bin, R.string.settings_archive_and_bin_summary,
        org.fossify.commons.R.drawable.ic_delete_vector,
        intArrayOf(0xFFE7EAF0.toInt(), 0xFF374151.toInt(), 0xFF30333A.toInt(), 0xFFC9CDD5.toInt()),
        listOf(
            SettingsGroup(R.string.setting_group_archive, listOf(R.id.settings_keep_conversations_archived_holder)),
            SettingsGroup(
                R.string.setting_group_recycle_bin,
                listOf(R.id.settings_use_recycle_bin_holder, R.id.settings_empty_recycle_bin_holder)
            ),
        )
    ),
    SECURITY(
        org.fossify.commons.R.string.security, R.string.settings_security_summary,
        org.fossify.commons.R.drawable.ic_lock_vector,
        intArrayOf(0xFFFBEFD0.toInt(), 0xFF86520A.toInt(), 0xFF433722.toInt(), 0xFFEBCB83.toInt()),
        listOf(
            SettingsGroup(
                null,
                listOf(R.id.settings_app_password_protection_holder, R.id.settings_lock_method_holder),
            ),
            SettingsGroup(
                R.string.setting_group_lock,
                listOf(
                    R.id.settings_lock_change_code_holder,
                    R.id.settings_lock_biometrics_holder,
                    R.id.settings_lock_relock_after_holder,
                ),
            ),
            SettingsGroup(R.string.setting_group_privacy, listOf(R.id.settings_lock_hide_recents_holder)),
        )
    );

    /** Every setting of the category, in order. */
    val rows: List<Int> get() = groups.flatMap { it.rows }

    companion object {
        const val EXTRA_CATEGORY = "settings_category"
        const val EXTRA_HIGHLIGHT_ROW = "settings_highlight_row"

        fun fromName(name: String?) = entries.firstOrNull { it.name == name }
    }
}

/** Settings shown together as one card, under the [labelRes] title when there is one. */
class SettingsGroup(val labelRes: Int?, val rows: List<Int>)
