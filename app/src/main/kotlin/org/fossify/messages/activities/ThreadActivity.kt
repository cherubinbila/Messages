package org.fossify.messages.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
import android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
import android.content.res.ColorStateList
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Telephony
import android.provider.Telephony.Sms.MESSAGE_TYPE_QUEUED
import android.provider.Telephony.Sms.STATUS_NONE
import android.telephony.SmsManager
import android.telephony.SmsMessage
import android.telephony.SubscriptionInfo
import android.text.TextUtils
import android.text.format.DateUtils
import android.text.format.DateUtils.FORMAT_NO_YEAR
import android.text.format.DateUtils.FORMAT_SHOW_DATE
import android.text.format.DateUtils.FORMAT_SHOW_TIME
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams
import android.widget.PopupMenu
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.res.ResourcesCompat
import androidx.core.net.toUri
import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.documentfile.provider.DocumentFile
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.PermissionRequiredDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.addBlockedNumber
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.darkenColor
import org.fossify.commons.extensions.formatDate
import org.fossify.commons.extensions.getBottomNavigationBackgroundColor
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getFilenameFromPath
import org.fossify.commons.extensions.getFilenameFromUri
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getMyFileUri
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.getTextSize
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.insetsController
import org.fossify.commons.extensions.isDynamicTheme
import org.fossify.commons.extensions.isVisible
import org.fossify.commons.extensions.launchActivityIntent
import org.fossify.commons.extensions.maybeShowNumberPickerDialog
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.extensions.onTextChangeListener
import org.fossify.commons.extensions.openRequestExactAlarmSettings
import org.fossify.commons.extensions.realScreenSize
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.value
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.ExportResult
import org.fossify.commons.helpers.KEY_PHONE
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.PERMISSION_READ_PHONE_STATE
import org.fossify.commons.helpers.PERMISSION_RECORD_AUDIO
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.VcfExporter
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isSPlus
import org.fossify.commons.models.PhoneNumber
import org.fossify.commons.models.RadioItem
import org.fossify.commons.models.SimpleContact
import org.fossify.messages.BuildConfig
import org.fossify.messages.R
import org.fossify.messages.adapters.AttachmentsAdapter
import org.fossify.messages.adapters.AutoCompleteTextViewAdapter
import org.fossify.messages.adapters.MessageSwipeToReply
import org.fossify.messages.adapters.ThreadAdapter
import org.fossify.messages.databinding.ActivityThreadBinding
import org.fossify.messages.databinding.ItemSelectedContactBinding
import org.fossify.messages.dialogs.GroupMessageSendDialog
import org.fossify.messages.dialogs.InvalidNumberDialog
import org.fossify.messages.dialogs.RemindLaterDialog
import org.fossify.messages.dialogs.RenameConversationDialog
import org.fossify.messages.dialogs.ScheduleMessageDialog
import org.fossify.messages.dialogs.VoiceRecorderDialog
import org.fossify.messages.extensions.clearExpiredScheduledMessages
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.MessageQuote
import org.fossify.messages.helpers.askMuteConversations
import org.fossify.messages.helpers.isConversationMuted
import org.fossify.messages.helpers.unmuteConversations
import org.fossify.messages.helpers.buildReactionRemovalText
import org.fossify.messages.helpers.buildReactionText
import org.fossify.messages.helpers.ReactionParser
import org.fossify.messages.helpers.getPendingSmsAutoRetryIds
import org.fossify.messages.helpers.getSurfaceColor
import org.fossify.messages.helpers.roundedBackground
import org.fossify.messages.extensions.searchThreadMessages
import org.fossify.messages.extensions.getContextualReplies
import org.fossify.messages.extensions.getQuickRepliesByUse
import org.fossify.messages.extensions.recordQuickReplyUse
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.copyToUri
import org.fossify.messages.extensions.createTemporaryThread
import org.fossify.messages.extensions.deleteConversation
import org.fossify.messages.extensions.deleteMessage
import org.fossify.messages.extensions.deleteScheduledMessage
import org.fossify.messages.extensions.deleteSmsDraft
import org.fossify.messages.extensions.dialNumber
import org.fossify.messages.extensions.emptyMessagesRecycleBinForConversation
import org.fossify.messages.extensions.filterNotInByKey
import org.fossify.messages.extensions.getAddresses
import org.fossify.messages.extensions.getDefaultKeyboardHeight
import org.fossify.messages.extensions.getFileSizeFromUri
import org.fossify.messages.extensions.getMessages
import org.fossify.messages.extensions.getSmsDraft
import org.fossify.messages.extensions.getThreadId
import org.fossify.messages.extensions.getThreadParticipants
import org.fossify.messages.extensions.getThreadTitle
import org.fossify.messages.extensions.indexOfFirstOrNull
import org.fossify.messages.extensions.isGifMimeType
import org.fossify.messages.extensions.isImageMimeType
import org.fossify.messages.extensions.launchConversationDetails
import org.fossify.messages.extensions.markMessageRead
import org.fossify.messages.extensions.markThreadMessagesRead
import org.fossify.messages.extensions.markThreadMessagesUnread
import org.fossify.messages.extensions.mergeLatestPage
import org.fossify.messages.extensions.messagesDB
import org.fossify.messages.extensions.messagingUtils
import org.fossify.messages.extensions.moveMessageToRecycleBin
import org.fossify.messages.extensions.onScroll
import org.fossify.messages.extensions.removeDiacriticsIfNeeded
import org.fossify.messages.extensions.renameConversation
import org.fossify.messages.extensions.restoreAllMessagesFromRecycleBinForConversation
import org.fossify.messages.extensions.restoreMessageFromRecycleBin
import org.fossify.messages.extensions.saveSmsDraft
import org.fossify.messages.extensions.shouldUnarchive
import org.fossify.messages.extensions.showWithAnimation
import org.fossify.messages.extensions.subscriptionManagerCompat
import org.fossify.messages.extensions.toArrayList
import org.fossify.messages.extensions.toSortedMessages
import org.fossify.messages.extensions.updateConversationArchivedStatus
import org.fossify.messages.extensions.updateLastConversationMessage
import org.fossify.messages.extensions.updateScheduledMessagesThreadId
import org.fossify.messages.helpers.AudioPlayerManager
import org.fossify.messages.helpers.CAPTURE_AUDIO_INTENT
import org.fossify.messages.helpers.CAPTURE_PHOTO_INTENT
import org.fossify.messages.helpers.CAPTURE_VIDEO_INTENT
import org.fossify.messages.helpers.FILE_SIZE_NONE
import org.fossify.messages.helpers.IS_LAUNCHED_FROM_SHORTCUT
import org.fossify.messages.helpers.IS_RECYCLE_BIN
import org.fossify.messages.helpers.MESSAGES_LIMIT
import org.fossify.messages.helpers.PICK_CONTACT_INTENT
import org.fossify.messages.helpers.PICK_DOCUMENT_INTENT
import org.fossify.messages.helpers.PICK_PHOTO_INTENT
import org.fossify.messages.helpers.PICK_SAVE_DIR_INTENT
import org.fossify.messages.helpers.PICK_SAVE_FILE_INTENT
import org.fossify.messages.helpers.PICK_VIDEO_INTENT
import org.fossify.messages.helpers.SEARCHED_MESSAGE_ID
import org.fossify.messages.helpers.SEARCHED_MESSAGE_IS_MMS
import org.fossify.messages.helpers.setMessagesStarred
import org.fossify.messages.helpers.THREAD_ATTACHMENT_URI
import org.fossify.messages.helpers.THREAD_ATTACHMENT_URIS
import org.fossify.messages.helpers.REMIND_LATER
import org.fossify.messages.helpers.REMIND_LATER_BODY
import org.fossify.messages.helpers.REMIND_LATER_SENDER
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.addReminder
import org.fossify.messages.helpers.ThreadReactionsSummary
import org.fossify.messages.helpers.collectReactions
import org.fossify.messages.helpers.THREAD_NUMBER
import org.fossify.messages.helpers.THREAD_TEXT
import org.fossify.messages.helpers.THREAD_TITLE
import org.fossify.messages.helpers.generateRandomId
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.helpers.refreshMessages
import org.fossify.messages.messaging.cancelScheduleSendPendingIntent
import org.fossify.messages.messaging.getSmsSendingError
import org.fossify.messages.messaging.isLongMmsMessage
import org.fossify.messages.messaging.isShortCodeWithLetters
import org.fossify.messages.messaging.scheduleMessage
import org.fossify.messages.messaging.sendMessageCompat
import org.fossify.messages.models.Attachment
import org.fossify.messages.models.AttachmentSelection
import org.fossify.messages.models.Conversation
import org.fossify.messages.models.Events
import org.fossify.messages.models.Message
import org.fossify.messages.models.ThreadSearchHit
import org.fossify.messages.models.MessageAttachment
import org.fossify.messages.models.SIMCard
import org.fossify.messages.models.ThreadItem
import org.fossify.messages.models.ThreadItem.ThreadDateTime
import org.fossify.messages.models.ThreadItem.ThreadError
import org.fossify.messages.models.ThreadItem.ThreadReactions
import org.fossify.messages.models.ThreadItem.ThreadSending
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.joda.time.DateTime
import java.io.File

class ThreadActivity : SimpleActivity() {
    private var threadId = 0L
    private var replyQuote: String? = null
    private var isSendButtonMic = false
    private val threadHeader by lazy { ThreadHeader(this, binding.threadToolbar) }

    // The operator of each SIM of availableSIMCards, shown under the contact's name
    private val simOperators = ArrayList<String>()

    @Volatile
    private var threadReactions: ThreadReactionsSummary? = null
    private val undoSendBar by lazy { UndoSendBar(binding.root, binding.messageHolder.root) }
    private var currentSIMCardIndex = 0
    @Volatile
    private var isActivityVisible = false
    @Volatile
    private var refreshedSinceSent = false

    // UI thread only, set through applyThreadItems
    private var threadItems: List<ThreadItem> = emptyList()
    private var appliedThreadItemsVersion = -1L
    private var bus: EventBus? = null
    private var conversation: Conversation? = null
    private var participants = ArrayList<SimpleContact>()
    private var privateContacts = ArrayList<SimpleContact>()

    // `messages` is read and written from the UI thread, background threads and async EventBus
    // handlers. It always holds an immutable sorted list: read it as a snapshot, and change it only
    // through updateMessagesList, which applies the change to the current list under messagesLock
    // and bumps messagesVersion. Thread items carry the version they were built from, so an older
    // list is never shown after a newer one. Refreshes run one at a time under refreshLock.
    @Volatile
    private var messages: List<Message> = emptyList()
    private var messagesVersion = 0L
    private val messagesLock = Any()
    private val refreshLock = Any()
    private val availableSIMCards = ArrayList<SIMCard>()
    private var newMessagesBelowCount = 0
    private var pendingAttachmentsToSave: List<Attachment>? = null
    private var capturedImageUri: Uri? = null
    private var restoredAttachmentUris: List<Uri>? = null
    @Volatile
    private var loadingOlderMessages = false
    @Volatile
    private var allMessagesFetched = false
    @Volatile
    private var isJumpingToMessage = false
    private var isRecycleBin = false
    private val searchBar by lazy {
        ThreadSearchBar(
            activity = this,
            binding = binding.threadSearch,
            toolbar = binding.threadToolbar,
            search = ::searchConversation,
            onHighlightChanged = { query, hit ->
                getOrCreateThreadAdapter().setSearchHighlight(query, hit?.let { it.id to it.isMms })
            },
            onHitSelected = { jumpToMessage(it.id, it.isMms, smoothScroll = false) }
        )
    }
    private var isLaunchedFromShortcut = false

    private var isScheduledMessage: Boolean = false
    private var isGroupMessageConfirmationVisible = false
    private var scheduledMessage: Message? = null
    private lateinit var scheduledDateTime: DateTime

    private var isAttachmentPickerVisible = false

    private val binding by viewBinding(ActivityThreadBinding::inflate)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        finish()
        startActivity(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupOptionsMenu()
        refreshMenuItems()
        setupEdgeToEdge(
            padBottomImeAndSystem = listOf(
                binding.messageHolder.root,
                binding.shortCodeHolder.root
            )
        )
        setupMessagingEdgeToEdge()
        setupMaterialScrollListener(null, binding.threadAppbar)

        val extras = intent.extras
        if (extras == null) {
            toast(org.fossify.commons.R.string.unknown_error_occurred)
            finish()
            return
        }

        threadId = intent.getLongExtra(THREAD_ID, 0L)
        if (intent.getBooleanExtra(REMIND_LATER, false)) {
            askRemindLaterFromNotification()
        }
        intent.getStringExtra(THREAD_TITLE)?.let {
            binding.threadToolbar.title = it
        }
        isRecycleBin = intent.getBooleanExtra(IS_RECYCLE_BIN, false)
        isLaunchedFromShortcut = intent.getBooleanExtra(IS_LAUNCHED_FROM_SHORTCUT, false)

        bus = EventBus.getDefault()
        bus!!.register(this)

        savedInstanceState?.let { restoreInstanceState(it) }
        loadConversation()
        setupAttachmentPickerView()
        hideAttachmentPicker()
        maybeSetupRecycleBinView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(CAPTURED_IMAGE_URI, capturedImageUri)
        val attachmentUris = getAttachmentSelections().map { it.uri }
        outState.putParcelableArrayList(ATTACHMENT_URIS, ArrayList(attachmentUris))
    }

