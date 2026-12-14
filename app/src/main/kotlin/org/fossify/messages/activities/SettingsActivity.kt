package org.fossify.messages.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.telephony.SubscriptionInfo
import androidx.activity.result.contract.ActivityResultContracts
import org.fossify.commons.activities.ManageBlockedNumbersActivity
import org.fossify.commons.dialogs.ChangeDateTimeFormatDialog
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.dialogs.SecurityDialog
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beGoneIf
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.formatDate
import org.fossify.commons.extensions.formatWithDeprecatedBadge
import org.fossify.commons.extensions.getBlockedNumbers
import org.fossify.commons.extensions.getFontSizeText
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.FONT_SIZE_EXTRA_LARGE
import org.fossify.commons.helpers.FONT_SIZE_LARGE
import org.fossify.commons.helpers.FONT_SIZE_MEDIUM
import org.fossify.commons.helpers.FONT_SIZE_SMALL
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.PROTECTION_FINGERPRINT
import org.fossify.commons.helpers.SHOW_ALL_TABS
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.databinding.ActivitySettingsBinding
import org.fossify.messages.databinding.ItemSettingsSmscSimBinding
import org.fossify.messages.dialogs.ExportMessagesDialog
import org.fossify.messages.dialogs.SmscDialog
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.emptyMessagesRecycleBin
import org.fossify.messages.extensions.getActiveSims
import org.fossify.messages.extensions.getCustomSmsc
import org.fossify.messages.extensions.getSimSmsc
import org.fossify.messages.extensions.isCustomSmscEnabled
import org.fossify.messages.extensions.setCustomSmscEnabled
import org.fossify.messages.extensions.showQuickRepliesInNotifications
import org.fossify.messages.extensions.messagesDB
import org.fossify.messages.helpers.FILE_SIZE_100_KB
import org.fossify.messages.helpers.autoRetrySms
import org.fossify.messages.helpers.setupUndoSendDelaySetting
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
import org.fossify.messages.helpers.SWIPE_ACTION_ARCHIVE
import org.fossify.messages.helpers.SWIPE_ACTION_DELETE
import org.fossify.messages.helpers.SWIPE_ACTION_MARK_READ
import org.fossify.messages.helpers.SWIPE_ACTION_NONE
import org.fossify.messages.helpers.getAutoBackupFolderName
import org.fossify.messages.helpers.runAutoBackup
import org.fossify.messages.helpers.scheduleAutoBackup
import org.fossify.messages.helpers.refreshConversations
import java.util.Locale
import kotlin.system.exitProcess

private const val DAYS_IN_WEEK = 7
@Suppress("MagicNumber") // The choices themselves
private val AUTO_BACKUP_KEEP_CHOICES = listOf(1, 3, 5, 10)

class SettingsActivity : SimpleActivity() {
    private var blockedNumbersAtPause = -1
    private var recycleBinMessages = 0
    private val messagesFileType = "application/json"
    private val messageImportFileTypes = buildList {
        add("application/json")
        add("application/xml")
        add("text/xml")
        if (!isQPlus()) {
            add("application/octet-stream")
        }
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
            setupAutoBackup()
        }

