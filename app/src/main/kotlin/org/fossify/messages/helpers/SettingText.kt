package org.fossify.messages.helpers

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.messages.R

/** The short name of a setting, and the plain explanation shown in grey under it. */
class SettingText(val titleRes: Int, val hintRes: Int?)

private const val HINT_SIZE = 0.85f
private const val HINT_ALPHA = 180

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
)

/**
 * Gives [row] its short name, with its explanation under it in smaller grey text. The name goes
 * on the switch of a switch row, otherwise on the row's label.
 */
fun Context.applySettingText(row: View) {
    val settingText = SETTING_TEXTS[row.id] ?: return
    val target = findTarget(row) ?: return
    val text = SpannableStringBuilder(getString(settingText.titleRes))
    settingText.hintRes?.let { hintRes ->
        val start = text.length
        text.append("\n").append(getString(hintRes))
        val grey = ColorUtils.setAlphaComponent(getProperTextColor(), HINT_ALPHA)
        text.setSpan(RelativeSizeSpan(HINT_SIZE), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        text.setSpan(ForegroundColorSpan(grey), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    target.text = text
}

private fun Context.findTarget(row: View): TextView? {
    val texts = collectTexts(row)
    return texts.firstOrNull { it is CompoundButton }
        ?: texts.firstOrNull { it.id != View.NO_ID && resources.getResourceEntryName(it.id).endsWith("_label") }
        ?: texts.firstOrNull()
}

private fun collectTexts(view: View): List<TextView> = when (view) {
    is TextView -> listOf(view)
    is ViewGroup -> (0 until view.childCount).flatMap { collectTexts(view.getChildAt(it)) }
    else -> emptyList()
}