    private fun restoreInstanceState(savedInstanceState: Bundle) {
        capturedImageUri = BundleCompat.getParcelable(savedInstanceState, CAPTURED_IMAGE_URI, Uri::class.java)
        restoredAttachmentUris = BundleCompat.getParcelableArrayList(
            savedInstanceState, ATTACHMENT_URIS, Uri::class.java
        )
    }

    private fun addRestoredAttachments() {
        val attachmentUris = restoredAttachmentUris ?: return
        restoredAttachmentUris = null
        // the saved selection supersedes the attachments the activity was launched with
        intent.removeExtra(THREAD_ATTACHMENT_URI)
        intent.removeExtra(THREAD_ATTACHMENT_URIS)
        attachmentUris.forEach { addAttachment(it) }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(
            topAppBar = binding.threadAppbar,
            navigationIcon = NavigationIcon.Arrow,
            topBarColor = getProperBackgroundColor()
        )

        isActivityVisible = true

        notificationManager.cancel(threadId.hashCode())

        ensureBackgroundThread {
            val newConv = conversationsDB.getConversationWithThreadId(threadId)
            if (newConv != null) {
                conversation = newConv
                runOnUiThread {
                    setupThreadTitle()
                }
            }

            val smsDraft = getSmsDraft(threadId)
            if (smsDraft.isNotEmpty()) {
                runOnUiThread {
                    binding.messageHolder.threadTypeMessage.setText(smsDraft)
                    binding.messageHolder.threadTypeMessage.setSelection(smsDraft.length)
                }
            }

            markThreadMessagesRead(threadId)
        }

        val bottomBarColor = getBottomBarColor()
        binding.messageHolder.root.setBackgroundColor(bottomBarColor)
        binding.shortCodeHolder.root.setBackgroundColor(bottomBarColor)
    }

    override fun onPause() {
        super.onPause()
        // A message waiting to be sent must not wait for a screen that is gone
        undoSendBar.flush()
        saveDraftMessage()
        bus?.post(Events.RefreshConversations())
        isActivityVisible = false
    }

    override fun onStop() {
        super.onStop()
        AudioPlayerManager.release()
        saveDraftMessage()
    }

    override fun onBackPressedCompat(): Boolean {
        if (searchBar.isOpen) {
            searchBar.close()
            return true
        }

        isAttachmentPickerVisible = false
        return if (binding.messageHolder.attachmentPickerHolder.isVisible()) {
            hideAttachmentPicker()
            true
        } else {
            false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bus?.unregister(this)
    }

    private fun saveDraftMessage() {
        val draftMessage = binding.messageHolder.threadTypeMessage.value
        ensureBackgroundThread {
            if (draftMessage.isNotEmpty() && getAttachmentSelections().isEmpty()) {
                saveSmsDraft(draftMessage, threadId)
            } else {
                deleteSmsDraft(threadId)
            }
        }
    }

    private fun refreshMenuItems() {
        val firstPhoneNumber = participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.value
        val archiveAvailable = config.isArchiveAvailable
        binding.threadToolbar.menu.apply {
            findItem(R.id.delete).isVisible = threadItems.isNotEmpty()
            findItem(R.id.restore).isVisible = threadItems.isNotEmpty() && isRecycleBin
            findItem(R.id.archive).isVisible =
                threadItems.isNotEmpty() && conversation?.isArchived == false && !isRecycleBin && archiveAvailable
            findItem(R.id.unarchive).isVisible =
                threadItems.isNotEmpty() && conversation?.isArchived == true && !isRecycleBin && archiveAvailable
            findItem(R.id.rename_conversation).isVisible =
                participants.size > 1 && conversation != null && !isRecycleBin
            findItem(R.id.conversation_details).isVisible = conversation != null && !isRecycleBin
            findItem(R.id.block_number).title =
                getString(org.fossify.commons.R.string.block_number)
            findItem(R.id.block_number).isVisible = !isRecycleBin
            findItem(R.id.dial_number).isVisible =
                participants.size == 1 && !isSpecialNumber() && !isRecycleBin
            findItem(R.id.manage_people).isVisible = !isSpecialNumber() && !isRecycleBin
            findItem(R.id.mark_as_unread).isVisible = threadItems.isNotEmpty() && !isRecycleBin
            findItem(R.id.search_in_conversation).isVisible = threadItems.isNotEmpty()
            val isMuted = isConversationMuted(threadId)
            findItem(R.id.mute_conversation).isVisible = !isMuted && !isRecycleBin
            findItem(R.id.unmute_conversation).isVisible = isMuted && !isRecycleBin

            // allow saving number in cases when we don't have it stored yet
            findItem(R.id.add_number_to_contact).isVisible =
                participants.size == 1 && participants.first().name == firstPhoneNumber && !isRecycleBin
            findItem(R.id.copy_number).isVisible =
                participants.size == 1 && !firstPhoneNumber.isNullOrEmpty() && !isRecycleBin
        }
    }

    private fun setupOptionsMenu() {
        binding.threadToolbar.setOnMenuItemClickListener { menuItem ->
            if (participants.isEmpty()) return@setOnMenuItemClickListener true
            if (handleNotificationMenuItem(menuItem.itemId)) return@setOnMenuItemClickListener true
            return@setOnMenuItemClickListener handleMenuItemAction(menuItem)
        }
    }

    /** The search and the notification items of the menu; returns whether [itemId] was one. */
    private fun handleNotificationMenuItem(itemId: Int): Boolean {
        when (itemId) {
            R.id.search_in_conversation -> searchBar.open()
            R.id.mute_conversation -> askMuteConversations(listOf(threadId)) { refreshMenuItems() }
            R.id.unmute_conversation -> {
                unmuteConversations(listOf(threadId))
                toast(R.string.notifications_turned_on)
                refreshMenuItems()
            }

            else -> return false
        }
        return true
    }

    private fun handleMenuItemAction(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.block_number -> blockNumber()
            R.id.delete -> askConfirmDelete()
            R.id.restore -> askConfirmRestoreAll()
            R.id.archive -> archiveConversation()
            R.id.unarchive -> unarchiveConversation()
            R.id.rename_conversation -> renameConversation()
            R.id.conversation_details -> launchConversationDetails(threadId)
            R.id.add_number_to_contact -> addNumberToContact()
            R.id.copy_number -> copyNumberToClipboard()
            R.id.dial_number -> dialNumber()
            R.id.manage_people -> managePeople()
            R.id.mark_as_unread -> markAsUnread()
            else -> return false
        }

        return true
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (resultCode != Activity.RESULT_OK) return
        val data = resultData?.data

        if (requestCode == CAPTURE_PHOTO_INTENT && capturedImageUri != null) {
            addAttachment(capturedImageUri!!)
        } else if (data != null) {
            when (requestCode) {
                CAPTURE_VIDEO_INTENT,
                PICK_DOCUMENT_INTENT,
                CAPTURE_AUDIO_INTENT,
                PICK_PHOTO_INTENT,
                PICK_VIDEO_INTENT -> addAttachment(data)

                PICK_CONTACT_INTENT -> addContactAttachment(data)
                PICK_SAVE_FILE_INTENT -> saveAttachments(resultData)
                PICK_SAVE_DIR_INTENT -> saveAttachments(resultData)
            }
        }
    }

    private fun setupCachedMessages(callback: () -> Unit) {
        ensureBackgroundThread {
            val dbMessages = try {
                if (isRecycleBin) {
                    messagesDB.getThreadMessagesFromRecycleBin(threadId)
                } else {
                    if (config.useRecycleBin) {
                        messagesDB.getNonRecycledThreadMessages(threadId)
                    } else {
                        messagesDB.getThreadMessages(threadId)
                    }
                }
            } catch (e: Exception) {
                emptyList()
            }
            clearExpiredScheduledMessages(threadId, dbMessages)
            val cachedMessages = dbMessages
                .filterNot { it.isScheduled && it.millis() < System.currentTimeMillis() }
                .toSortedMessages()
                .takeLast(MESSAGES_LIMIT)
            updateMessagesList { cachedMessages }

            setupParticipants()
            setupAdapter()

            runOnUiThread {
                if (cachedMessages.isEmpty() && !isSpecialNumber()) {
                    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
                    binding.messageHolder.threadTypeMessage.requestFocus()
                }

                setupThreadTitle()
                setupSIMSelector()
                updateMessageType()
                callback()
            }
        }
    }

    private fun setupThread(callback: () -> Unit) {
        val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
        ensureBackgroundThread {
            privateContacts = MyContactsContentProvider.getSimpleContacts(this, privateCursor)

            val cachedMessages = messages
            val cachedMessagesCode = cachedMessages.hashCode()
            if (!isRecycleBin) {
                val latestPage = getMessages(threadId).filterNotRecycled()
                // the cached messages come from the local database, trust the provider over them
                updateMessagesList { current ->
                    current.mergeLatestPage(cachedMessages, latestPage, keepOlderMessages = false)
                }
            }

            val providerParticipantsChanged = reconcileProviderParticipants()
            val hasParticipantWithoutName = participants.any { contact ->
                contact.phoneNumbers.map { it.normalizedNumber }.contains(contact.name)
            }

            try {
                if (canReuseLoadedThread(providerParticipantsChanged, cachedMessagesCode, hasParticipantWithoutName)) {
                    setupAdapter()
                    runOnUiThread { callback() }
                    return@ensureBackgroundThread
                }
            } catch (ignored: Exception) {
            }

            setupParticipants()

            // check if no participant came from a privately stored contact in Simple Contacts
            if (privateContacts.isNotEmpty()) {
                val senderNumbersToReplace = HashMap<String, String>()
                participants.filter { it.doesHavePhoneNumber(it.name) }.forEach { participant ->
                    privateContacts.firstOrNull { it.doesHavePhoneNumber(participant.phoneNumbers.first().normalizedNumber) }
                        ?.apply {
                            senderNumbersToReplace[participant.phoneNumbers.first().normalizedNumber] =
                                name
                            participant.name = name
                            participant.photoUri = photoUri
                        }
                }

                messages.forEach { message ->
                    if (senderNumbersToReplace.keys.contains(message.senderName)) {
                        message.senderName = senderNumbersToReplace[message.senderName]!!
                    }
                }
            }

            if (participants.isEmpty()) {
                val name = intent.getStringExtra(THREAD_TITLE) ?: ""
                val numbers = getPhoneNumbersFromIntent()
                if (numbers.isEmpty()) {
                    toast(org.fossify.commons.R.string.unknown_error_occurred)
                    finish()
                    return@ensureBackgroundThread
                }

                numbers.forEach { number ->
                    val phoneNumber = PhoneNumber(number, 0, "", number)
                    val contact = SimpleContact(
                        rawId = number.hashCode(),
                        contactId = number.hashCode(),
                        name = if (numbers.size == 1) name.ifBlank { number } else number,
                        photoUri = "",
                        phoneNumbers = arrayListOf(phoneNumber),
                        birthdays = ArrayList(),
                        anniversaries = ArrayList()
                    )
                    participants.add(contact)
                }
            }

            if (!isRecycleBin) {
                messages.chunked(30).forEach { currentMessages ->
                    messagesDB.insertMessages(*currentMessages.toTypedArray())
                }
            }

            setupAdapter()
            runOnUiThread {
                setupThreadTitle()
                setupSIMSelector()
                callback()
            }
        }
    }

    /** Applies [transform] to the current messages atomically and returns the new list. */
    private fun updateMessagesList(transform: (List<Message>) -> List<Message>): List<Message> {
        return synchronized(messagesLock) {
            messages = transform(messages)
            messagesVersion++
            messages
        }
    }

    private fun List<Message>.filterNotRecycled(): List<Message> {
        if (!config.useRecycleBin) {
            return this
        }

        val recycledMessages = messagesDB.getThreadMessagesFromRecycleBin(threadId)
        return filterNotInByKey(recycledMessages) { it.getStableId() }
    }

    /** Builds the thread items from the current messages, along with the version they were built from. */
    private fun buildThreadItems(): Pair<Long, List<ThreadItem>> {
        val (version, messageSnapshot) = synchronized(messagesLock) { messagesVersion to messages }
        return version to getThreadItems(messageSnapshot)
    }