    private val binding by viewBinding(ActivitySettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.settingsNestedScrollview))
        setupMaterialScrollListener(
            scrollingView = binding.settingsNestedScrollview,
            topAppBar = binding.settingsAppbar
        )
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.settingsAppbar, NavigationIcon.Arrow)

        setupCustomizeColors()
        setupCustomizeNotifications()
        setupUseEnglish()
        setupLanguage()
        setupManageBlockedNumbers()
        setupManageBlockedKeywords()
        setupManageQuickReplies()
        setupKeepBlockedMessagesInSpam()
        setupShowReactionsAsEmojis()
        setupSwipeActions()
        setupChangeDateTimeFormat()
        setupFontSize()
        setupShowCharacterCounter()
        setupUseSimpleCharacters()
        setupSaveSmsCharacters()
        setupSendOnEnter()
        setupEnableDeliveryReports()
        setupAutoRetrySms()
        setupUndoSendDelaySetting(binding.settingsUndoSendHolder, binding.settingsUndoSend)
        setupSmsc()
        setupSendLongMessageAsMMS()
        setupGroupMessageAsMMS()
        setupKeepConversationsArchived()
        setupLockScreenVisibility()
        setupMMSFileSizeLimit()
        setupUseRecycleBin()
        setupEmptyRecycleBin()
        setupAppPasswordProtection()
        setupMessagesExport()
        setupMessagesImport()
        setupAutoBackup()
        updateTextColors(binding.settingsNestedScrollview)

        if (
            blockedNumbersAtPause != -1 && blockedNumbersAtPause != getBlockedNumbers().hashCode()
        ) {
            refreshConversations()
        }

        arrayOf(
            binding.settingsColorCustomizationSectionLabel,
            binding.settingsGeneralSettingsLabel,
            binding.settingsOutgoingMessagesLabel,
            binding.settingsNotificationsLabel,
            binding.settingsArchivedMessagesLabel,
            binding.settingsRecycleBinLabel,
            binding.settingsSecurityLabel,
            binding.settingsMigratingLabel
        ).forEach {
            it.setTextColor(getProperPrimaryColor())
        }
        applySettingsCategory(binding.settingsHolder, binding.settingsToolbar, binding.settingsNestedScrollview)
    }

    private fun setupMessagesExport() {
        binding.settingsExportMessagesHolder.setOnClickListener {
            exportMessagesDialog = ExportMessagesDialog(this) { fileName ->
                saveDocument.launch("$fileName.json")
            }
        }
    }

    private fun setupMessagesImport() {
        binding.settingsImportMessagesHolder.setOnClickListener {
            getContent.launch(messageImportFileTypes.toTypedArray())
        }
    }

    private fun setupAutoBackup(): Unit = with(binding) {
        val isEnabled = config.autoBackup && config.autoBackupTreeUri.isNotEmpty()
        settingsAutoBackup.isChecked = isEnabled
        arrayOf(
            settingsAutoBackupFolderHolder,
            settingsAutoBackupFrequencyHolder,
            settingsAutoBackupKeepHolder,
            settingsAutoBackupNowHolder
        ).forEach { it.beVisibleIf(isEnabled) }

        settingsAutoBackupHolder.setOnClickListener {
            when {
                isEnabled -> config.autoBackup = false
                getAutoBackupFolderName() != null -> config.autoBackup = true
                else -> {
                    pickAutoBackupFolder.launch(null)
                    return@setOnClickListener
                }
            }
            scheduleAutoBackup()
            setupAutoBackup()
        }

        settingsAutoBackupFolder.text =
            getAutoBackupFolderName() ?: getString(R.string.auto_backup_no_folder)
        settingsAutoBackupFolderHolder.setOnClickListener { pickAutoBackupFolder.launch(null) }

        settingsAutoBackupFrequency.text = getString(
            if (config.autoBackupIntervalDays == 1) R.string.auto_backup_daily else R.string.auto_backup_weekly
        )
        settingsAutoBackupFrequencyHolder.setOnClickListener {
            val items = arrayListOf(
                RadioItem(1, getString(R.string.auto_backup_daily)),
                RadioItem(DAYS_IN_WEEK, getString(R.string.auto_backup_weekly))
            )
            RadioGroupDialog(this@SettingsActivity, items, config.autoBackupIntervalDays) {
                config.autoBackupIntervalDays = it as Int
                scheduleAutoBackup()
                setupAutoBackup()
            }
        }

        settingsAutoBackupKeep.text = config.autoBackupKeepCount.toString()
        settingsAutoBackupKeepHolder.setOnClickListener {
            val items = AUTO_BACKUP_KEEP_CHOICES.mapTo(ArrayList()) { RadioItem(it, it.toString()) }
            RadioGroupDialog(this@SettingsActivity, items, config.autoBackupKeepCount) {
                config.autoBackupKeepCount = it as Int
                setupAutoBackup()
            }
        }

        val lastBackup = config.lastAutoBackupTime
        settingsAutoBackupNow.text = if (lastBackup == 0L) {
            getString(R.string.auto_backup_never)
        } else {
            getString(R.string.auto_backup_last, lastBackup.formatDate(this@SettingsActivity))
        }
        settingsAutoBackupNowHolder.setOnClickListener { backUpNow() }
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
                setupAutoBackup()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        blockedNumbersAtPause = getBlockedNumbers().hashCode()
    }

    private fun setupCustomizeColors() = binding.apply {
        settingsColorCustomizationHolder.setOnClickListener {
            startCustomizationActivity()
        }
    }

    private fun setupCustomizeNotifications() = binding.apply {
        settingsCustomizeNotificationsHolder.setOnClickListener {
            launchCustomizeNotificationsIntent()
        }
    }

    private fun setupUseEnglish() = binding.apply {
        settingsUseEnglishHolder.beVisibleIf(
            (config.wasUseEnglishToggled || Locale.getDefault().language != "en")
                    && !isTiramisuPlus()
        )
        settingsUseEnglish.isChecked = config.useEnglish
        settingsUseEnglishHolder.setOnClickListener {
            settingsUseEnglish.toggle()
            config.useEnglish = settingsUseEnglish.isChecked
            exitProcess(0)
        }
    }

    private fun setupLanguage() = binding.apply {
        settingsLanguage.text = Locale.getDefault().displayLanguage
        if (isTiramisuPlus()) {
            settingsLanguageHolder.beVisible()
            settingsLanguageHolder.setOnClickListener {
                launchChangeAppLanguageIntent()
            }
        } else {
            settingsLanguageHolder.beGone()
        }
    }

    private fun setupManageBlockedNumbers() = binding.apply {
        settingsManageBlockedNumbers.text =
            getString(org.fossify.commons.R.string.manage_blocked_numbers)
        settingsManageBlockedNumbersHolder.beVisible()
        settingsManageBlockedNumbersHolder.setOnClickListener {
            Intent(this@SettingsActivity, ManageBlockedNumbersActivity::class.java).apply {
                startActivity(this)
            }
        }
    }

    private fun setupManageQuickReplies() = binding.apply {
        settingsManageQuickRepliesHolder.setOnClickListener {
            startActivity(Intent(this@SettingsActivity, ManageQuickRepliesActivity::class.java))
        }
        settingsQuickRepliesInNotifications.isChecked = showQuickRepliesInNotifications
        settingsQuickRepliesInNotificationsHolder.setOnClickListener {
            settingsQuickRepliesInNotifications.toggle()
            showQuickRepliesInNotifications = settingsQuickRepliesInNotifications.isChecked
        }
    }

    private fun setupManageBlockedKeywords() = binding.apply {
        settingsManageBlockedKeywords.text =
            getString(R.string.manage_blocked_keywords)

        settingsManageBlockedKeywordsHolder.setOnClickListener {
            Intent(this@SettingsActivity, ManageBlockedKeywordsActivity::class.java).apply {
                startActivity(this)
            }
        }
    }

    private fun setupChangeDateTimeFormat() = binding.apply {
        settingsChangeDateTimeFormatHolder.setOnClickListener {
            ChangeDateTimeFormatDialog(this@SettingsActivity) {
                refreshConversations()
            }
        }
    }

    private fun setupFontSize() = binding.apply {
        settingsFontSize.text = getFontSizeText()
        settingsFontSizeHolder.setOnClickListener {
            val items = arrayListOf(
                RadioItem(FONT_SIZE_SMALL, getString(org.fossify.commons.R.string.small)),
                RadioItem(FONT_SIZE_MEDIUM, getString(org.fossify.commons.R.string.medium)),
                RadioItem(FONT_SIZE_LARGE, getString(org.fossify.commons.R.string.large)),
                RadioItem(
                    FONT_SIZE_EXTRA_LARGE,
                    getString(org.fossify.commons.R.string.extra_large)
                )
            )

            RadioGroupDialog(this@SettingsActivity, items, config.fontSize) {
                config.fontSize = it as Int
                settingsFontSize.text = getFontSizeText()
            }
        }
    }

    private fun setupShowCharacterCounter() = binding.apply {
        settingsShowCharacterCounter.isChecked = config.showCharacterCounter
        settingsShowCharacterCounterHolder.setOnClickListener {
            settingsShowCharacterCounter.toggle()
            config.showCharacterCounter = settingsShowCharacterCounter.isChecked
        }
    }

    private fun setupUseSimpleCharacters() = binding.apply {
        settingsUseSimpleCharacters.isChecked = config.useSimpleCharacters
        settingsUseSimpleCharactersHolder.setOnClickListener {
            settingsUseSimpleCharacters.toggle()
            config.useSimpleCharacters = settingsUseSimpleCharacters.isChecked
            settingsSaveSmsCharactersHolder.beGoneIf(config.useSimpleCharacters)
        }
    }

    private fun setupSaveSmsCharacters() = binding.apply {
        // Removing all the accents already saves these characters
        settingsSaveSmsCharactersHolder.beGoneIf(config.useSimpleCharacters)
        settingsSaveSmsCharacters.isChecked = config.saveSmsCharacters
        settingsSaveSmsCharactersHolder.setOnClickListener {
            settingsSaveSmsCharacters.toggle()
            config.saveSmsCharacters = settingsSaveSmsCharacters.isChecked
        }
    }

    private fun setupSendOnEnter() = binding.apply {
        settingsSendOnEnter.isChecked = config.sendOnEnter
        settingsSendOnEnterHolder.setOnClickListener {
            settingsSendOnEnter.toggle()
            config.sendOnEnter = settingsSendOnEnter.isChecked
        }
    }

    private fun setupAutoRetrySms() = binding.apply {
        settingsAutoRetrySms.isChecked = autoRetrySms
        settingsAutoRetrySmsHolder.setOnClickListener {
            settingsAutoRetrySms.toggle()
            autoRetrySms = settingsAutoRetrySms.isChecked
        }
    }

    private fun setupEnableDeliveryReports() = binding.apply {
        settingsEnableDeliveryReports.isChecked = config.enableDeliveryReports
        settingsEnableDeliveryReportsHolder.setOnClickListener {
            settingsEnableDeliveryReports.toggle()
            config.enableDeliveryReports = settingsEnableDeliveryReports.isChecked
        }
    }

    /**
     * A switch turns the custom service centers on. Each SIM then gets a row showing the number
     * used, its own or the one entered, and a tap edits it.
     */
    private fun setupSmsc(): Unit = with(binding) {
        val sims = getActiveSims()
        settingsCustomSmscHolder.beVisibleIf(sims.isNotEmpty())
        settingsCustomSmsc.isChecked = isCustomSmscEnabled()
        settingsCustomSmscHolder.setOnClickListener {
            settingsCustomSmsc.toggle()
            setCustomSmscEnabled(settingsCustomSmsc.isChecked)
            setupSmsc()
        }

        settingsSmscSims.removeAllViews()
        settingsSmscSims.beVisibleIf(settingsCustomSmsc.isChecked && sims.isNotEmpty())
        if (!settingsCustomSmsc.isChecked) {
            return
        }

        sims.forEach { sim ->
            val row = ItemSettingsSmscSimBinding.inflate(layoutInflater, settingsSmscSims, true)
            row.smscSimLabel.text = getSimLabel(sim)
            row.smscSimHolder.setOnClickListener { showSmscDialog(sim) }
            val customSmsc = getCustomSmsc(sim.subscriptionId)
            row.smscSimNumber.text = customSmsc.ifEmpty { getString(R.string.smsc_sim_default) }
            if (customSmsc.isEmpty()) {
                // Reading the SIM can take a moment: show its number once known
                ensureBackgroundThread {
                    val simSmsc = getSimSmsc(sim.subscriptionId) ?: return@ensureBackgroundThread
                    runOnUiThread {
                        row.smscSimNumber.text = getString(R.string.smsc_number_of_sim, simSmsc)
                    }
                }
            }
        }
        updateTextColors(settingsSmscSims)
    }

    private fun showSmscDialog(sim: SubscriptionInfo) {
        ensureBackgroundThread {
            val simSmsc = getSimSmsc(sim.subscriptionId)
            runOnUiThread {
                SmscDialog(this, sim.subscriptionId, getSimLabel(sim), simSmsc) {
                    setupSmsc()
                }
            }
        }
    }

    private fun getSimLabel(sim: SubscriptionInfo): String {
        val name = sim.displayName?.toString().orEmpty()
            .ifEmpty { getString(R.string.smsc_sim_number, sim.simSlotIndex + 1) }
        return "${sim.simSlotIndex + 1} - $name"
    }

    private fun setupSendLongMessageAsMMS() = binding.apply {
        settingsSendLongMessageMms.isChecked = config.sendLongMessageMMS
        settingsSendLongMessageMmsHolder.setOnClickListener {
            settingsSendLongMessageMms.toggle()
            config.sendLongMessageMMS = settingsSendLongMessageMms.isChecked
        }
    }

    private fun setupGroupMessageAsMMS() = binding.apply {
        settingsSendGroupMessageMms.isChecked = config.sendGroupMessageMMS
        settingsSendGroupMessageMmsHolder.setOnClickListener {
            settingsSendGroupMessageMms.toggle()
            config.sendGroupMessageMMS = settingsSendGroupMessageMms.isChecked
        }
    }

    private fun setupKeepConversationsArchived() = binding.apply {
        settingsKeepConversationsArchived.isChecked = config.keepConversationsArchived
        settingsKeepConversationsArchivedHolder.setOnClickListener {
            settingsKeepConversationsArchived.toggle()
            config.keepConversationsArchived = settingsKeepConversationsArchived.isChecked
        }
    }

    private fun setupKeepBlockedMessagesInSpam() = binding.apply {
        settingsKeepBlockedMessagesInSpam.isChecked = config.keepBlockedMessagesInSpam
        settingsKeepBlockedMessagesInSpamHolder.setOnClickListener {
            settingsKeepBlockedMessagesInSpam.toggle()
            config.keepBlockedMessagesInSpam = settingsKeepBlockedMessagesInSpam.isChecked
        }
    }

    private fun setupShowReactionsAsEmojis() = binding.apply {
        settingsShowReactionsAsEmojis.isChecked = config.showReactionsAsEmojis
        settingsShowReactionsAsEmojisHolder.setOnClickListener {
            settingsShowReactionsAsEmojis.toggle()
            config.showReactionsAsEmojis = settingsShowReactionsAsEmojis.isChecked
        }
    }

    private fun setupSwipeActions(): Unit = with(binding) {
        settingsSwipeRight.text = getSwipeActionText(config.swipeRightAction)
        settingsSwipeLeft.text = getSwipeActionText(config.swipeLeftAction)
        settingsSwipeRightHolder.setOnClickListener {
            pickSwipeAction(config.swipeRightAction) { config.swipeRightAction = it }
        }
        settingsSwipeLeftHolder.setOnClickListener {
            pickSwipeAction(config.swipeLeftAction) { config.swipeLeftAction = it }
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
            setupSwipeActions()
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

    private fun setupLockScreenVisibility() = binding.apply {
        settingsLockScreenVisibility.text = getLockScreenVisibilityText()
        settingsLockScreenVisibilityHolder.setOnClickListener {
            val items = arrayListOf(
                RadioItem(LOCK_SCREEN_SENDER_MESSAGE, getString(R.string.sender_and_message)),
                RadioItem(LOCK_SCREEN_SENDER, getString(R.string.sender_only)),
                RadioItem(LOCK_SCREEN_NOTHING, getString(org.fossify.commons.R.string.nothing)),
            )

            RadioGroupDialog(this@SettingsActivity, items, config.lockScreenVisibilitySetting) {
                config.lockScreenVisibilitySetting = it as Int
                settingsLockScreenVisibility.text = getLockScreenVisibilityText()
            }
        }
    }

    private fun getLockScreenVisibilityText() = getString(
        when (config.lockScreenVisibilitySetting) {
            LOCK_SCREEN_SENDER_MESSAGE -> R.string.sender_and_message
            LOCK_SCREEN_SENDER -> R.string.sender_only
            else -> org.fossify.commons.R.string.nothing
        }
    )

    private fun setupMMSFileSizeLimit() = binding.apply {
        settingsMmsFileSizeLimit.text = getMMSFileLimitText()
        settingsMmsFileSizeLimitHolder.setOnClickListener {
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
            RadioGroupDialog(this@SettingsActivity, items, checkedItemId) {
                config.mmsFileSizeLimit = it as Long
                settingsMmsFileSizeLimit.text = getMMSFileLimitText()
            }
        }
    }

    private fun setupUseRecycleBin() = binding.apply {
        updateRecycleBinButtons()
        settingsUseRecycleBin.isChecked = config.useRecycleBin
        settingsUseRecycleBin.text = formatWithDeprecatedBadge(
            labelRes = org.fossify.commons.R.string.move_items_into_recycle_bin
        )
        settingsUseRecycleBinHolder.setOnClickListener {
            if (settingsUseRecycleBin.isChecked && recycleBinMessages > 0) {
                // recycled messages still exist in the provider and would reappear once the bin is disabled
                showEmptyRecycleBinDialog {
                    toggleUseRecycleBin()
                }
            } else {
                toggleUseRecycleBin()
            }
        }
    }

    private fun toggleUseRecycleBin() = binding.apply {
        settingsUseRecycleBin.toggle()
        config.useRecycleBin = settingsUseRecycleBin.isChecked
        updateRecycleBinButtons()
    }

    private fun updateRecycleBinButtons() = binding.apply {
        settingsEmptyRecycleBinHolder.beVisibleIf(config.useRecycleBin)
    }

    private fun showEmptyRecycleBinDialog(callback: () -> Unit) {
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
            binding.settingsEmptyRecycleBinSize.text =
                resources.getQuantityString(
                    R.plurals.delete_messages,
                    recycleBinMessages,
                    recycleBinMessages
                )
            callback()
        }
    }

    private fun setupEmptyRecycleBin() = binding.apply {
        ensureBackgroundThread {
            recycleBinMessages = messagesDB.getArchivedCount()
            runOnUiThread {
                settingsEmptyRecycleBinSize.text =
                    resources.getQuantityString(
                        R.plurals.delete_messages,
                        recycleBinMessages,
                        recycleBinMessages
                    )
            }
        }

        settingsEmptyRecycleBinHolder.setOnClickListener {
            if (recycleBinMessages == 0) {
                toast(org.fossify.commons.R.string.recycle_bin_empty)
            } else {
                showEmptyRecycleBinDialog {}
            }
        }
    }

    private fun setupAppPasswordProtection() = binding.apply {
        settingsAppPasswordProtection.isChecked = config.isAppPasswordProtectionOn
        settingsAppPasswordProtectionHolder.setOnClickListener {
            val tabToShow = if (config.isAppPasswordProtectionOn) {
                config.appProtectionType
            } else {
                SHOW_ALL_TABS
            }

            SecurityDialog(
                activity = this@SettingsActivity,
                requiredHash = config.appPasswordHash,
                showTabIndex = tabToShow
            ) { hash, type, success ->
                if (success) {
                    val hasPasswordProtection = config.isAppPasswordProtectionOn
                    settingsAppPasswordProtection.isChecked = !hasPasswordProtection
                    config.isAppPasswordProtectionOn = !hasPasswordProtection
                    config.appPasswordHash = if (hasPasswordProtection) "" else hash
                    config.appProtectionType = type

                    if (config.isAppPasswordProtectionOn) {
                        val confirmationTextId =
                            if (config.appProtectionType == PROTECTION_FINGERPRINT) {
                                org.fossify.commons.R.string.fingerprint_setup_successfully
                            } else {
                                org.fossify.commons.R.string.protection_setup_successfully
                            }

                        ConfirmationDialog(
                            activity = this@SettingsActivity,
                            message = "",
                            messageId = confirmationTextId,
                            positive = org.fossify.commons.R.string.ok,
                            negative = 0
                        ) { }
                    }
                }
            }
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
}
