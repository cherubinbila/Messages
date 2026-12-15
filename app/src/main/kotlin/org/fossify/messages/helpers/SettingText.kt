package org.fossify.messages.helpers

import org.fossify.messages.R

/** The short name of a setting, and the plain explanation shown in grey under it. */
class SettingText(val titleRes: Int, val hintRes: Int?)

/** The short names and explanations of the settings, by row of the settings layout. */
val SETTING_TEXTS: Map<Int, SettingText> = mapOf(
    R.id.settings_color_customization_holder to
        SettingText(R.string.setting_title_colors, R.string.setting_hint_colors),
    R.id.settings_font_size_holder to SettingText(R.string.setting_title_font_size, null),
    R.id.settings_show_reactions_as_emojis_holder to
        SettingText(R.string.setting_title_reactions, R.string.setting_hint_reactions),
    R.id.settings_change_date_time_format_holder to SettingText(R.string.setting_title_date_format, null),
    R.id.settings_swipe_right_holder to SettingText(R.string.setting_title_swipe_right, null),
    R.id.settings_swipe_left_holder to SettingText(R.string.setting_title_swipe_left, null),
    R.id.settings_manage_quick_replies_holder to
        SettingText(R.string.setting_title_quick_replies, R.string.setting_hint_quick_replies),
    R.id.settings_undo_send_holder to SettingText(R.string.setting_title_undo_send, R.string.setting_hint_undo_send),
    R.id.settings_save_sms_characters_holder to
        SettingText(R.string.setting_title_save_sms, R.string.setting_hint_save_sms),
    R.id.settings_use_simple_characters_holder to
        SettingText(R.string.setting_title_simple_chars, R.string.setting_hint_simple_chars),
    R.id.settings_show_character_counter_holder to
        SettingText(R.string.setting_title_counter, R.string.setting_hint_counter),
    R.id.settings_send_on_enter_holder to
        SettingText(R.string.setting_title_send_on_enter, R.string.setting_hint_send_on_enter),
    R.id.settings_enable_delivery_reports_holder to
        SettingText(R.string.setting_title_delivery, R.string.setting_hint_delivery),
    R.id.settings_auto_retry_sms_holder to
        SettingText(R.string.setting_title_auto_retry, R.string.setting_hint_auto_retry),
    R.id.settings_custom_smsc_holder to SettingText(R.string.setting_title_smsc, R.string.setting_hint_smsc),
    R.id.settings_send_long_message_mms_holder to
        SettingText(R.string.setting_title_long_mms, R.string.setting_hint_long_mms),
    R.id.settings_send_group_message_mms_holder to
        SettingText(R.string.setting_title_group_mms, R.string.setting_hint_group_mms),
    R.id.settings_mms_file_size_limit_holder to
        SettingText(R.string.setting_title_mms_size, R.string.setting_hint_mms_size),
    R.id.settings_customize_notifications_holder to
        SettingText(R.string.setting_title_notif, R.string.setting_hint_notif),
    R.id.settings_lock_screen_visibility_holder to SettingText(R.string.setting_title_lock_screen, null),
    R.id.settings_quick_replies_in_notifications_holder to
        SettingText(R.string.setting_title_notif_replies, R.string.setting_hint_notif_replies),
    R.id.settings_manage_blocked_numbers_holder to
        SettingText(R.string.setting_title_blocked_numbers, R.string.setting_hint_blocked_numbers),
    R.id.settings_manage_blocked_keywords_holder to
        SettingText(R.string.setting_title_blocked_keywords, R.string.setting_hint_blocked_keywords),
    R.id.settings_keep_blocked_messages_in_spam_holder to
        SettingText(R.string.setting_title_keep_spam, R.string.setting_hint_keep_spam),
    R.id.settings_auto_backup_holder to
        SettingText(R.string.setting_title_auto_backup, R.string.setting_hint_auto_backup),
    R.id.settings_export_messages_holder to SettingText(R.string.setting_title_export, R.string.setting_hint_export),
    R.id.settings_import_messages_holder to SettingText(R.string.setting_title_import, R.string.setting_hint_import),
    R.id.settings_keep_conversations_archived_holder to
        SettingText(R.string.setting_title_keep_archived, R.string.setting_hint_keep_archived),
    R.id.settings_use_recycle_bin_holder to
        SettingText(R.string.setting_title_recycle_bin, R.string.setting_hint_recycle_bin),
    R.id.settings_app_password_protection_holder to
        SettingText(R.string.setting_title_lock_app, R.string.setting_hint_lock_app),
    R.id.settings_lock_method_holder to
        SettingText(R.string.setting_title_lock_method, R.string.setting_hint_lock_device),
    R.id.settings_lock_change_code_holder to SettingText(R.string.setting_title_change_code, null),
    R.id.settings_lock_biometrics_holder to
        SettingText(R.string.setting_title_lock_biometrics, R.string.setting_hint_lock_biometrics),
    R.id.settings_lock_relock_after_holder to
        SettingText(R.string.setting_title_relock_after, R.string.setting_hint_relock_after),
    R.id.settings_lock_hide_recents_holder to
        SettingText(R.string.setting_title_hide_recents, R.string.setting_hint_hide_recents),
    R.id.settings_language_holder to SettingText(org.fossify.commons.R.string.language, R.string.setting_hint_language),
    R.id.settings_use_english_holder to
        SettingText(org.fossify.commons.R.string.use_english_language, R.string.setting_hint_use_english),
    R.id.settings_auto_backup_folder_holder to SettingText(R.string.auto_backup_folder, null),
    R.id.settings_auto_backup_frequency_holder to SettingText(R.string.auto_backup_frequency, null),
    R.id.settings_auto_backup_keep_holder to SettingText(R.string.auto_backup_keep, null),
    R.id.settings_auto_backup_now_holder to SettingText(R.string.auto_backup_now, null),
    R.id.settings_empty_recycle_bin_holder to SettingText(org.fossify.commons.R.string.empty_recycle_bin, null),
)