    /**
     * Makes [items] the current thread items, unless items built from newer messages were already
     * applied. Must be called on the UI thread; returns whether the adapter should be updated.
     */
    private fun applyThreadItems(version: Long, items: List<ThreadItem>): Boolean {
        if (version < appliedThreadItemsVersion) {
            return false
        }

        appliedThreadItemsVersion = version
        threadItems = items
        return true
    }

    private fun canReuseLoadedThread(
        providerParticipantsChanged: Boolean,
        cachedMessagesCode: Int,
        hasParticipantWithoutName: Boolean,
    ): Boolean {
        if (providerParticipantsChanged || participants.isEmpty() || hasParticipantWithoutName) {
            return false
        }

        return messages.hashCode() == cachedMessagesCode
    }

    private fun getOrCreateThreadAdapter(): ThreadAdapter {
        var currAdapter = binding.threadMessagesList.adapter
        if (currAdapter == null) {
            currAdapter = ThreadAdapter(
                activity = this,
                recyclerView = binding.threadMessagesList,
                itemClick = { handleItemClick(it) },
                isRecycleBin = isRecycleBin,
                deleteMessages = { messages, toRecycleBin, fromRecycleBin ->
                    deleteMessages(
                        messages,
                        toRecycleBin,
                        fromRecycleBin
                    )
                },
                onQuoteClick = ::jumpToQuotedMessage
            )

            binding.threadMessagesList.adapter = currAdapter
            ItemTouchHelper(MessageSwipeToReply(this, currAdapter) { startReply(it) })
                .attachToRecyclerView(binding.threadMessagesList)
        }
        return currAdapter as ThreadAdapter
    }

    private fun setupAdapter() {
        val (version, latestThreadItems) = buildThreadItems()

        runOnUiThread {
            if (!applyThreadItems(version, latestThreadItems)) {
                return@runOnUiThread
            }

            refreshMenuItems()
            getOrCreateThreadAdapter().apply {
                val hasNewItems = currentList.isNotEmpty() &&
                    currentList.lastOrNull() != latestThreadItems.lastOrNull()
                val wasAtBottom = isScrolledToBottom()
                val newReceivedCount = if (hasNewItems && !wasAtBottom) {
                    countNewReceivedMessages(currentList, latestThreadItems)
                } else {
                    0
                }
                val scrollPosition = if (hasNewItems && wasAtBottom) latestThreadItems.lastIndex else -1
                updateMessages(latestThreadItems, scrollPosition)
                if (hasNewItems && !wasAtBottom) {
                    // a new message arrived below the visible area, offer a way down to it
                    newMessagesBelowCount += newReceivedCount
                    showScrollToBottomButton()
                }
            }
        }

        SimpleContactsHelper(this).getAvailableContacts(false) { contacts ->
            contacts.addAll(privateContacts)
            runOnUiThread {
                val adapter = AutoCompleteTextViewAdapter(this, contacts)
                binding.addContactOrNumber.setAdapter(adapter)
                binding.addContactOrNumber.imeOptions = EditorInfo.IME_ACTION_NEXT
                binding.addContactOrNumber.setOnItemClickListener { _, _, position, _ ->
                    val currContacts =
                        (binding.addContactOrNumber.adapter as AutoCompleteTextViewAdapter).resultList
                    val selectedContact = currContacts[position]
                    maybeShowNumberPickerDialog(selectedContact.phoneNumbers) { phoneNumber ->
                        val contactWithSelectedNumber = selectedContact.copy(
                            phoneNumbers = arrayListOf(phoneNumber)
                        )
                        addSelectedContact(contactWithSelectedNumber)
                    }
                }

                binding.addContactOrNumber.onTextChangeListener {
                    binding.confirmInsertedNumber.beVisibleIf(it.length > 2)
                }
            }
        }

        runOnUiThread {
            binding.confirmInsertedNumber.setOnClickListener {
                val number = binding.addContactOrNumber.value
                val phoneNumber = PhoneNumber(number, 0, "", number)
                val contact = SimpleContact(
                    rawId = number.hashCode(),
                    contactId = number.hashCode(),
                    name = number,
                    photoUri = "",
                    phoneNumbers = arrayListOf(phoneNumber),
                    birthdays = ArrayList(),
                    anniversaries = ArrayList()
                )
                addSelectedContact(contact)
            }
        }
    }

    /**
     * Whether the list shows its last items. A new message often adds two items (date and message),
     * and the last one can be a small status row, so allow a couple of items below the screen.
     */
    private fun isScrolledToBottom(): Boolean {
        val layoutManager = binding.threadMessagesList.layoutManager as LinearLayoutManager
        val lastVisiblePosition = layoutManager.findLastVisibleItemPosition()
        return lastVisiblePosition >= getOrCreateThreadAdapter().itemCount - SCROLL_TO_BOTTOM_TOLERANCE
    }

    private fun countNewReceivedMessages(oldItems: List<ThreadItem>, newItems: List<ThreadItem>): Int {
        val oldIds = oldItems.filterIsInstance<Message>().mapTo(HashSet()) { it.getStableId() }
        return newItems.count { it is Message && it.isReceivedMessage() && it.getStableId() !in oldIds }
    }

    private fun showScrollToBottomButton() {
        binding.scrollToBottomFab.show()
        binding.scrollToBottomBadge.apply {
            beVisibleIf(newMessagesBelowCount > 0)
            text = if (newMessagesBelowCount > MAX_SCROLL_BADGE_COUNT) {
                "$MAX_SCROLL_BADGE_COUNT+"
            } else {
                newMessagesBelowCount.toString()
            }
        }
    }

    private fun hideScrollToBottomButton() {
        newMessagesBelowCount = 0
        binding.scrollToBottomFab.hide()
        binding.scrollToBottomBadge.beGone()
    }

    private fun scrollToBottom() {
        val position = getOrCreateThreadAdapter().currentList.lastIndex
        if (position >= 0) {
            binding.threadMessagesList.smoothScrollToPosition(position)
        }
    }

    private fun setupScrollListener() {
        binding.threadMessagesList.onScroll(
            onScrolled = { dx, dy ->
                tryLoadMoreMessages()
                val layoutManager = binding.threadMessagesList.layoutManager as LinearLayoutManager
                val lastVisibleItemPosition = layoutManager.findLastCompletelyVisibleItemPosition()
                val isCloseToBottom =
                    lastVisibleItemPosition >= getOrCreateThreadAdapter().itemCount - SCROLL_TO_BOTTOM_FAB_LIMIT
                if (isCloseToBottom) hideScrollToBottomButton() else showScrollToBottomButton()
            },
            onScrollStateChanged = { newState ->
                if (newState == RecyclerView.SCROLL_STATE_IDLE) tryLoadMoreMessages()
            }
        )
    }

    private fun handleItemClick(any: Any) {
        when {
            any is Message && any.isScheduled -> showScheduledMessageInfo(any)
            any is Message && any.type == Telephony.Sms.MESSAGE_TYPE_FAILED -> retryFailedMessage(any.id)
            any is ThreadError -> retryFailedMessage(any.messageId)
        }
    }

    /**
     * Resends a failed 1:1 SMS in place, reusing its row.
     *
     * Failed MMS and group SMS can't be resent in place: an MMS id may match an unrelated SMS
     * row (separate id sequences), and a group SMS is fanned out to one row per recipient.
     * For those, the text is copied to the input box and sending creates a new message.
     */
    private fun retryFailedMessage(messageId: Long) {
        val message = messages.firstOrNull {
            it.id == messageId && it.type == Telephony.Sms.MESSAGE_TYPE_FAILED
        } ?: return
        if (message.type != Telephony.Sms.MESSAGE_TYPE_FAILED) {
            return
        }

        val addresses = participants.getAddresses()
        if (message.isMMS || message.body.isEmpty() || addresses.size > 1) {
            binding.messageHolder.threadTypeMessage.setText(message.body)
            return
        }

        val subscriptionId = availableSIMCards
            .firstOrNull { it.subscriptionId == message.subscriptionId }?.subscriptionId
            ?: availableSIMCards.getOrNull(currentSIMCardIndex)?.subscriptionId
            ?: SmsManager.getDefaultSmsSubscriptionId()

        // Mark it as sending right away, before the provider refresh, so a quick second tap
        // can't send the same SMS twice.
        val stableId = message.getStableId()
        updateMessagesList { current ->
            current.map {
                if (it.getStableId() == stableId) it.copy(type = Telephony.Sms.MESSAGE_TYPE_OUTBOX) else it
            }
        }
        val (version, newItems) = buildThreadItems()
        if (applyThreadItems(version, newItems)) {
            getOrCreateThreadAdapter().updateMessages(newItems)
        }

        refreshedSinceSent = false
        sendMessageCompat(
            text = message.body,
            addresses = addresses,
            subId = subscriptionId,
            attachments = emptyList(),
            messageId = message.id
        )
        refreshMessages()
    }

    private fun deleteMessages(
        messagesToRemove: List<Message>,
        toRecycleBin: Boolean,
        fromRecycleBin: Boolean,
    ) {
        val idsToRemove = messagesToRemove.mapTo(HashSet()) { it.getStableId() }
        val remainingMessages = updateMessagesList { current ->
            current.filterNot { it.getStableId() in idsToRemove }
        }
        val (version, latestThreadItems) = buildThreadItems()

        runOnUiThread {
            messagesToRemove.forEach { message ->
                message.attachment?.attachments?.forEach { AudioPlayerManager.release(it.getUri()) }
            }
            val deletePosition = threadItems.indexOf(messagesToRemove.first())
            if (remainingMessages.isEmpty()) {
                applyThreadItems(version, latestThreadItems)
                finish()
            } else {
                getOrCreateThreadAdapter().apply {
                    if (applyThreadItems(version, latestThreadItems)) {
                        updateMessages(latestThreadItems, scrollPosition = deletePosition)
                    }
                    finishActMode()
                }
            }
        }

        messagesToRemove.forEach { message ->
            val messageId = message.id
            if (message.isScheduled) {
                deleteScheduledMessage(messageId, message.isMMS)
                cancelScheduleSendPendingIntent(messageId)
            } else {
                if (toRecycleBin) {
                    moveMessageToRecycleBin(message)
                } else if (fromRecycleBin) {
                    restoreMessageFromRecycleBin(messageId, message.isMMS)
                } else {
                    deleteMessage(messageId, message.isMMS)
                }
            }
        }
        updateLastConversationMessage(threadId)

        // move all scheduled messages to a temporary thread when there are no real messages left
        if (remainingMessages.isNotEmpty() && remainingMessages.all { it.isScheduled }) {
            val scheduledMessage = remainingMessages.last()
            val fakeThreadId = generateRandomId()
            createTemporaryThread(scheduledMessage, fakeThreadId, conversation)
            updateScheduledMessagesThreadId(remainingMessages, fakeThreadId)
            threadId = fakeThreadId
        }
    }

    /** The messages matching [query], without those this view does not show. Runs off the main thread. */
    private fun searchConversation(query: String): List<ThreadSearchHit> {
        val recycledKeys = if (config.useRecycleBin) {
            messagesDB.getThreadMessagesFromRecycleBin(threadId).map { it.getProviderKey() }.toSet()
        } else {
            emptySet()
        }

        val hideReactions = config.showReactionsAsEmojis
        return searchThreadMessages(threadId, query).filter { hit ->
            val isShownHere = (hit.getProviderKey() in recycledKeys) == isRecycleBin
            isShownHere && !(hideReactions && ReactionParser.parse(hit.body) != null)
        }
    }

    /** Scrolls to the message the conversation was opened for, from a search or the starred messages. */
    private fun jumpToSearchedMessage() {
        val searchedMessageId = intent.getLongExtra(SEARCHED_MESSAGE_ID, -1L)
        val isMms = if (intent.hasExtra(SEARCHED_MESSAGE_IS_MMS)) {
            intent.getBooleanExtra(SEARCHED_MESSAGE_IS_MMS, false)
        } else {
            null
        }
        intent.removeExtra(SEARCHED_MESSAGE_ID)
        intent.removeExtra(SEARCHED_MESSAGE_IS_MMS)
        if (searchedMessageId != -1L) {
            jumpToMessage(searchedMessageId, isMms)
        }
    }

    /** Stars [messages] or removes their star, then shows it on them. */
    fun setMessagesStarred(messages: List<Message>, starred: Boolean) {
        val title = binding.threadToolbar.title?.toString().orEmpty()
        ensureBackgroundThread {
            setMessagesStarred(messages, title, starred)
            runOnUiThread {
                toast(if (starred) R.string.message_starred else R.string.message_unstarred)
                getOrCreateThreadAdapter().notifyItemRangeChanged(0, getOrCreateThreadAdapter().itemCount)
            }
        }
    }

