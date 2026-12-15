package org.fossify.messages.activities

import android.content.Intent
import android.net.Uri
import android.telephony.SubscriptionInfo
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import org.fossify.commons.activities.ManageBlockedNumbersActivity
import org.fossify.messages.dialogs.ChangeDateTimeFormatDialog
import org.fossify.messages.dialogs.ConfirmationDialog
import org.fossify.messages.dialogs.RadioGroupDialog
import org.fossify.commons.dialogs.SecurityDialog
import org.fossify.commons.extensions.formatDate
import org.fossify.commons.extensions.formatTime
import org.fossify.commons.extensions.getBlockedNumbers
import org.fossify.commons.extensions.getTextSize
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.FONT_SIZE_EXTRA_LARGE
import org.fossify.commons.helpers.FONT_SIZE_LARGE
import org.fossify.commons.helpers.FONT_SIZE_MEDIUM
import org.fossify.commons.helpers.FONT_SIZE_SMALL
import org.fossify.commons.helpers.PROTECTION_FINGERPRINT
import org.fossify.commons.helpers.SHOW_ALL_TABS
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.dialogs.ExportMessagesDialog
import org.fossify.messages.dialogs.SmscDialog
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.emptyMessagesRecycleBin
import org.fossify.messages.extensions.getActiveSims
import org.fossify.messages.extensions.getCustomSmsc
import org.fossify.messages.extensions.getSimSmsc
import org.fossify.messages.extensions.isCustomSmscEnabled
import org.fossify.messages.extensions.messagesDB
import org.fossify.messages.extensions.setCustomSmscEnabled
import org.fossify.messages.extensions.showQuickRepliesInNotifications
import org.fossify.messages.helpers.FILE_SIZE_100_KB
import org.fossify.messages.helpers.FILE_SIZE_1_MB
import org.fossify.messages.helpers.FILE_SIZE_200_KB
import org.fossify.messages.helpers.FILE_SIZE_2_MB
import org.fossify.messages.helpers.FILE_SIZE_300_KB
import org.fossify.messages.helpers.FILE_SIZE_600_KB
import org.fossify.messages.helpers.FILE_SIZE_NONE
import org.fossify.messages.helpers.LOCK_SCREEN_NOTHING
import org.fossify.messages.helpers.LOCK_SCREEN_SENDER
import org.fossify.messages.helpers.LOCK_SCREEN_SENDER_MESSAGE
import org.fossify.messages.helpers.MessagesImporter
import org.fossify.messages.helpers.SETTING_TEXTS
import org.fossify.messages.helpers.SWIPE_ACTION_ARCHIVE
import org.fossify.messages.helpers.SWIPE_ACTION_DELETE
import org.fossify.messages.helpers.SWIPE_ACTION_MARK_READ
import org.fossify.messages.helpers.SWIPE_ACTION_NONE
import org.fossify.messages.helpers.SettingsCategory
import org.fossify.messages.helpers.autoRetrySms
import org.fossify.messages.helpers.getAutoBackupFolderName
import org.fossify.messages.helpers.getUndoSendDelayText
import org.fossify.messages.helpers.pickUndoSendDelay
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.helpers.runAutoBackup
import org.fossify.messages.helpers.scheduleAutoBackup
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.SegmentOption
import org.fossify.messages.ui.settings.SettingEntry
import org.fossify.messages.ui.settings.SettingItem
import org.fossify.messages.ui.settings.SettingSegments
import org.fossify.messages.ui.settings.SettingsPageScreen
import org.fossify.messages.ui.settings.SettingsPreview
import org.fossify.messages.ui.settings.SettingsSection
import java.util.Locale
import kotlin.system.exitProcess

private const val DAYS_IN_WEEK = 7

@Suppress("MagicNumber") // The choices themselves
private val AUTO_BACKUP_KEEP_CHOICES = listOf(1, 3, 5, 10)

@Suppress("MagicNumber") // The size each "A" of the text size choice is drawn at
private val FONT_SIZE_SAMPLES = listOf(
    FONT_SIZE_SMALL to 13f, FONT_SIZE_MEDIUM to 16f, FONT_SIZE_LARGE to 19f, FONT_SIZE_EXTRA_LARGE to 22f,
)