    /** Scrolls to the message that [quote], in [message], replies to: the latest one before it. */
    private fun jumpToQuotedMessage(message: Message, quote: MessageQuote) {
        val isQuoted = { body: String, date: Long, key: Long ->
            key != message.getProviderKey() && date <= message.date * MILLIS_PER_SECOND && quote.isQuoting(body)
        }
        val loaded = messages.lastOrNull { isQuoted(it.body, it.date * MILLIS_PER_SECOND, it.getProviderKey()) }
        if (loaded != null) {
            jumpToMessage(loaded.id, loaded.isMMS)
            return
        }

        // Older than the loaded messages: look for it in the whole conversation
        ensureBackgroundThread {
            val hit = searchThreadMessages(threadId, quote.excerpt.substringBefore(' '))
                .firstOrNull { isQuoted(it.body, it.dateMillis, it.getProviderKey()) }
            runOnUiThread {
                if (hit != null) {
                    jumpToMessage(hit.id, hit.isMms)
                } else {
                    toast(R.string.quoted_message_not_found)
                }
            }
        }
    }

    /**
     * Scrolls to the message [messageId], loading older messages until it is found. [isMms]
     * tells SMS and MMS apart when known, as their ids can be the same.
     */
    private fun jumpToMessage(messageId: Long, isMms: Boolean? = null, smoothScroll: Boolean = true) {
        val isWanted = { message: Message -> message.id == messageId && (isMms == null || message.isMMS == isMms) }
        val findIndex = { threadItems.indexOfFirst { it is Message && isWanted(it) } }
        if (messages.any(isWanted)) {
            scrollToThreadItem(findIndex(), smoothScroll)
            return
        }

        ensureBackgroundThread {
            if (loadingOlderMessages) return@ensureBackgroundThread
            loadingOlderMessages = true
            isJumpingToMessage = true

            var cutoff = messages.firstOrNull()?.date ?: Int.MAX_VALUE
            var found = false
            var loops = 0

            // not the best solution, but this will do for now.
            while (!found && !allMessagesFetched) {
                if (fetchOlderMessages(cutoff).isEmpty() || loops >= 1000) break
                val messageSnapshot = messages
                cutoff = messageSnapshot.first().date
                found = messageSnapshot.any(isWanted)
                loops++
            }

            val (version, latestThreadItems) = buildThreadItems()
            runOnUiThread {
                loadingOlderMessages = false
                val isApplied = applyThreadItems(version, latestThreadItems)
                val index = findIndex()
                if (isApplied) {
                    getOrCreateThreadAdapter().updateMessages(
                        newMessages = latestThreadItems, scrollPosition = index, smoothScroll = smoothScroll
                    )
                } else {
                    scrollToThreadItem(index, smoothScroll)
                }
                isJumpingToMessage = false
            }
        }
    }

    private fun scrollToThreadItem(index: Int, smoothScroll: Boolean) {
        if (index == -1) return
        if (smoothScroll) {
            binding.threadMessagesList.smoothScrollToPosition(index)
        } else {
            // Shows the message a bit below the top, where the eye looks first
            val layoutManager = binding.threadMessagesList.layoutManager as LinearLayoutManager
            layoutManager.scrollToPositionWithOffset(index, binding.threadMessagesList.height / SEARCH_HIT_OFFSET_RATIO)
        }
    }

    private fun tryLoadMoreMessages() {
        if (isJumpingToMessage) return
        val layoutManager = binding.threadMessagesList.layoutManager as LinearLayoutManager
        if (layoutManager.findFirstVisibleItemPosition() <= PREFETCH_THRESHOLD) {
            loadMoreMessages()
        }
    }

    private fun loadMoreMessages() {
        val messageSnapshot = messages
        if (messageSnapshot.isEmpty() || allMessagesFetched || loadingOlderMessages) return
        loadingOlderMessages = true
        val cutoff = messageSnapshot.first().date
        ensureBackgroundThread {
            fetchOlderMessages(cutoff)
            val (version, latestThreadItems) = buildThreadItems()
            runOnUiThread {
                loadingOlderMessages = false
                if (applyThreadItems(version, latestThreadItems)) {
                    getOrCreateThreadAdapter().updateMessages(latestThreadItems)
                }
            }
        }
    }

    private fun fetchOlderMessages(cutoff: Int): List<Message> {
        val messageSnapshot = messages
        val recycledMessages = if (config.useRecycleBin) {
            messagesDB.getThreadMessagesFromRecycleBin(threadId)
        } else {
            emptyList()
        }

        var pageCutoff = cutoff
        while (true) {
            val olderFromProvider = getMessages(threadId, pageCutoff)
                .filterNotInByKey(messageSnapshot) { it.getStableId() }
            if (olderFromProvider.isEmpty()) {
                allMessagesFetched = true
                return olderFromProvider
            }

            val older = olderFromProvider.filterNotInByKey(recycledMessages) { it.getStableId() }
            if (older.isNotEmpty()) {
                // merge into the current list, which may have changed during the query
                updateMessagesList { current ->
                    (current + older.filterNotInByKey(current) { it.getStableId() }).toSortedMessages()
                }
                return older
            }

            // the whole page is in the recycle bin, keep looking further back
            pageCutoff = olderFromProvider.minOf { it.date }
        }
    }

    private fun loadConversation() {
        handlePermission(PERMISSION_READ_PHONE_STATE) { granted ->
            if (granted) {
                setupButtons()
                setupConversation()
                setupCachedMessages {
                    setupThread {
                        jumpToSearchedMessage()
                    }
                    setupScrollListener()
                }
            } else {
                finish()
            }
        }
    }

    private fun setupConversation() {
        ensureBackgroundThread {
            conversation = conversationsDB.getConversationWithThreadId(threadId)
            // checked here, once loaded: the thread setup runs in parallel and may finish first
            if (conversation == null && isLaunchedFromShortcut) {
                runOnUiThread { closeDeletedShortcutThread() }
            }
        }
    }

    /** The shortcut points to a conversation that was deleted. */
    private fun closeDeletedShortcutThread() {
        if (isFinishing || isDestroyed) return
        if (isTaskRoot) {
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                startActivity(this)
            }
        }
        finish()
    }

    private fun setupButtons() = binding.apply {
        updateTextColors(threadHolder)
        val textColor = getProperTextColor()

        binding.messageHolder.apply {
            threadInputPill.background = roundedBackground(getSurfaceColor(), INPUT_PILL_RADIUS_DP)
            updateSendButtonDrawable()

            confirmManageContacts.applyColorFilter(textColor)
            threadAddAttachment.applyColorFilter(textColor)
            threadQuickReplies.applyColorFilter(textColor)

            val properPrimaryColor = getProperPrimaryColor()
            threadMessagesFastscroller.updateColors(properPrimaryColor)

            threadCharacterCounter.beVisibleIf(config.showCharacterCounter)
            threadCharacterCounter.setTextSize(TypedValue.COMPLEX_UNIT_PX, getTextSize())

            threadTypeMessage.setTextSize(TypedValue.COMPLEX_UNIT_PX, getTextSize())
            threadSendMessage.setOnClickListener {
                if (isSendButtonMic && !isScheduledMessage) recordVoiceMessage() else sendMessage()
            }

            threadSendMessage.setOnLongClickListener {
                if (!isScheduledMessage && !isSendButtonMic) {
                    launchScheduleSendDialog()
                }
                true
            }

            threadSendMessage.isClickable = false
            threadTypeMessage.onTextChangeListener {
                checkSendMessageAvailability()
                val messageString = removeDiacriticsIfNeeded(it)
                val messageLength = SmsMessage.calculateLength(messageString, false)
                @SuppressLint("SetTextI18n")
                threadCharacterCounter.text = "${messageLength[2]}/${messageLength[0]}"
            }

            if (config.sendOnEnter) {
                threadTypeMessage.inputType = EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES
                threadTypeMessage.imeOptions = EditorInfo.IME_ACTION_SEND
                threadTypeMessage.setOnEditorActionListener { _, action, _ ->
                    if (action == EditorInfo.IME_ACTION_SEND) {
                        dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                        return@setOnEditorActionListener true
                    }
                    false
                }

                threadTypeMessage.setOnKeyListener { _, keyCode, event ->
                    if (keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP) {
                        sendMessage()
                        return@setOnKeyListener true
                    }
                    false
                }
            }

            confirmManageContacts.setOnClickListener {
                hideKeyboard()
                threadAddContacts.beGone()

                val numbers = HashSet<String>()
                participants.forEach { contact ->
                    contact.phoneNumbers.forEach {
                        numbers.add(it.normalizedNumber)
                    }
                }

                val newThreadId = getThreadId(numbers)
                if (threadId != newThreadId) {
                    hideKeyboard()
                    Intent(this@ThreadActivity, ThreadActivity::class.java).apply {
                        putExtra(THREAD_ID, newThreadId)
                        putExtra(THREAD_NUMBER, Gson().toJson(numbers))
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        startActivity(this)
                    }
                }
            }

            threadTypeMessage.setText(intent.getStringExtra(THREAD_TEXT))
            threadQuickReplies.setOnClickListener { showQuickReplies() }
            threadAddAttachment.setOnClickListener {
                if (attachmentPickerHolder.isVisible()) {
                    isAttachmentPickerVisible = false
                    hideAttachmentPicker()
                    window.insetsController(binding.messageHolder.threadTypeMessage)
                        .show(WindowInsetsCompat.Type.ime())
                } else {
                    isAttachmentPickerVisible = true
                    showAttachmentPicker()
                    window.insetsController(binding.messageHolder.threadTypeMessage)
                        .hide(WindowInsetsCompat.Type.ime())
                }
                binding.messageHolder.threadTypeMessage.requestApplyInsets()
            }

            addRestoredAttachments()
            if (intent.extras?.containsKey(THREAD_ATTACHMENT_URI) == true) {
                intent.getStringExtra(THREAD_ATTACHMENT_URI)?.toUri()?.let { addAttachment(it) }
            } else if (intent.extras?.containsKey(THREAD_ATTACHMENT_URIS) == true) {
                (intent.getSerializableExtra(THREAD_ATTACHMENT_URIS) as? ArrayList<Uri?>)?.filterNotNull()?.forEach {
                    addAttachment(it)
                }
            }
            scrollToBottomFab.setOnClickListener {
                scrollToBottom()
            }
            scrollToBottomFab.backgroundTintList = ColorStateList.valueOf(getBottomBarColor())
            scrollToBottomFab.applyColorFilter(textColor)
            val primaryColor = getProperPrimaryColor()
            scrollToBottomBadge.setTextColor(primaryColor.getContrastColor())
            scrollToBottomBadge.background?.applyColorFilter(primaryColor)
        }

        setupScheduleSendUi()
    }

    private fun askForExactAlarmPermissionIfNeeded(callback: () -> Unit = {}) {
        if (isSPlus()) {
            val alarmManager: AlarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            if (alarmManager.canScheduleExactAlarms()) {
                callback()
            } else {
                PermissionRequiredDialog(
                    activity = this,
                    textId = org.fossify.commons.R.string.allow_alarm_scheduled_messages,
                    positiveActionCallback = {
                        openRequestExactAlarmSettings(BuildConfig.APPLICATION_ID)
                    },
                )
            }
        } else {
            callback()
        }
    }

    private fun hasOnlyScheduledMessages(): Boolean {
        return messages.isNotEmpty() && messages.all { it.isScheduled }
    }

    private fun getProviderThreadParticipants(): ArrayList<SimpleContact>? {
        if (isRecycleBin || threadId <= 0L || hasOnlyScheduledMessages()) {
            return null
        }

        return getThreadParticipants(threadId, null).takeIf { it.isNotEmpty() }
    }

    private fun reconcileProviderParticipants(): Boolean {
        val providerParticipants = getProviderThreadParticipants() ?: return false
        val participantsChanged = participants.getAddresses() != providerParticipants.getAddresses()
        participants = providerParticipants

        if (participantsChanged) {
            runOnUiThread {
                maybeDisableShortCodeReply()
            }
        }

        return participantsChanged
    }

    private fun setupParticipants() {
        if (participants.isEmpty()) {
            participants = if (messages.isEmpty()) {
                val intentNumbers = getPhoneNumbersFromIntent()
                val participants = getThreadParticipants(threadId, null)
                fixParticipantNumbers(participants, intentNumbers)
            } else {
                getProviderThreadParticipants() ?: messages.first().participants
            }
            runOnUiThread {
                maybeDisableShortCodeReply()
            }
        }
    }

    private fun isSpecialNumber(): Boolean {
        val addresses = participants.getAddresses()
        return addresses.any { isShortCodeWithLetters(it) }
    }

    private fun maybeDisableShortCodeReply() {
        if (isSpecialNumber() && !isRecycleBin) {
            currentFocus?.clearFocus()
            hideKeyboard()
            binding.messageHolder.threadTypeMessage.text?.clear()
            binding.messageHolder.root.beGone()
            binding.shortCodeHolder.root.beVisible()
            val textColor = getProperTextColor()
            binding.shortCodeHolder.replyDisabledText.setTextColor(textColor)
            binding.shortCodeHolder.replyDisabledInfo.apply {
                applyColorFilter(textColor)
                setOnClickListener {
                    InvalidNumberDialog(
                        activity = this@ThreadActivity,
                        text = getString(R.string.invalid_short_code_desc)
                    )
                }
                tooltipText = getString(org.fossify.commons.R.string.more_info)
            }
        }
    }

    private fun setupThreadTitle() {
        val title = conversation?.title.takeUnless { it.isNullOrEmpty() } ?: participants.getThreadTitle()
        val isGroup = conversation?.isGroupConversation ?: (participants.size > 1)
        threadHeader.bindTitle(title, conversation?.photoUri, isGroup)
        updateHeaderSubtitle()
    }

    /** Under the name: the SIM in use and its operator, or with a single SIM the phone number. */
    private fun updateHeaderSubtitle() {
        val sim = availableSIMCards.getOrNull(currentSIMCardIndex)?.takeIf { availableSIMCards.size > 1 }
        val title = binding.threadToolbar.title?.toString()
        val number = participants.singleOrNull()?.phoneNumbers?.firstOrNull()?.value?.takeIf { it != title }
        threadHeader.bindSubtitle(sim?.id, simOperators.getOrNull(currentSIMCardIndex), number)
    }

    @SuppressLint("MissingPermission")
    private fun setupSIMSelector() {
        // rebuilt on every refresh, so a SIM removed or disabled meanwhile is never picked
        availableSIMCards.clear()
        simOperators.clear()
        val availableSIMs = subscriptionManagerCompat().activeSubscriptionInfoList.orEmpty()
        if (availableSIMs.size <= 1) {
            hideSIMSelector()
        } else {
            availableSIMs.forEachIndexed { index, subscriptionInfo ->
                var label = subscriptionInfo.displayName?.toString() ?: ""
                if (subscriptionInfo.number?.isNotEmpty() == true) {
                    label += " (${subscriptionInfo.number})"
                }
                val simCard = SIMCard(index + 1, subscriptionInfo.subscriptionId, label)
                availableSIMCards.add(simCard)
                simOperators.add((subscriptionInfo.carrierName ?: subscriptionInfo.displayName)?.toString().orEmpty())
            }

            val numbers = ArrayList<String>()
            participants.forEach { contact ->
                contact.phoneNumbers.forEach {
                    numbers.add(it.normalizedNumber)
                }
            }

            if (numbers.isEmpty()) {
                return
            }

            currentSIMCardIndex = getProperSimIndex(availableSIMs, numbers)
            updateHeaderSubtitle()
            binding.messageHolder.threadSelectSimIcon.applyColorFilter(getProperTextColor())
            binding.messageHolder.threadSelectSimIcon.beVisible()
            binding.messageHolder.threadSelectSimNumber.beVisible()

            if (availableSIMCards.isNotEmpty()) {
                binding.messageHolder.threadSelectSimIcon.setOnClickListener {
                    currentSIMCardIndex = (currentSIMCardIndex + 1) % availableSIMCards.size
                    val currentSIMCard = availableSIMCards[currentSIMCardIndex]
                    @SuppressLint("SetTextI18n")
                    binding.messageHolder.threadSelectSimNumber.text = currentSIMCard.id.toString()
                    val currentSubscriptionId = currentSIMCard.subscriptionId
                    numbers.forEach {
                        config.saveUseSIMIdAtNumber(it, currentSubscriptionId)
                    }
                    toast(currentSIMCard.label)
                    updateHeaderSubtitle()
                }
            }

            binding.messageHolder.threadSelectSimNumber.setTextColor(
                getProperTextColor().getContrastColor()
            )
            try {
                @SuppressLint("SetTextI18n")
                binding.messageHolder.threadSelectSimNumber.text =
                    (availableSIMCards[currentSIMCardIndex].id).toString()
            } catch (e: Exception) {
                showErrorToast(e)
            }
        }
    }

    private fun hideSIMSelector() {
        binding.messageHolder.threadSelectSimIcon.beGone()
        binding.messageHolder.threadSelectSimNumber.beGone()
        updateHeaderSubtitle()
    }

    @SuppressLint("MissingPermission")
    private fun getProperSimIndex(
        availableSIMs: List<SubscriptionInfo>,
        numbers: List<String>,
    ): Int {
        val userPreferredSimId = config.getUseSIMIdAtNumber(numbers.first())
        val userPreferredSimIdx =
            availableSIMs.indexOfFirstOrNull { it.subscriptionId == userPreferredSimId }

        val lastMessage = messages.lastOrNull()
        val senderPreferredSimIdx = if (lastMessage?.isReceivedMessage() == true) {
            availableSIMs.indexOfFirstOrNull { it.subscriptionId == lastMessage.subscriptionId }
        } else {
            null
        }

        val defaultSmsSubscriptionId = SmsManager.getDefaultSmsSubscriptionId()
        val systemPreferredSimIdx = if (defaultSmsSubscriptionId >= 0) {
            availableSIMs.indexOfFirstOrNull { it.subscriptionId == defaultSmsSubscriptionId }
        } else {
            null
        }

        return userPreferredSimIdx ?: senderPreferredSimIdx ?: systemPreferredSimIdx ?: 0
    }

    private fun blockNumber() {
        val numbers = participants.getAddresses()
        val numbersString = TextUtils.join(", ", numbers)
        val question = String.format(
            resources.getString(org.fossify.commons.R.string.block_confirmation),
            numbersString
        )

        ConfirmationDialog(this, question) {
            ensureBackgroundThread {
                numbers.forEach {
                    addBlockedNumber(it)
                }
                refreshConversations()
                finish()
            }
        }
    }

    private fun askConfirmDelete() {
        val confirmationMessage = R.string.delete_whole_conversation_confirmation
        ConfirmationDialog(this, getString(confirmationMessage)) {
            ensureBackgroundThread {
                if (isRecycleBin) {
                    emptyMessagesRecycleBinForConversation(threadId)
                } else {
                    deleteConversation(threadId)
                }
                runOnUiThread {
                    refreshConversations()
                    finish()
                }
            }
        }
    }

    private fun askConfirmRestoreAll() {
        ConfirmationDialog(this, getString(R.string.restore_confirmation)) {
            ensureBackgroundThread {
                restoreAllMessagesFromRecycleBinForConversation(threadId)
                runOnUiThread {
                    refreshConversations()
                    finish()
                }
            }
        }
    }

    private fun archiveConversation() {
        ensureBackgroundThread {
            updateConversationArchivedStatus(threadId, true)
            runOnUiThread {
                refreshConversations()
                finish()
            }
        }
    }

    private fun unarchiveConversation() {
        ensureBackgroundThread {
            updateConversationArchivedStatus(threadId, false)
            runOnUiThread {
                refreshConversations()
                finish()
            }
        }
    }

    private fun dialNumber() {
        val phoneNumber = participants.first().phoneNumbers.first().normalizedNumber
        dialNumber(phoneNumber)
    }

    private fun copyNumberToClipboard() {
        val phoneNumber = conversation?.phoneNumber
            ?.ifEmpty { participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.value }
            ?: return
        copyToClipboard(phoneNumber)
    }

    private fun managePeople() {
        if (binding.threadAddContacts.isVisible()) {
            hideKeyboard()
            binding.threadAddContacts.beGone()
        } else {
            showSelectedContacts()
            binding.threadAddContacts.beVisible()
            binding.addContactOrNumber.requestFocus()
            showKeyboard(binding.addContactOrNumber)
        }
    }

    private fun showSelectedContacts() {
        val properPrimaryColor = getProperPrimaryColor()

        val views = ArrayList<View>()
        participants.forEach { contact ->
            ItemSelectedContactBinding.inflate(layoutInflater).apply {
                val selectedContactBg =
                    AppCompatResources.getDrawable(
                        this@ThreadActivity,
                        R.drawable.item_selected_contact_background
                    )
                (selectedContactBg as LayerDrawable).findDrawableByLayerId(R.id.selected_contact_bg)
                    .applyColorFilter(properPrimaryColor)
                selectedContactHolder.background = selectedContactBg

                selectedContactName.text = contact.name
                selectedContactName.setTextColor(properPrimaryColor.getContrastColor())
                selectedContactRemove.applyColorFilter(properPrimaryColor.getContrastColor())

                selectedContactRemove.setOnClickListener {
                    if (contact.rawId != participants.first().rawId) {
                        removeSelectedContact(contact.rawId)
                    }
                }
                views.add(root)
            }
        }
        showSelectedContact(views)
    }

    private fun addSelectedContact(contact: SimpleContact) {
        binding.addContactOrNumber.setText("")
        if (participants.map { it.rawId }.contains(contact.rawId)) {
            return
        }

        participants.add(contact)
        showSelectedContacts()
        updateMessageType()
    }

    private fun markAsUnread() {
        ensureBackgroundThread {
            conversationsDB.markUnread(threadId)
            markThreadMessagesUnread(threadId)
            runOnUiThread {
                finish()
                bus?.post(Events.RefreshConversations())
            }
        }
    }

    private fun addNumberToContact() {
        val phoneNumber =
            participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.normalizedNumber ?: return
        Intent().apply {
            action = Intent.ACTION_INSERT_OR_EDIT
            type = "vnd.android.cursor.item/contact"
            putExtra(KEY_PHONE, phoneNumber)
            launchActivityIntent(this)
        }
    }

    private fun renameConversation() {
        RenameConversationDialog(this, conversation!!) { title ->
            ensureBackgroundThread {
                conversation = renameConversation(conversation!!, newTitle = title)
                runOnUiThread {
                    setupThreadTitle()
                }
            }
        }
    }

    private fun shouldShowThreadDateTime(
        message: Message,
        prevDateTime: Int,
        prevSIMId: Int,
    ): Boolean {
        val isSentFromDifferentKnownSIM =
            prevSIMId != -1 && message.subscriptionId != -1 && prevSIMId != message.subscriptionId
        return message.date - prevDateTime > MIN_DATE_TIME_DIFF_SECS || isSentFromDifferentKnownSIM
    }

    /** The failure shown under [message], which says when it will be sent again by itself. */
    private fun getThreadError(message: Message, autoRetryIds: Set<Long>): ThreadError {
        val willRetry = !message.isMMS && message.id in autoRetryIds
        return ThreadError(message.id, message.body, getSendFailureReason(message), willRetry)
    }

    @SuppressLint("MissingPermission")
    private fun getThreadItems(messageSnapshot: List<Message>): List<ThreadItem> {
        if (isFinishing) {
            return emptyList()
        }

        val items = ArrayList<ThreadItem>()

        val subscriptionIdToSimId = HashMap<Int, String>()
        subscriptionIdToSimId[-1] = "?"
        subscriptionManagerCompat().activeSubscriptionInfoList?.forEachIndexed { index, subscriptionInfo ->
            subscriptionIdToSimId[subscriptionInfo.subscriptionId] = "${index + 1}"
        }

        val reactions = if (config.showReactionsAsEmojis) collectReactions(messageSnapshot) else null
        threadReactions = reactions
        val shownMessages = getShownMessages(messageSnapshot, reactions)

        var prevDateTime = 0
        var prevSIMId = -2
        var hadUnreadItems = markReactionsRead(messageSnapshot, reactions)
        val autoRetryIds = getPendingSmsAutoRetryIds()
        val cnt = shownMessages.size
        for (i in 0 until cnt) {
            val message = shownMessages.getOrNull(i) ?: continue
            // do not show the date/time above every message, only if the difference between the 2 messages is at least MIN_DATE_TIME_DIFF_SECS,
            // or if the message is sent from a different SIM
            if (shouldShowThreadDateTime(message, prevDateTime, prevSIMId)) {
                val simCardID = subscriptionIdToSimId[message.subscriptionId] ?: "?"
                items.add(ThreadDateTime(message.date, simCardID))
                prevDateTime = message.date
            }
            items.add(message)
            getReactionsItem(message, reactions)?.let { items.add(it) }

            if (message.type == Telephony.Sms.MESSAGE_TYPE_FAILED) {
                items.add(getThreadError(message, autoRetryIds))
            }

            if (message.type == Telephony.Sms.MESSAGE_TYPE_OUTBOX) {
                items.add(ThreadSending(message.id))
            }

            // messages are marked as read in onResume() if they arrive while the thread is in the background
            if (!message.read && isActivityVisible) {
                hadUnreadItems = true
                markMessageRead(message.id, message.isMMS)
                conversationsDB.markRead(threadId)
            }

            prevSIMId = message.subscriptionId
        }

        if (hadUnreadItems) {
            bus?.post(Events.RefreshConversations())
        }

        return items
    }

    private fun getReactionsItem(message: Message, reactions: ThreadReactionsSummary?): ThreadReactions? {
        val key = message.getProviderKey()
        val messageReactions = reactions?.reactionsByMessageKey?.get(key) ?: return null
        return ThreadReactions(key, messageReactions, message.isReceivedMessage())
    }

    private fun getShownMessages(messages: List<Message>, reactions: ThreadReactionsSummary?): List<Message> {
        reactions ?: return messages
        return messages.filter { it.getProviderKey() !in reactions.hiddenMessageKeys }
    }

    /** Reaction messages are hidden, so they are read as soon as the conversation is seen. */
    private fun markReactionsRead(messages: List<Message>, reactions: ThreadReactionsSummary?): Boolean {
        if (reactions == null || !isActivityVisible) {
            return false
        }

        val unread = messages.filter { !it.read && it.getProviderKey() in reactions.hiddenMessageKeys }
        unread.forEach { markMessageRead(it.id, it.isMMS) }
        return unread.isNotEmpty()
    }

    private fun getSendFailureReason(message: Message): String? {
        if (message.isMMS) {
            return null
        }
        val resultCode = messagingUtils.getSmsSendErrorCode(message.id) ?: return null
        return getSmsSendingError(resultCode)
    }

    private fun launchActivityForResult(
        intent: Intent,
        requestCode: Int,
        @StringRes error: Int = org.fossify.commons.R.string.no_app_found,
    ) {
        hideKeyboard()
        try {
            startActivityForResult(intent, requestCode)
        } catch (e: ActivityNotFoundException) {
            showErrorToast(getString(error))
        } catch (e: Exception) {
            showErrorToast(e)
        }
    }

    private fun getAttachmentsDir(): File {
        return File(cacheDir, "attachments").apply {
            if (!exists()) {
                mkdirs()
            }
        }
    }

    private fun launchCapturePhotoIntent() {
        val imageFile = File.createTempFile("attachment_", ".jpg", getAttachmentsDir())
        capturedImageUri = getMyFileUri(imageFile)
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, capturedImageUri)
        }
        launchActivityForResult(intent, CAPTURE_PHOTO_INTENT)
    }

    private fun launchCaptureVideoIntent() {
        val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE)
        launchActivityForResult(intent, CAPTURE_VIDEO_INTENT)
    }

    private fun recordVoiceMessage() {
        handlePermission(PERMISSION_RECORD_AUDIO) { granted ->
            if (!granted) {
                toast(org.fossify.commons.R.string.no_audio_permissions)
                return@handlePermission
            }
            VoiceRecorderDialog(this, getAttachmentsDir()) { uri, mimeType ->
                hideAttachmentPicker()
                addAttachment(uri, mimeType)
            }
        }
    }

    private fun launchGetContentIntent(mimeTypes: Array<String>, requestCode: Int) {
        Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
            launchActivityForResult(this, requestCode)
        }
    }

    private fun launchPickContactIntent() {
        Intent(Intent.ACTION_PICK).apply {
            type = ContactsContract.Contacts.CONTENT_TYPE
            launchActivityForResult(this, PICK_CONTACT_INTENT)
        }
    }

    private fun addContactAttachment(contactUri: Uri) {
        ensureBackgroundThread {
            val contact = ContactsHelper(this).getContactFromUri(contactUri)
            if (contact != null) {
                val outputFile = File(getAttachmentsDir(), "${contact.contactId}.vcf")
                val outputStream = outputFile.outputStream()

                VcfExporter().exportContacts(
                    activity = this,
                    outputStream = outputStream,
                    contacts = arrayListOf(contact),
                    showExportingToast = false,
                ) {
                    if (it == ExportResult.EXPORT_OK) {
                        val vCardUri = getMyFileUri(outputFile)
                        runOnUiThread {
                            addAttachment(vCardUri)
                        }
                    } else {
                        toast(org.fossify.commons.R.string.unknown_error_occurred)
                    }
                }
            } else {
                toast(org.fossify.commons.R.string.unknown_error_occurred)
            }
        }
    }

    private fun getAttachmentsAdapter(): AttachmentsAdapter? {
        val adapter = binding.messageHolder.threadAttachmentsRecyclerview.adapter
        return adapter as? AttachmentsAdapter
    }

    private fun getAttachmentSelections() = getAttachmentsAdapter()?.attachments ?: emptyList()

    private fun addAttachment(uri: Uri, knownMimeType: String? = null) {
        val id = uri.toString()
        if (getAttachmentSelections().any { it.id == id }) {
            toast(R.string.duplicate_item_warning)
            return
        }

        val mimeType = knownMimeType ?: contentResolver.getType(uri)
        if (mimeType == null) {
            toast(org.fossify.commons.R.string.unknown_error_occurred)
            return
        }
        val isImage = mimeType.isImageMimeType()
        val isGif = mimeType.isGifMimeType()
        if (isGif || !isImage) {
            // is it assumed that images will always be compressed below the max MMS size limit
            val fileSize = getFileSizeFromUri(uri)
            val mmsFileSizeLimit = config.mmsFileSizeLimit
            if (mmsFileSizeLimit != FILE_SIZE_NONE && fileSize > mmsFileSizeLimit) {
                toast(R.string.attachment_sized_exceeds_max_limit, length = Toast.LENGTH_LONG)
                return
            }
        }

        var adapter = getAttachmentsAdapter()
        if (adapter == null) {
            adapter = AttachmentsAdapter(
                activity = this,
                recyclerView = binding.messageHolder.threadAttachmentsRecyclerview,
                onAttachmentsRemoved = {
                    binding.messageHolder.threadAttachmentsRecyclerview.beGone()
                    checkSendMessageAvailability()
                },
                onReady = { checkSendMessageAvailability() }
            )
            binding.messageHolder.threadAttachmentsRecyclerview.adapter = adapter
        }

        binding.messageHolder.threadAttachmentsRecyclerview.beVisible()
        val attachment = AttachmentSelection(
            id = id,
            uri = uri,
            mimetype = mimeType,
            filename = getFilenameFromUri(uri),
            isPending = isImage && !isGif
        )
        adapter.addAttachment(attachment)
        checkSendMessageAvailability()
    }

    private fun saveAttachments(resultData: Intent) {
        applicationContext.contentResolver.takePersistableUriPermission(
            resultData.data!!, FLAG_GRANT_READ_URI_PERMISSION or FLAG_GRANT_WRITE_URI_PERMISSION
        )
        val destinationUri = resultData.data ?: return
        ensureBackgroundThread {
            try {
                if (DocumentsContract.isTreeUri(destinationUri)) {
                    val outputDir = DocumentFile.fromTreeUri(this, destinationUri)
                        ?: return@ensureBackgroundThread
                    pendingAttachmentsToSave?.forEach { attachment ->
                        val documentFile = outputDir.createFile(
                            attachment.mimetype,
                            attachment.filename.takeIf { it.isNotBlank() }
                                ?: attachment.uriString.getFilenameFromPath()
                        ) ?: return@forEach
                        copyToUri(src = attachment.getUri(), dst = documentFile.uri)
                    }
                } else {
                    copyToUri(pendingAttachmentsToSave!!.first().getUri(), resultData.data!!)
                }

                toast(org.fossify.commons.R.string.file_saved)
            } catch (e: Exception) {
                showErrorToast(e)
            } finally {
                pendingAttachmentsToSave = null
            }
        }
    }

    private fun checkSendMessageAvailability() {
        binding.messageHolder.apply {
            val hasText = threadTypeMessage.text!!.isNotEmpty()
            val attachments = getAttachmentSelections()
            // With nothing typed, the button records a voice message instead
            val canSend = hasText || (attachments.isNotEmpty() && attachments.none { it.isPending })
            val canRecord = !hasText && attachments.isEmpty() && !isScheduledMessage
            threadSendMessage.isEnabled = canSend || canRecord
            threadSendMessage.isClickable = canSend || canRecord
            threadSendMessage.alpha = if (canSend || canRecord) 1f else DISABLED_SEND_ALPHA
            if (isSendButtonMic != canRecord) {
                isSendButtonMic = canRecord
                updateSendButtonDrawable()
            }
        }

        updateMessageType()
    }

    private fun sendMessage() {
        var text = binding.messageHolder.threadTypeMessage.value
        if (text.isEmpty() && getAttachmentSelections().isEmpty()) {
            showErrorToast(getString(org.fossify.commons.R.string.unknown_error_occurred))
            return
        }
        scrollToBottom()

        text = removeDiacriticsIfNeeded(addReplyQuote(text))

        val subscriptionId = availableSIMCards.getOrNull(currentSIMCardIndex)?.subscriptionId
            ?: SmsManager.getDefaultSmsSubscriptionId()

        if (isScheduledMessage) {
            sendScheduledMessage(text, subscriptionId)
        } else if (!confirmGroupMessageSendIfNeeded()) {
            sendNormalMessage(text, subscriptionId)
        }
    }

    private fun confirmGroupMessageSendIfNeeded(): Boolean {
        if (config.isGroupMessageMmsPreferenceResolved ||
            participants.getAddresses().distinct().size < 2
        ) {
            return false
        }
        if (isGroupMessageConfirmationVisible) {
            return true
        }

        isGroupMessageConfirmationVisible = true
        GroupMessageSendDialog(
            activity = this,
            callback = { sendAsGroupMms ->
                config.sendGroupMessageMMS = sendAsGroupMms
                sendMessage()
            },
            onDismiss = { isGroupMessageConfirmationVisible = false }
        )
        return true
    }

    private fun sendScheduledMessage(text: String, subscriptionId: Int) {
        if (scheduledDateTime.millis < System.currentTimeMillis() + 1000L) {
            toast(R.string.must_pick_time_in_the_future)
            launchScheduleSendDialog(scheduledDateTime)
            return
        }

        if (confirmGroupMessageSendIfNeeded()) {
            return
        }

        refreshedSinceSent = false
        try {
            ensureBackgroundThread {
                val messageId = scheduledMessage?.id ?: generateRandomId()
                val message = buildScheduledMessage(text, subscriptionId, messageId)
                if (messages.isEmpty()) {
                    // create a temporary thread until a real message is sent
                    threadId = message.threadId
                    createTemporaryThread(message, message.threadId, conversation)
                }
                val conversation = conversationsDB.getConversationWithThreadId(threadId)
                if (conversation != null) {
                    val nowSeconds = (System.currentTimeMillis() / 1000).toInt()
                    conversationsDB.insertOrUpdate(
                        conversation.copy(
                            date = nowSeconds,
                            snippet = message.body
                        )
                    )
                }
                scheduleMessage(message)
                insertOrUpdateMessage(message)

                runOnUiThread {
                    clearCurrentMessage()
                    hideScheduleSendUi()
                    scheduledMessage = null
                }
            }
        } catch (e: Exception) {
            showErrorToast(
                e.localizedMessage ?: getString(org.fossify.commons.R.string.unknown_error_occurred)
            )
        }
    }

    private fun sendNormalMessage(text: String, subscriptionId: Int) {
        val addresses = participants.getAddresses()
        val attachments = buildMessageAttachments()
        val delaySeconds = config.undoSendDelay
        if (delaySeconds <= 0) {
            sendNow(text, addresses, subscriptionId, attachments)
            clearCurrentMessage()
            return
        }

        // Keep what was typed, to put it back if the user changes their mind
        val typedText = binding.messageHolder.threadTypeMessage.value
        val quote = replyQuote
        val replyTitle = binding.messageHolder.replyTitle.text.toString()
        val selections = getAttachmentSelections().toList()
        clearCurrentMessage()
        undoSendBar.schedule(
            seconds = delaySeconds,
            send = { sendNow(text, addresses, subscriptionId, attachments) },
            undo = {
                binding.messageHolder.threadTypeMessage.setText(typedText)
                binding.messageHolder.threadTypeMessage.setSelection(typedText.length)
                quote?.let { showReplyBar(replyTitle, it) }
                selections.forEach { addAttachment(it.uri, it.mimetype) }
            }
        )
    }

    private fun sendNow(text: String, addresses: List<String>, subscriptionId: Int, attachments: List<Attachment>) {
        try {
            refreshedSinceSent = false
            sendMessageCompat(text, addresses, subscriptionId, attachments)
            showLatestSentMessages(maxOf(1, attachments.size))
        } catch (e: Exception) {
            showErrorToast(e)
        } catch (e: Error) {
            showErrorToast(
                e.localizedMessage ?: getString(org.fossify.commons.R.string.unknown_error_occurred)
            )
        }
    }

    /** Adds the [count] messages just sent to the list, without waiting for the provider refresh. */
    private fun showLatestSentMessages(count: Int) {
        ensureBackgroundThread {
            val existingMessages = messages
            val messages = getMessages(threadId, limit = count)
                .filterNotInByKey(existingMessages) { it.getStableId() }
            for (message in messages) {
                insertOrUpdateMessage(message)
            }
        }
    }

    /** The reaction the user already sent to [message], if any. */
    fun getMyReaction(message: Message) = threadReactions?.myReactionsByMessageKey?.get(message.getProviderKey())

    /** Sends [emoji] as a reaction to [message], or takes back [emoji] when [remove] is true. */
    fun sendReaction(message: Message, emoji: String, remove: Boolean = false) {
        val reactionText = if (remove) {
            buildReactionRemovalText(emoji, message.body)
        } else {
            buildReactionText(emoji, message.body)
        }
        val text = removeDiacriticsIfNeeded(reactionText)
        val subscriptionId = availableSIMCards.getOrNull(currentSIMCardIndex)?.subscriptionId
            ?: SmsManager.getDefaultSmsSubscriptionId()
        try {
            refreshedSinceSent = false
            sendMessageCompat(text, participants.getAddresses(), subscriptionId, emptyList())
            showLatestSentMessages(1)
        } catch (e: Exception) {
            showErrorToast(e)
        }
    }

    /**
     * Offers replies fitting the last received message, then the quick replies, the most used
     * first. The chosen one goes into the input, to send as is or edit.
     */
    private fun showQuickReplies() {
        val anchor = binding.messageHolder.threadQuickReplies
        val lastMessage = messages.lastOrNull()
        val received = lastMessage?.takeIf { it.isReceivedMessage() }?.body
        val contextual = getContextualReplies(received)
        val personal = getQuickRepliesByUse().filterNot { reply ->
            contextual.any { it.equals(reply, ignoreCase = true) }
        }

        PopupMenu(this, anchor).apply {
            if (contextual.isNotEmpty()) {
                menu.add(R.string.suggested_replies).isEnabled = false
                contextual.forEach { reply -> addQuickReplyItem(reply) }
                menu.add(R.string.quick_replies).isEnabled = false
            }
            personal.forEach { reply -> addQuickReplyItem(reply) }
            menu.add(R.string.manage_quick_replies).setOnMenuItemClickListener {
                startActivity(Intent(this@ThreadActivity, ManageQuickRepliesActivity::class.java))
                true
            }
            show()
        }
    }

    private fun PopupMenu.addQuickReplyItem(reply: String) {
        menu.add(reply).setOnMenuItemClickListener {
            recordQuickReplyUse(reply)
            insertQuickReply(reply)
            true
        }
    }

    private fun insertQuickReply(reply: String) {
        binding.messageHolder.threadTypeMessage.apply {
            val current = value
            setText(if (current.isBlank()) reply else "$current $reply")
            setSelection(text?.length ?: 0)
            requestFocus()
        }
    }

    /** Asks when to be reminded of [message], from its long press menu. */
    fun remindLater(message: Message) {
        val sender = if (message.isReceivedMessage()) message.senderName else getString(R.string.me)
        RemindLaterDialog(this) { time ->
            ensureBackgroundThread { addReminder(threadId, sender, message.body, time) }
            showReminderSetToast(time)
        }
    }

    // From the "Remind me later" action of a notification, which then goes away
    private fun askRemindLaterFromNotification() {
        val sender = intent.getStringExtra(REMIND_LATER_SENDER).orEmpty()
        val body = intent.getStringExtra(REMIND_LATER_BODY).orEmpty()
        notificationManager.cancel(threadId.hashCode())
        RemindLaterDialog(this) { time ->
            ensureBackgroundThread { addReminder(threadId, sender, body, time) }
            showReminderSetToast(time)
        }
    }

    private fun showReminderSetToast(time: Long) {
        toast(getString(R.string.reminder_set, time.formatDate(this)))
    }

    /** Starts a reply that quotes [message], after a swipe on it. */
    private fun startReply(message: Message) {
        val sender = if (message.isReceivedMessage()) message.senderName else getString(R.string.me)
        showReplyBar(getString(R.string.replying_to, sender), getReplyExcerpt(message.body))
    }

    private fun showReplyBar(title: String, excerpt: String) {
        replyQuote = excerpt
        binding.messageHolder.apply {
            replyTitle.text = title
            replyTitle.setTextColor(getProperPrimaryColor())
            replyExcerpt.text = excerpt
            replyExcerpt.setTextColor(getProperTextColor())
            replyIcon.applyColorFilter(getProperTextColor())
            cancelReply.applyColorFilter(getProperTextColor())
            cancelReply.setOnClickListener { cancelReply() }
            replyHolder.beVisible()
            threadTypeMessage.requestFocus()
            showKeyboard(threadTypeMessage)
        }
    }

    private fun cancelReply() {
        replyQuote = null
        binding.messageHolder.replyHolder.beGone()
    }

    // SMS can't carry a real reply, so the quoted text goes first, on its own line
    private fun addReplyQuote(text: String): String {
        val quote = replyQuote ?: return text
        return "« $quote »\n$text"
    }

    private fun getReplyExcerpt(body: String): String {
        val oneLine = MessageQuote.withoutQuote(body).replace(Regex("\\s+"), " ").trim()
        return if (oneLine.length > MAX_REPLY_EXCERPT_LENGTH) {
            oneLine.take(MAX_REPLY_EXCERPT_LENGTH).trimEnd() + "…"
        } else {
            oneLine
        }
    }

    private fun clearCurrentMessage() {
        binding.messageHolder.threadTypeMessage.setText("")
        cancelReply()
        getAttachmentsAdapter()?.clear()
        checkSendMessageAvailability()
    }

    private fun insertOrUpdateMessage(message: Message) {
        updateMessagesList { current ->
            val updatedMessages = current.toMutableList()
            val messageIndex = updatedMessages.indexOfFirst { it.id == message.id && it.isMMS == message.isMMS }
            if (messageIndex != -1) {
                updatedMessages[messageIndex] = message
            } else {
                updatedMessages.add(message)
            }
            updatedMessages.toSortedMessages()
        }

        val (version, newItems) = buildThreadItems()
        runOnUiThread {
            if (applyThreadItems(version, newItems)) {
                getOrCreateThreadAdapter().updateMessages(newItems, newItems.lastIndex)
            }
            if (!refreshedSinceSent) {
                refreshMessages()
            }
        }
        messagesDB.insertOrUpdate(message)
        if (shouldUnarchive()) {
            updateConversationArchivedStatus(message.threadId, false)
            refreshConversations()
        }
    }

    // show selected contacts, properly split to new lines when appropriate
    // based on https://stackoverflow.com/a/13505029/1967672
    private fun showSelectedContact(views: ArrayList<View>) {
        binding.selectedContacts.removeAllViews()
        var newLinearLayout = LinearLayout(this)
        newLinearLayout.layoutParams =
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        newLinearLayout.orientation = LinearLayout.HORIZONTAL

        val sideMargin =
            (binding.selectedContacts.layoutParams as RelativeLayout.LayoutParams).leftMargin
        val mediumMargin = resources.getDimension(org.fossify.commons.R.dimen.medium_margin).toInt()
        val parentWidth = realScreenSize.x - sideMargin * 2
        val firstRowWidth =
            parentWidth - resources.getDimension(org.fossify.commons.R.dimen.normal_icon_size)
                .toInt() + sideMargin / 2
        var widthSoFar = 0
        var isFirstRow = true

        for (i in views.indices) {
            val layout = LinearLayout(this)
            layout.orientation = LinearLayout.HORIZONTAL
            layout.gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
            layout.layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            views[i].measure(0, 0)

            var params = LayoutParams(views[i].measuredWidth, LayoutParams.WRAP_CONTENT)
            params.setMargins(0, 0, mediumMargin, 0)
            layout.addView(views[i], params)
            layout.measure(0, 0)
            widthSoFar += views[i].measuredWidth + mediumMargin

            val checkWidth = if (isFirstRow) firstRowWidth else parentWidth
            if (widthSoFar >= checkWidth) {
                isFirstRow = false
                binding.selectedContacts.addView(newLinearLayout)
                newLinearLayout = LinearLayout(this)
                newLinearLayout.layoutParams =
                    LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                newLinearLayout.orientation = LinearLayout.HORIZONTAL
                params = LayoutParams(layout.measuredWidth, layout.measuredHeight)
                params.topMargin = mediumMargin
                newLinearLayout.addView(layout, params)
                widthSoFar = layout.measuredWidth
            } else {
                if (!isFirstRow) {
                    (layout.layoutParams as LayoutParams).topMargin = mediumMargin
                }
                newLinearLayout.addView(layout)
            }
        }
        binding.selectedContacts.addView(newLinearLayout)
    }

    private fun removeSelectedContact(id: Int) {
        participants =
            participants.filter { it.rawId != id }.toMutableList() as ArrayList<SimpleContact>
        showSelectedContacts()
        updateMessageType()
    }

    private fun getPhoneNumbersFromIntent(): ArrayList<String> {
        val numberFromIntent = intent.getStringExtra(THREAD_NUMBER)
        val numbers = ArrayList<String>()

        if (numberFromIntent != null) {
            if (numberFromIntent.startsWith('[') && numberFromIntent.endsWith(']')) {
                val type = object : TypeToken<List<String>>() {}.type
                numbers.addAll(Gson().fromJson(numberFromIntent, type))
            } else {
                numbers.add(numberFromIntent)
            }
        }
        return numbers
    }

    private fun fixParticipantNumbers(
        participants: ArrayList<SimpleContact>,
        properNumbers: ArrayList<String>,
    ): ArrayList<SimpleContact> {
        for (number in properNumbers) {
            for (participant in participants) {
                participant.phoneNumbers = participant.phoneNumbers.map {
                    val numberWithoutPlus = number.replace("+", "")
                    if (numberWithoutPlus == it.normalizedNumber.trim()) {
                        if (participant.name == it.normalizedNumber) {
                            participant.name = number
                        }
                        PhoneNumber(number, 0, "", number)
                    } else {
                        PhoneNumber(it.normalizedNumber, 0, "", it.normalizedNumber)
                    }
                } as ArrayList<PhoneNumber>
            }
        }

        return participants
    }

    fun saveMMS(attachments: List<Attachment>) {
        pendingAttachmentsToSave = attachments
        if (attachments.size == 1) {
            val attachment = attachments.first()
            Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                type = attachment.mimetype
                addCategory(Intent.CATEGORY_OPENABLE)
                putExtra(Intent.EXTRA_TITLE, attachment.uriString.split("/").last())
                launchActivityForResult(
                    intent = this,
                    requestCode = PICK_SAVE_FILE_INTENT,
                    error = org.fossify.commons.R.string.system_service_disabled
                )
            }
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                launchActivityForResult(
                    intent = this,
                    requestCode = PICK_SAVE_DIR_INTENT,
                    error = org.fossify.commons.R.string.system_service_disabled
                )
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.ASYNC)
    fun refreshMessages(@Suppress("unused") event: Events.RefreshMessages) {
        if (isRecycleBin) {
            return
        }

        // EventBus runs async handlers in parallel: refresh one at a time, so that a later refresh
        // (e.g. delivered) always reads the provider after, and is applied after, an earlier one (sent)
        synchronized(refreshLock) {
            refreshLatestMessages()
        }
    }

    private fun refreshLatestMessages() {
        refreshedSinceSent = true
        allMessagesFetched = false

        if (isActivityVisible) {
            notificationManager.cancel(threadId.hashCode())
        }

        val messageSnapshot = messages
        val lastMaxId = messageSnapshot.filterNot { it.isScheduled }.maxByOrNull { it.id }?.id ?: 0L
        val providerParticipantsChanged = reconcileProviderParticipants()
        val newThreadId = getThreadId(participants.getAddresses().toSet())
        val newMessages = getMessages(newThreadId, includeScheduledMessages = false)
        if (shouldMoveToRealThread(messageSnapshot, newThreadId, newMessages)) {
            // update scheduled messages with real thread id
            threadId = newThreadId
            updateScheduledMessagesThreadId(
                messages = messageSnapshot.filter { it.threadId != threadId },
                newThreadId = threadId
            )
        }

        val scheduledMessages = messagesDB.getScheduledThreadMessages(threadId)
            .filterNot { it.isScheduled && it.millis() < System.currentTimeMillis() }
        val latestPage = (newMessages + scheduledMessages).filterNotRecycled()

        // the provider only returns the latest page: merge it so older pages loaded by scrolling up stay
        val updatedMessages = updateMessagesList { current ->
            current.mergeLatestPage(messageSnapshot, latestPage, keepOlderMessages = true)
        }

        updatedMessages.filter { !it.isScheduled && !it.isReceivedMessage() && it.id > lastMaxId }
            .forEach { latestMessage ->
                messagesDB.insertOrIgnore(latestMessage)
            }

        setupAdapter()
        runOnUiThread {
            if (providerParticipantsChanged) {
                setupThreadTitle()
            }
            setupSIMSelector()
        }
    }

    private fun shouldMoveToRealThread(
        messageSnapshot: List<Message>,
        newThreadId: Long,
        newMessages: List<Message>
    ): Boolean {
        if (newMessages.isEmpty() || messageSnapshot.any { !it.isScheduled }) {
            return false
        }

        // the snapshot is empty when the last scheduled message of a temporary thread was just sent
        return messageSnapshot.isNotEmpty() || newThreadId != threadId
    }

    private fun isMmsMessage(text: String): Boolean {
        val isGroupMms = participants.size > 1 && config.sendGroupMessageMMS
        val isLongMmsMessage = isLongMmsMessage(text)
        return getAttachmentSelections().isNotEmpty() || isGroupMms || isLongMmsMessage
    }

    private fun updateMessageType() {
        val text = binding.messageHolder.threadTypeMessage.text.toString()
        // The hint tells whether the message leaves as an SMS or an MMS
        val hintId = if (isMmsMessage(text)) R.string.mms_message_hint else R.string.sms_message_hint
        binding.messageHolder.threadTypeMessage.hint = getString(hintId)
    }

    private fun showScheduledMessageInfo(message: Message) {
        val items = arrayListOf(
            RadioItem(TYPE_EDIT, getString(R.string.update_message)),
            RadioItem(TYPE_SEND, getString(R.string.send_now)),
            RadioItem(TYPE_DELETE, getString(org.fossify.commons.R.string.delete))
        )
        RadioGroupDialog(
            activity = this,
            items = items,
            titleId = R.string.scheduled_message
        ) { any ->
            when (any as Int) {
                TYPE_DELETE -> cancelScheduledMessageAndRefresh(message)
                TYPE_EDIT -> editScheduledMessage(message)
                TYPE_SEND -> sendScheduledMessageNow(message)
            }
        }
    }

    private fun sendScheduledMessageNow(message: Message) {
        updateMessagesList { current -> current.filterNot { message.id == it.id && message.isMMS == it.isMMS } }

        // send the scheduled message as is, without touching the message being composed
        val addresses = participants.getAddresses()
        val attachments = message.attachment?.attachments.orEmpty()
        try {
            refreshedSinceSent = false
            sendMessageCompat(message.body, addresses, message.subscriptionId, attachments)
        } catch (e: Exception) {
            showErrorToast(e)
        } catch (e: Error) {
            showErrorToast(
                e.localizedMessage ?: getString(org.fossify.commons.R.string.unknown_error_occurred)
            )
        }
        cancelScheduledMessageAndRefresh(message)
    }

    private fun extractAttachments(message: Message) {
        val messageAttachment = message.attachment
        if (messageAttachment != null) {
            for (attachment in messageAttachment.attachments) {
                addAttachment(attachment.getUri())
            }
        }
    }

    private fun editScheduledMessage(message: Message) {
        scheduledMessage = message
        clearCurrentMessage()
        binding.messageHolder.threadTypeMessage.setText(message.body)
        extractAttachments(message)
        scheduledDateTime = DateTime(message.millis())
        showScheduleMessageDialog()
    }

    private fun cancelScheduledMessageAndRefresh(message: Message) {
        val messageId = message.id
        messages.firstOrNull { it.id == messageId && it.isMMS == message.isMMS && it.isScheduled }
            ?.attachment?.attachments?.forEach {
                AudioPlayerManager.release(it.getUri())
            }
        ensureBackgroundThread {
            deleteScheduledMessage(messageId, message.isMMS)
            cancelScheduleSendPendingIntent(messageId)
            refreshMessages()
        }
    }

    private fun launchScheduleSendDialog(originalDateTime: DateTime? = null) {
        askForExactAlarmPermissionIfNeeded {
            ScheduleMessageDialog(this, originalDateTime) { newDateTime ->
                if (newDateTime != null) {
                    scheduledDateTime = newDateTime
                    showScheduleMessageDialog()
                }
            }
        }
    }

    private fun setupScheduleSendUi() = binding.messageHolder.apply {
        val textColor = getProperTextColor()
        scheduledMessageHolder.background.applyColorFilter(getProperPrimaryColor().darkenColor())
        scheduledMessageIcon.applyColorFilter(textColor)
        scheduledMessageButton.apply {
            setTextColor(textColor)
            setOnClickListener {
                launchScheduleSendDialog(scheduledDateTime)
            }
        }

        discardScheduledMessage.apply {
            applyColorFilter(textColor)
            setOnClickListener {
                hideScheduleSendUi()
                if (scheduledMessage != null) {
                    cancelScheduledMessageAndRefresh(scheduledMessage!!)
                    scheduledMessage = null
                }
            }
        }
    }

    private fun showScheduleMessageDialog() {
        isScheduledMessage = true
        updateSendButtonDrawable()
        binding.messageHolder.scheduledMessageHolder.beVisible()

        val dateTime = scheduledDateTime
        val millis = dateTime.millis
        binding.messageHolder.scheduledMessageButton.text =
            if (dateTime.yearOfCentury().get() > DateTime.now().yearOfCentury().get()) {
                millis.formatDate(this)
            } else {
                val flags = FORMAT_SHOW_TIME or FORMAT_SHOW_DATE or FORMAT_NO_YEAR
                DateUtils.formatDateTime(this, millis, flags)
            }
    }

    private fun hideScheduleSendUi() {
        isScheduledMessage = false
        binding.messageHolder.scheduledMessageHolder.beGone()
        updateSendButtonDrawable()
    }

    private fun updateSendButtonDrawable() {
        val drawableResId = when {
            isScheduledMessage -> R.drawable.ic_schedule_send_vector
            isSendButtonMic -> org.fossify.commons.R.drawable.ic_microphone_vector
            else -> R.drawable.ic_send_vector
        }
        val primaryColor = getProperPrimaryColor()
        binding.messageHolder.threadSendMessage.apply {
            background = roundedBackground(primaryColor, INPUT_PILL_RADIUS_DP)
            setImageResource(drawableResId)
            applyColorFilter(primaryColor.getContrastColor())
            contentDescription = getString(if (isSendButtonMic) R.string.voice_message else R.string.send_message)
        }
    }

    private fun buildScheduledMessage(text: String, subscriptionId: Int, messageId: Long): Message {
        val threadId = if (messages.isEmpty()) messageId else threadId
        return Message(
            id = messageId,
            body = text,
            type = MESSAGE_TYPE_QUEUED,
            status = STATUS_NONE,
            participants = participants,
            date = (scheduledDateTime.millis / 1000).toInt(),
            read = false,
            threadId = threadId,
            isMMS = isMmsMessage(text),
            attachment = MessageAttachment(messageId, text, buildScheduledAttachments(messageId)),
            senderPhoneNumber = "",
            senderName = "",
            senderPhotoUri = "",
            subscriptionId = subscriptionId,
            isScheduled = true
        )
    }

    private fun buildMessageAttachments(messageId: Long = -1L) = getAttachmentSelections()
        .map { Attachment(null, messageId, it.uri.toString(), it.mimetype, 0, 0, it.filename) }
        .toArrayList()

    /**
     * The read access to a picked or shared file ends with this screen, so the scheduled message
     * keeps its own copy of each attachment to still be able to send it later.
     */
    private fun buildScheduledAttachments(messageId: Long): ArrayList<Attachment> {
        val attachments = buildMessageAttachments(messageId)
        attachments.forEachIndexed { index, attachment ->
            copyScheduledAttachment(attachment, messageId, index)?.let {
                attachment.uriString = it.toString()
            }
        }
        return attachments
    }

    private fun copyScheduledAttachment(attachment: Attachment, messageId: Long, index: Int): Uri? {
        val uri = attachment.getUri()
        if (uri.authority == "$packageName.provider") {
            // already one of our files
            return null
        }

        return try {
            val dir = File(getAttachmentsDir(), "scheduled_$messageId").apply { mkdirs() }
            val name = File(attachment.filename).name.ifBlank { "attachment" }
            val file = File(dir, "${index}_$name")
            val input = contentResolver.openInputStream(uri) ?: return null
            input.use { file.outputStream().use { output -> it.copyTo(output) } }
            getMyFileUri(file)
        } catch (e: Exception) {
            // keep the original uri, it may still be readable when the message is sent
            null
        }
    }

    private fun setupAttachmentPickerView() = binding.messageHolder.attachmentPicker.apply {
        val buttonColors = arrayOf(
            org.fossify.commons.R.color.md_red_500,
            org.fossify.commons.R.color.md_brown_500,
            org.fossify.commons.R.color.md_pink_500,
            org.fossify.commons.R.color.md_purple_500,
            org.fossify.commons.R.color.md_teal_500,
            org.fossify.commons.R.color.md_green_500,
            org.fossify.commons.R.color.md_indigo_500,
            org.fossify.commons.R.color.md_blue_500
        ).map { ResourcesCompat.getColor(resources, it, theme) }
        arrayOf(
            choosePhotoIcon,
            chooseVideoIcon,
            takePhotoIcon,
            recordVideoIcon,
            recordAudioIcon,
            pickFileIcon,
            pickContactIcon,
            scheduleMessageIcon
        ).forEachIndexed { index, icon ->
            val iconColor = buttonColors[index]
            icon.background.applyColorFilter(iconColor)
            icon.applyColorFilter(iconColor.getContrastColor())
        }

        val textColor = getProperTextColor()
        arrayOf(
            choosePhotoText,
            chooseVideoText,
            takePhotoText,
            recordVideoText,
            recordAudioText,
            pickFileText,
            pickContactText,
            scheduleMessageText
        ).forEach { it.setTextColor(textColor) }

        choosePhoto.setOnClickListener {
            launchGetContentIntent(arrayOf("image/*"), PICK_PHOTO_INTENT)
        }
        chooseVideo.setOnClickListener {
            launchGetContentIntent(arrayOf("video/*"), PICK_VIDEO_INTENT)
        }
        takePhoto.setOnClickListener {
            launchCapturePhotoIntent()
        }
        recordVideo.setOnClickListener {
            launchCaptureVideoIntent()
        }
        recordAudio.setOnClickListener {
            recordVoiceMessage()
        }
        pickFile.setOnClickListener {
            launchGetContentIntent(arrayOf("*/*"), PICK_DOCUMENT_INTENT)
        }
        pickContact.setOnClickListener {
            launchPickContactIntent()
        }
        scheduleMessage.setOnClickListener {
            if (isScheduledMessage) {
                launchScheduleSendDialog(scheduledDateTime)
            } else {
                launchScheduleSendDialog()
            }
        }
    }

    private fun showAttachmentPicker() {
        binding.messageHolder.attachmentPickerDivider.showWithAnimation()
        binding.messageHolder.attachmentPickerHolder.showWithAnimation()
        animateAttachmentButton(rotation = -135f)
    }

    private fun maybeSetupRecycleBinView() {
        if (isRecycleBin) {
            binding.messageHolder.root.beGone()
        }
    }

    private fun hideAttachmentPicker() {
        binding.messageHolder.attachmentPickerDivider.beGone()
        binding.messageHolder.attachmentPickerHolder.apply {
            beGone()
            updateLayoutParams<ConstraintLayout.LayoutParams> {
                height = config.keyboardHeight
            }
        }
        animateAttachmentButton(rotation = 0f)
    }

    private fun animateAttachmentButton(rotation: Float) {
        binding.messageHolder.threadAddAttachment.animate()
            .rotation(rotation)
            .setDuration(500L)
            .setInterpolator(OvershootInterpolator())
            .start()
    }

    private fun getBottomBarColor() = if (isDynamicTheme()) {
        resources.getColor(org.fossify.commons.R.color.you_bottom_bar_color)
    } else {
        getBottomNavigationBackgroundColor()
    }

    fun setupMessagingEdgeToEdge() {
        ViewCompat.setOnApplyWindowInsetsListener(
            binding.messageHolder.threadTypeMessage
        ) { view, insets ->
            val type = WindowInsetsCompat.Type.ime()
            val isKeyboardVisible = insets.isVisible(type)
            if (isKeyboardVisible) {
                val keyboardHeight = insets.getInsets(type).bottom
                val bottomBarHeight = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom

                // check keyboard height just to be sure, 150 seems like a good middle ground between ime and navigation bar
                config.keyboardHeight = if (keyboardHeight > 150) {
                    keyboardHeight - bottomBarHeight
                } else {
                    getDefaultKeyboardHeight()
                }
                hideAttachmentPicker()
            } else if (isAttachmentPickerVisible) {
                showAttachmentPicker()
            }

            insets
        }
    }

    companion object {
        private const val TYPE_EDIT = 14
        private const val TYPE_SEND = 15
        private const val TYPE_DELETE = 16
        private const val MIN_DATE_TIME_DIFF_SECS = 300
        private const val INPUT_PILL_RADIUS_DP = 24f
        private const val DISABLED_SEND_ALPHA = 0.4f
        private const val SCROLL_TO_BOTTOM_FAB_LIMIT = 3
        private const val SCROLL_TO_BOTTOM_TOLERANCE = 2
        private const val MAX_REPLY_EXCERPT_LENGTH = 60
        private const val MAX_SCROLL_BADGE_COUNT = 99
        private const val PREFETCH_THRESHOLD = 45
        private const val SEARCH_HIT_OFFSET_RATIO = 4
        private const val MILLIS_PER_SECOND = 1000L
        private const val CAPTURED_IMAGE_URI = "captured_image_uri"
        private const val ATTACHMENT_URIS = "attachment_uris"
    }
}