/**
 * A settings page, drawn with Compose: the settings of the category picked on the settings home,
 * in labelled cards; opened without a category, all of them. Every change takes effect at once,
 * as before, and the page is rebuilt from the saved values.
 */
@Suppress("TooManyFunctions") // One small function per setting
class SettingsActivity : SimpleActivity() {
    private var version by mutableIntStateOf(0)
    private var blockedNumbersAtPause = -1
    private var recycleBinMessages = 0
    private val simSmsc = HashMap<Int, String>()
    private val messagesFileType = "application/json"
    private val messageImportFileTypes = buildList {
        add("application/json")
        add("application/xml")
        add("text/xml")
        if (!isQPlus()) {
            add("application/octet-stream")
        }
    }

    private val category by lazy {
        SettingsCategory.fromName(intent.getStringExtra(SettingsCategory.EXTRA_CATEGORY))
    }
    private val highlightRow by lazy {
        intent.getIntExtra(SettingsCategory.EXTRA_HIGHLIGHT_ROW, View.NO_ID).takeIf { it != View.NO_ID }
    }

    private val getContent =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                ensureBackgroundThread {
                    MessagesImporter(this).importMessages(uri)
                }
            }
        }

    private var exportMessagesDialog: ExportMessagesDialog? = null

    private val saveDocument =
        registerForActivityResult(ActivityResultContracts.CreateDocument(messagesFileType)) { uri ->
            if (uri != null) {
                toast(org.fossify.commons.R.string.exporting)
                exportMessagesDialog?.exportMessages(uri)
            }
        }

    private var isBackingUp = false

    private val pickAutoBackupFolder =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                setAutoBackupFolder(uri)
            }
            refresh()
        }

    // Each setting's lines, by setting id
    private val builders: Map<Int, () -> List<SettingEntry>> by lazy {
        mapOf(
            R.id.settings_color_customization_holder to ::colorsEntry,
            R.id.settings_font_size_holder to ::fontSizeEntry,
            R.id.settings_show_reactions_as_emojis_holder to {
                switch(R.id.settings_show_reactions_as_emojis_holder, config.showReactionsAsEmojis) {
                    config.showReactionsAsEmojis = it
                }
            },
            R.id.settings_change_date_time_format_holder to {
                entry(R.id.settings_change_date_time_format_holder) {
                    ChangeDateTimeFormatDialog(this) {
                        refreshConversations()
                        refresh()
                    }
                }
            },
            R.id.settings_language_holder to ::languageEntry,
            R.id.settings_use_english_holder to ::useEnglishEntry,
            R.id.settings_swipe_right_holder to {
                entry(R.id.settings_swipe_right_holder, getSwipeActionText(config.swipeRightAction)) {
                    pickSwipeAction(config.swipeRightAction) { config.swipeRightAction = it }
                }
            },
            R.id.settings_swipe_left_holder to {
                entry(R.id.settings_swipe_left_holder, getSwipeActionText(config.swipeLeftAction)) {
                    pickSwipeAction(config.swipeLeftAction) { config.swipeLeftAction = it }
                }
            },
            R.id.settings_manage_quick_replies_holder to {
                entry(R.id.settings_manage_quick_replies_holder) {
                    startActivity(Intent(this, ManageQuickRepliesActivity::class.java))
                }
            },
        ) + sendingBuilders() + notificationBuilders() + backupBuilders() + archiveBuilders()
    }

    private fun sendingBuilders(): Map<Int, () -> List<SettingEntry>> = mapOf(
        R.id.settings_undo_send_holder to {
            entry(R.id.settings_undo_send_holder, getUndoSendDelayText(config.undoSendDelay)) {
                pickUndoSendDelay(::refresh)
            }
        },
        R.id.settings_save_sms_characters_holder to {
            // Removing all the accents already saves these characters
            if (config.useSimpleCharacters) {
                emptyList()
            } else {
                switch(R.id.settings_save_sms_characters_holder, config.saveSmsCharacters) {
                    config.saveSmsCharacters = it
                }
            }
        },
        R.id.settings_use_simple_characters_holder to {
            switch(R.id.settings_use_simple_characters_holder, config.useSimpleCharacters) {
                config.useSimpleCharacters = it
            }
        },
        R.id.settings_show_character_counter_holder to {
            switch(R.id.settings_show_character_counter_holder, config.showCharacterCounter) {
                config.showCharacterCounter = it
            }
        },
        R.id.settings_send_on_enter_holder to {
            switch(R.id.settings_send_on_enter_holder, config.sendOnEnter) { config.sendOnEnter = it }
        },
        R.id.settings_enable_delivery_reports_holder to {
            switch(R.id.settings_enable_delivery_reports_holder, config.enableDeliveryReports) {
                config.enableDeliveryReports = it
            }
        },
        R.id.settings_auto_retry_sms_holder to {
            switch(R.id.settings_auto_retry_sms_holder, autoRetrySms) { autoRetrySms = it }
        },
        R.id.settings_custom_smsc_holder to ::customSmscEntry,
        R.id.settings_smsc_sims to ::smscSimEntries,
        R.id.settings_send_long_message_mms_holder to {
            switch(R.id.settings_send_long_message_mms_holder, config.sendLongMessageMMS) {
                config.sendLongMessageMMS = it
            }
        },
        R.id.settings_send_group_message_mms_holder to {
            switch(R.id.settings_send_group_message_mms_holder, config.sendGroupMessageMMS) {
                config.sendGroupMessageMMS = it
            }
        },
        R.id.settings_mms_file_size_limit_holder to {
            entry(R.id.settings_mms_file_size_limit_holder, getMMSFileLimitText(), onClick = ::pickMmsFileSizeLimit)
        },
    )

    private fun notificationBuilders(): Map<Int, () -> List<SettingEntry>> = mapOf(
        R.id.settings_customize_notifications_holder to {
            entry(R.id.settings_customize_notifications_holder) { launchCustomizeNotificationsIntent() }
        },
        R.id.settings_lock_screen_visibility_holder to {
            entry(R.id.settings_lock_screen_visibility_holder, getLockScreenVisibilityText()) {
                pickLockScreenVisibility()
            }
        },
        R.id.settings_quick_replies_in_notifications_holder to {
            switch(R.id.settings_quick_replies_in_notifications_holder, showQuickRepliesInNotifications) {
                showQuickRepliesInNotifications = it
            }
        },
        R.id.settings_manage_blocked_numbers_holder to {
            entry(R.id.settings_manage_blocked_numbers_holder) {
                startActivity(Intent(this, ManageBlockedNumbersActivity::class.java))
            }
        },
        R.id.settings_manage_blocked_keywords_holder to {
            entry(R.id.settings_manage_blocked_keywords_holder) {
                startActivity(Intent(this, ManageBlockedKeywordsActivity::class.java))
            }
        },
        R.id.settings_keep_blocked_messages_in_spam_holder to {
            switch(R.id.settings_keep_blocked_messages_in_spam_holder, config.keepBlockedMessagesInSpam) {
                config.keepBlockedMessagesInSpam = it
            }
        },
        R.id.settings_app_password_protection_holder to {
            switch(R.id.settings_app_password_protection_holder, config.isAppPasswordProtectionOn) {
                toggleAppPasswordProtection()
            }
        },
    )

    private fun backupBuilders(): Map<Int, () -> List<SettingEntry>> = mapOf(
        R.id.settings_auto_backup_holder to {
            switch(R.id.settings_auto_backup_holder, isAutoBackupOn()) { toggleAutoBackup() }
        },
        R.id.settings_auto_backup_folder_holder to {
            whenAutoBackupOn(R.id.settings_auto_backup_folder_holder, getAutoBackupFolderText()) {
                pickAutoBackupFolder.launch(null)
            }
        },
        R.id.settings_auto_backup_frequency_holder to {
            val frequency = getString(
                if (config.autoBackupIntervalDays == 1) R.string.auto_backup_daily else R.string.auto_backup_weekly
            )
            whenAutoBackupOn(R.id.settings_auto_backup_frequency_holder, frequency, ::pickAutoBackupFrequency)
        },
        R.id.settings_auto_backup_keep_holder to {
            whenAutoBackupOn(R.id.settings_auto_backup_keep_holder, config.autoBackupKeepCount.toString()) {
                val items = AUTO_BACKUP_KEEP_CHOICES.mapTo(ArrayList()) { RadioItem(it, it.toString()) }
                RadioGroupDialog(this, items, config.autoBackupKeepCount) {
                    config.autoBackupKeepCount = it as Int
                    refresh()
                }
            }
        },
        R.id.settings_auto_backup_now_holder to {
            val lastBackup = config.lastAutoBackupTime
            val text = if (lastBackup == 0L) {
                getString(R.string.auto_backup_never)
            } else {
                getString(R.string.auto_backup_last, lastBackup.formatDate(this))
            }
            whenAutoBackupOn(R.id.settings_auto_backup_now_holder, text, ::backUpNow)
        },
        R.id.settings_export_messages_holder to {
            entry(R.id.settings_export_messages_holder) {
                exportMessagesDialog = ExportMessagesDialog(this) { fileName ->
                    saveDocument.launch("$fileName.json")
                }
            }
        },
        R.id.settings_import_messages_holder to {
            entry(R.id.settings_import_messages_holder) {
                getContent.launch(messageImportFileTypes.toTypedArray())
            }
        },
    )

    private fun archiveBuilders(): Map<Int, () -> List<SettingEntry>> = mapOf(
        R.id.settings_keep_conversations_archived_holder to {
            switch(R.id.settings_keep_conversations_archived_holder, config.keepConversationsArchived) {
                config.keepConversationsArchived = it
            }
        },
        R.id.settings_use_recycle_bin_holder to {
            switch(R.id.settings_use_recycle_bin_holder, config.useRecycleBin) { useBin ->
                if (!useBin && recycleBinMessages > 0) {
                    // recycled messages still exist in the provider and would reappear once the bin is disabled
                    askEmptyRecycleBin { config.useRecycleBin = false }
                } else {
                    config.useRecycleBin = useBin
                }
            }
        },
        R.id.settings_empty_recycle_bin_holder to {
            if (config.useRecycleBin) {
                val count = resources.getQuantityString(
                    R.plurals.delete_messages, recycleBinMessages, recycleBinMessages
                )
                entry(R.id.settings_empty_recycle_bin_holder, count) {
                    if (recycleBinMessages == 0) {
                        toast(org.fossify.commons.R.string.recycle_bin_empty)
                    } else {
                        askEmptyRecycleBin {}
                    }
                }
            } else {
                emptyList()
            }
        },
    )

    override fun onResume() {
        super.onResume()
        if (blockedNumbersAtPause != -1 && blockedNumbersAtPause != getBlockedNumbers().hashCode()) {
            refreshConversations()
        }
        loadRecycleBinCount()
        loadSimSmsc()
        refresh()
        // Set again on every return, so colors changed meanwhile are taken into account
        setMessagesContent { Page() }
    }

    override fun onPause() {
        super.onPause()
        blockedNumbersAtPause = getBlockedNumbers().hashCode()
    }

    private fun refresh() {
        version++
    }

    @Composable
    private fun Page() {
        val current = category
        val density = LocalDensity.current
        val shown = version
        val sections = remember(shown) {
            current?.let(::buildSections) ?: SettingsCategory.entries.flatMap(::buildSections)
        }
        val textSize = remember(shown) { with(density) { getTextSize().toSp() } }
        SettingsPageScreen(
            title = getString(current?.titleRes ?: org.fossify.commons.R.string.settings),
            sections = sections,
            highlightId = highlightRow,
            onBack = ::finish,
            header = if (current == SettingsCategory.APPEARANCE) {
                { SettingsPreview(textSize, remember { System.currentTimeMillis().formatTime(this) }) }
            } else {
                null
            },
        )
    }

    private fun buildSections(category: SettingsCategory) = category.groups.mapNotNull { group ->
        val entries = group.rows.flatMap { builders[it]?.invoke().orEmpty() }
        if (entries.isEmpty()) null else SettingsSection(group.labelRes?.let(::getString), entries)
    }

    /** A setting with its short name and explanation, its [value] if any, opening [onClick]. */
    private fun entry(id: Int, value: String? = null, onClick: () -> Unit): List<SettingEntry> {
        val text = SETTING_TEXTS[id]
        val title = text?.let { getString(it.titleRes) }.orEmpty()
        return listOf(SettingItem(id, title, text?.hintRes?.let(::getString), value, onClick = onClick))
    }

    /** A setting with a switch, which hands the new state to [onChange] then shows the result. */
    private fun switch(id: Int, checked: Boolean, onChange: (Boolean) -> Unit): List<SettingEntry> {
        val text = SETTING_TEXTS[id]
        val title = text?.let { getString(it.titleRes) }.orEmpty()
        return listOf(
            SettingItem(id, title, text?.hintRes?.let(::getString), null, checked) {
                onChange(!checked)
                refresh()
            }
        )
    }

    private fun colorsEntry() = entry(R.id.settings_color_customization_holder) { startCustomizationActivity() }

    private fun fontSizeEntry(): List<SettingEntry> {
        val labels = mapOf(
            FONT_SIZE_SMALL to org.fossify.commons.R.string.small,
            FONT_SIZE_MEDIUM to org.fossify.commons.R.string.medium,
            FONT_SIZE_LARGE to org.fossify.commons.R.string.large,
            FONT_SIZE_EXTRA_LARGE to org.fossify.commons.R.string.extra_large,
        )
        val options = FONT_SIZE_SAMPLES.map { (size, sample) ->
            SegmentOption(size, getString(labels.getValue(size)), sample)
        }
        return listOf(
            SettingSegments(
                id = R.id.settings_font_size_holder,
                title = getString(R.string.setting_title_font_size),
                options = options,
                selected = config.fontSize,
                onSelect = {
                    config.fontSize = it
                    refresh()
                },
            )
        )
    }

    private fun languageEntry() = if (isTiramisuPlus()) {
        entry(R.id.settings_language_holder, Locale.getDefault().displayLanguage) { launchChangeAppLanguageIntent() }
    } else {
        emptyList()
    }

    private fun useEnglishEntry(): List<SettingEntry> {
        val isShown = (config.wasUseEnglishToggled || Locale.getDefault().language != "en") && !isTiramisuPlus()
        return if (isShown) {
            switch(R.id.settings_use_english_holder, config.useEnglish) {
                config.useEnglish = it
                exitProcess(0)
            }
        } else {
            emptyList()
        }
    }

    private fun pickSwipeAction(current: Int, callback: (Int) -> Unit) {
        val items = arrayListOf(
            RadioItem(SWIPE_ACTION_ARCHIVE, getSwipeActionText(SWIPE_ACTION_ARCHIVE)),
            RadioItem(SWIPE_ACTION_DELETE, getSwipeActionText(SWIPE_ACTION_DELETE)),
            RadioItem(SWIPE_ACTION_MARK_READ, getSwipeActionText(SWIPE_ACTION_MARK_READ)),
            RadioItem(SWIPE_ACTION_NONE, getSwipeActionText(SWIPE_ACTION_NONE))
        )
        RadioGroupDialog(this, items, current) {
            callback(it as Int)
            refresh()
        }
    }

    private fun getSwipeActionText(action: Int) = getString(
        when (action) {
            SWIPE_ACTION_ARCHIVE -> R.string.swipe_action_archive
            SWIPE_ACTION_DELETE -> org.fossify.commons.R.string.delete
            SWIPE_ACTION_MARK_READ -> R.string.swipe_action_mark_read
            else -> R.string.swipe_action_none
        }
    )

    /** The custom service centers switch, shown when there is a SIM. */
    private fun customSmscEntry() = if (getActiveSims().isEmpty()) {
        emptyList()
    } else {
        switch(R.id.settings_custom_smsc_holder, isCustomSmscEnabled()) {
            setCustomSmscEnabled(it)
            loadSimSmsc()
        }
    }

    /** With custom service centers on, one line per SIM with the number used; a tap edits it. */
    private fun smscSimEntries(): List<SettingEntry> {
        if (!isCustomSmscEnabled()) {
            return emptyList()
        }
        return getActiveSims().map { sim ->
            val customSmsc = getCustomSmsc(sim.subscriptionId)
            val number = customSmsc.ifEmpty {
                simSmsc[sim.subscriptionId]?.let { getString(R.string.smsc_number_of_sim, it) }
                    ?: getString(R.string.smsc_sim_default)
            }
            SettingItem(R.id.settings_smsc_sims, getSimLabel(sim), value = number) { showSmscDialog(sim) }
        }
    }

    // Reading a SIM's own service center can take a moment: shown once known
    private fun loadSimSmsc() {
        if (!isCustomSmscEnabled()) {
            return
        }
        val sims = getActiveSims()
        ensureBackgroundThread {
            val numbers = sims.mapNotNull { sim -> getSimSmsc(sim.subscriptionId)?.let { sim.subscriptionId to it } }
            runOnUiThread {
                simSmsc.putAll(numbers)
                refresh()
            }
        }
    }

    private fun showSmscDialog(sim: SubscriptionInfo) {
        ensureBackgroundThread {
            val ownSmsc = getSimSmsc(sim.subscriptionId)
            runOnUiThread {
                SmscDialog(this, sim.subscriptionId, getSimLabel(sim), ownSmsc) { refresh() }
            }
        }
    }

    private fun getSimLabel(sim: SubscriptionInfo): String {
        val name = sim.displayName?.toString().orEmpty()
            .ifEmpty { getString(R.string.smsc_sim_number, sim.simSlotIndex + 1) }
        return "${sim.simSlotIndex + 1} - $name"
    }

    private fun pickMmsFileSizeLimit() {
        val items = arrayListOf(
            RadioItem(7, getString(R.string.mms_file_size_limit_none), FILE_SIZE_NONE),
            RadioItem(6, getString(R.string.mms_file_size_limit_2mb), FILE_SIZE_2_MB),
            RadioItem(5, getString(R.string.mms_file_size_limit_1mb), FILE_SIZE_1_MB),
            RadioItem(4, getString(R.string.mms_file_size_limit_600kb), FILE_SIZE_600_KB),
            RadioItem(3, getString(R.string.mms_file_size_limit_300kb), FILE_SIZE_300_KB),
            RadioItem(2, getString(R.string.mms_file_size_limit_200kb), FILE_SIZE_200_KB),
            RadioItem(1, getString(R.string.mms_file_size_limit_100kb), FILE_SIZE_100_KB),
        )
        val checkedItemId = items.find { it.value == config.mmsFileSizeLimit }?.id ?: 7
        RadioGroupDialog(this, items, checkedItemId) {
            config.mmsFileSizeLimit = it as Long
            refresh()
        }
    }

    private fun getMMSFileLimitText() = getString(
        when (config.mmsFileSizeLimit) {
            FILE_SIZE_100_KB -> R.string.mms_file_size_limit_100kb
            FILE_SIZE_200_KB -> R.string.mms_file_size_limit_200kb
            FILE_SIZE_300_KB -> R.string.mms_file_size_limit_300kb
            FILE_SIZE_600_KB -> R.string.mms_file_size_limit_600kb
            FILE_SIZE_1_MB -> R.string.mms_file_size_limit_1mb
            FILE_SIZE_2_MB -> R.string.mms_file_size_limit_2mb
            else -> R.string.mms_file_size_limit_none
        }
    )

    private fun pickLockScreenVisibility() {
        val items = arrayListOf(
            RadioItem(LOCK_SCREEN_SENDER_MESSAGE, getString(R.string.sender_and_message)),
            RadioItem(LOCK_SCREEN_SENDER, getString(R.string.sender_only)),
            RadioItem(LOCK_SCREEN_NOTHING, getString(org.fossify.commons.R.string.nothing)),
        )
        RadioGroupDialog(this, items, config.lockScreenVisibilitySetting) {
            config.lockScreenVisibilitySetting = it as Int
            refresh()
        }
    }

    private fun getLockScreenVisibilityText() = getString(
        when (config.lockScreenVisibilitySetting) {
            LOCK_SCREEN_SENDER_MESSAGE -> R.string.sender_and_message
            LOCK_SCREEN_SENDER -> R.string.sender_only
            else -> org.fossify.commons.R.string.nothing
        }
    )

    private fun isAutoBackupOn() = config.autoBackup && config.autoBackupTreeUri.isNotEmpty()

    /** A line of the automatic backup, shown only while it is on. */
    private fun whenAutoBackupOn(id: Int, value: String, onClick: () -> Unit) =
        if (isAutoBackupOn()) entry(id, value, onClick) else emptyList()

    private fun getAutoBackupFolderText() = getAutoBackupFolderName() ?: getString(R.string.auto_backup_no_folder)

    private fun toggleAutoBackup() {
        when {
            isAutoBackupOn() -> config.autoBackup = false
            getAutoBackupFolderName() != null -> config.autoBackup = true
            else -> {
                pickAutoBackupFolder.launch(null)
                return
            }
        }
        scheduleAutoBackup()
    }

    private fun pickAutoBackupFrequency() {
        val items = arrayListOf(
            RadioItem(1, getString(R.string.auto_backup_daily)),
            RadioItem(DAYS_IN_WEEK, getString(R.string.auto_backup_weekly))
        )
        RadioGroupDialog(this, items, config.autoBackupIntervalDays) {
            config.autoBackupIntervalDays = it as Int
            scheduleAutoBackup()
            refresh()
        }
    }

    private fun setAutoBackupFolder(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        contentResolver.takePersistableUriPermission(uri, flags)
        val oldUri = config.autoBackupTreeUri
        if (oldUri.isNotEmpty() && oldUri != uri.toString()) {
            contentResolver.persistedUriPermissions
                .filter { it.uri.toString() == oldUri }
                .forEach { contentResolver.releasePersistableUriPermission(it.uri, flags) }
        }

        config.autoBackupTreeUri = uri.toString()
        config.autoBackup = true
        scheduleAutoBackup()
    }

    private fun backUpNow() {
        if (isBackingUp) {
            return
        }

        isBackingUp = true
        toast(R.string.auto_backup_running)
        ensureBackgroundThread {
            val isDone = runAutoBackup()
            runOnUiThread {
                isBackingUp = false
                if (isDone) {
                    toast(R.string.auto_backup_done)
                }
                refresh()
            }
        }
    }

    private fun loadRecycleBinCount() {
        ensureBackgroundThread {
            val count = messagesDB.getArchivedCount()
            runOnUiThread {
                recycleBinMessages = count
                refresh()
            }
        }
    }

    private fun askEmptyRecycleBin(callback: () -> Unit) {
        ConfirmationDialog(
            activity = this,
            message = "",
            messageId = R.string.empty_recycle_bin_messages_confirmation,
            positive = org.fossify.commons.R.string.yes,
            negative = org.fossify.commons.R.string.no
        ) {
            ensureBackgroundThread {
                emptyMessagesRecycleBin()
            }
            recycleBinMessages = 0
            callback()
            refresh()
        }
    }

    private fun toggleAppPasswordProtection() {
        val tabToShow = if (config.isAppPasswordProtectionOn) config.appProtectionType else SHOW_ALL_TABS
        SecurityDialog(
            activity = this,
            requiredHash = config.appPasswordHash,
            showTabIndex = tabToShow
        ) { hash, type, success ->
            if (!success) {
                return@SecurityDialog
            }
            val hadProtection = config.isAppPasswordProtectionOn
            config.isAppPasswordProtectionOn = !hadProtection
            config.appPasswordHash = if (hadProtection) "" else hash
            config.appProtectionType = type
            refresh()

            if (config.isAppPasswordProtectionOn) {
                val confirmationTextId = if (config.appProtectionType == PROTECTION_FINGERPRINT) {
                    org.fossify.commons.R.string.fingerprint_setup_successfully
                } else {
                    org.fossify.commons.R.string.protection_setup_successfully
                }
                ConfirmationDialog(
                    activity = this,
                    message = "",
                    messageId = confirmationTextId,
                    positive = org.fossify.commons.R.string.ok,
                    negative = 0
                ) { }
            }
        }
    }
}
