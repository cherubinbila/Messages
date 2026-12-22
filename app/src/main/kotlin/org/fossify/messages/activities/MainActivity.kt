package org.fossify.messages.activities

import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.provider.Telephony
import android.text.TextUtils
import androidx.appcompat.content.res.AppCompatResources
import org.fossify.messages.dialogs.PermissionRequiredDialog
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.appLockManager
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.checkAppSideloading
import org.fossify.commons.extensions.checkWhatsNew
import org.fossify.commons.extensions.convertToBitmap
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.extensions.openNotificationSettings
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.LICENSE_EVENT_BUS
import org.fossify.commons.helpers.LICENSE_INDICATOR_FAST_SCROLL
import org.fossify.commons.helpers.LICENSE_SMS_MMS
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.PERMISSION_READ_SMS
import org.fossify.commons.helpers.PERMISSION_SEND_SMS
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.models.FAQItem
import org.fossify.commons.models.Release
import org.fossify.messages.BuildConfig
import org.fossify.messages.R
import org.fossify.messages.extensions.checkAndDeleteOldRecycleBinMessages
import org.fossify.messages.extensions.clearAllMessagesIfNeeded
import org.fossify.messages.extensions.clearExpiredScheduledMessages
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.deleteConversation
import org.fossify.messages.extensions.deleteOldSpamMessages
import org.fossify.messages.extensions.getAllDrafts
import org.fossify.messages.extensions.getConversations
import org.fossify.messages.extensions.getMessages
import org.fossify.messages.extensions.insertOrUpdateConversation
import org.fossify.messages.extensions.launchConversationDetails
import org.fossify.messages.extensions.markThreadMessagesRead
import org.fossify.messages.extensions.markThreadMessagesUnread
import org.fossify.messages.extensions.messagesDB
import org.fossify.messages.extensions.updateConversationArchivedStatus
import org.fossify.messages.helpers.SEARCHED_MESSAGE_ID
import org.fossify.messages.helpers.SWIPE_ACTION_DELETE
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.THREAD_TITLE
import org.fossify.messages.helpers.getMutedThreadIds
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.models.Conversation
import org.fossify.messages.models.Events
import org.fossify.messages.models.Message
import org.fossify.messages.helpers.newestFirst
import org.fossify.messages.helpers.shownAppIconColor
import org.fossify.messages.models.SearchResult
import org.fossify.messages.ui.conversations.ConversationListCallbacks
import org.fossify.messages.ui.conversations.ConversationListScreen
import org.fossify.messages.ui.conversations.ConversationListState
import org.fossify.messages.ui.conversations.ListAction
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.updateSystemBars
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

/**
 * The conversation list, drawn with Compose ([ConversationListScreen]). This activity loads the
 * conversations as before, keeps the screen's [ConversationListState] up to date and carries out
 * what the screen asks.
 */
@Suppress("TooManyFunctions") // loads the list and answers every request of its screen
class MainActivity : SimpleActivity(), ConversationListCallbacks {
    private val MAKE_DEFAULT_APP_REQUEST = 1

    private var lastSearchedText = ""
    private var bus: EventBus? = null
    private val listState = ConversationListState()

    // Swiped conversations whose action waits behind their "Undo" bar, by thread
    private val pendingSwipes = HashMap<Long, Pair<Int, Conversation>>()

    private val actions by lazy {
        ConversationListActions(
            activity = this,
            onDone = {
                listState.selectedIds = emptySet()
                refreshListSettings()
                refreshConversations()
            },
            onRemoved = { removed ->
                listState.hiddenIds += removed
                listState.selectedIds = emptySet()
            },
        )
    }

    @SuppressLint("InlinedApi")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appLaunched(BuildConfig.APPLICATION_ID)
        setMessagesContent(listState::styleVersion) { ConversationListScreen(listState, this) }

        checkAndDeleteOldRecycleBinMessages()
        deleteOldSpamMessages()
        clearAllMessagesIfNeeded {
            loadMessages()
        }

        if (checkAppSideloading()) {
            return
        }
    }

    override fun onResume() {
        super.onResume()
        updateSystemBars()
        listState.styleVersion++
        refreshListSettings()
        loadDrafts()
        checkShortcut()
    }

    override fun onPause() {
        super.onPause()
        // Leaving the screen ends the "Undo" bars: their actions take effect
        if (pendingSwipes.isNotEmpty()) {
            pendingSwipes.values.toList().forEach { (action, conversation) -> commitSwipe(action, conversation) }
            pendingSwipes.clear()
            listState.swipesCommitted++
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bus?.unregister(this)
    }

    override fun onBackPressedCompat(): Boolean {
        return when {
            listState.isSelecting -> {
                listState.selectedIds = emptySet()
                true
            }

            listState.isSearchOpen -> {
                onQueryChange("")
                listState.isSearchOpen = false
                true
            }

            else -> {
                appLockManager.lock()
                false
            }
        }
    }

    /** The parts of the list that follow the settings: menu entries, swipes, pins and mutes. */
    private fun refreshListSettings() {
        listState.showRecycleBin = config.useRecycleBin
        listState.showArchived = config.isArchiveAvailable
        listState.swipeRightAction = config.swipeRightAction
        listState.swipeLeftAction = config.swipeLeftAction
        listState.pinnedIds = config.pinnedConversations.mapNotNull { it.toLongOrNull() }.toSet()
        listState.mutedIds = getMutedThreadIds()
    }

    private fun loadDrafts() {
        ensureBackgroundThread {
            val drafts = getAllDrafts()
            runOnUiThread { listState.drafts = drafts }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (requestCode == MAKE_DEFAULT_APP_REQUEST) {
            if (resultCode == RESULT_OK) {
                askPermissions()
            } else {
                finish()
            }
        }
    }

    private fun loadMessages() {
        if (isQPlus()) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager!!.isRoleAvailable(RoleManager.ROLE_SMS)) {
                if (roleManager.isRoleHeld(RoleManager.ROLE_SMS)) {
                    askPermissions()
                } else {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
                    startActivityForResult(intent, MAKE_DEFAULT_APP_REQUEST)
                }
            } else {
                toast(org.fossify.commons.R.string.unknown_error_occurred)
                finish()
            }
        } else {
            if (Telephony.Sms.getDefaultSmsPackage(this) == packageName) {
                askPermissions()
            } else {
                val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
                intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, packageName)
                startActivityForResult(intent, MAKE_DEFAULT_APP_REQUEST)
            }
        }
    }

    // while SEND_SMS and READ_SMS permissions are mandatory, READ_CONTACTS is optional.
    // If we don't have it, we just won't be able to show the contact name in some cases
    private fun askPermissions() {
        handlePermission(PERMISSION_READ_SMS) {
            if (it) {
                handlePermission(PERMISSION_SEND_SMS) {
                    if (it) {
                        handlePermission(PERMISSION_READ_CONTACTS) {
                            handleNotificationPermission { granted ->
                                if (!granted) {
                                    PermissionRequiredDialog(
                                        activity = this,
                                        textId = org.fossify.commons.R.string.allow_notifications_incoming_messages,
                                        positiveActionCallback = { openNotificationSettings() })
                                }
                            }

                            initMessenger()
                            bus = EventBus.getDefault()
                            try {
                                bus!!.register(this)
                            } catch (_: Exception) {
                            }
                        }
                    } else {
                        finish()
                    }
                }
            } else {
                finish()
            }
        }
    }

    private fun initMessenger() {
        checkWhatsNewDialog()
        getCachedConversations()
    }

    private fun getCachedConversations() {
        ensureBackgroundThread {
            val conversations = try {
                conversationsDB.getNonArchived().toMutableList() as ArrayList<Conversation>
            } catch (_: Exception) {
                ArrayList()
            }

            val archived = try {
                conversationsDB.getAllArchived()
            } catch (_: Exception) {
                listOf()
            }

            runOnUiThread {
                setupConversations(conversations, cached = true)
                getNewConversations(
                    (conversations + archived).toMutableList() as ArrayList<Conversation>
                )
            }
            conversations.forEach {
                clearExpiredScheduledMessages(it.threadId)
            }
        }
    }

    private fun getNewConversations(cachedConversations: ArrayList<Conversation>) {
        val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
        ensureBackgroundThread {
            val privateContacts = MyContactsContentProvider.getSimpleContacts(this, privateCursor)
            val conversations = getConversations(privateContacts = privateContacts)

            conversations.forEach { clonedConversation ->
                val threadIds = cachedConversations.map { it.threadId }
                if (!threadIds.contains(clonedConversation.threadId)) {
                    conversationsDB.insertOrUpdate(clonedConversation)
                    cachedConversations.add(clonedConversation)
                }
            }

            cachedConversations.forEach { cachedConversation ->
                val threadId = cachedConversation.threadId

                val isTemporaryThread = cachedConversation.isScheduled
                val isConversationDeleted = !conversations.map { it.threadId }.contains(threadId)
                if (isConversationDeleted && !isTemporaryThread) {
                    conversationsDB.deleteThreadId(threadId)
                }

                val newConversation =
                    conversations.find { it.phoneNumber == cachedConversation.phoneNumber }
                if (isTemporaryThread && newConversation != null) {
                    // delete the original temporary thread and move any scheduled messages
                    // to the new thread
                    conversationsDB.deleteThreadId(threadId)
                    messagesDB.getScheduledThreadMessages(threadId)
                        .forEach { message ->
                            messagesDB.insertOrUpdate(
                                message.copy(threadId = newConversation.threadId)
                            )
                        }
                    insertOrUpdateConversation(newConversation, cachedConversation)
                }
            }

            cachedConversations.forEach { cachedConv ->
                val conv = conversations.find {
                    it.threadId == cachedConv.threadId && !Conversation.areContentsTheSame(
                        old = cachedConv, new = it
                    )
                }
                if (conv != null) {
                    // FIXME: Scheduled message date is being reset here. Conversations with
                    //  scheduled messages will have their original date.
                    insertOrUpdateConversation(conv)
                }
            }

            val allConversations = conversationsDB.getNonArchived() as ArrayList<Conversation>
            runOnUiThread {
                setupConversations(allConversations)
            }

            if (config.appRunCount == 1) {
                conversations.map { it.threadId }.forEach { threadId ->
                    val messages = getMessages(threadId, includeScheduledMessages = false)
                    messages.chunked(30).forEach { currentMessages ->
                        messagesDB.insertMessages(*currentMessages.toTypedArray())
                    }
                }
            }
        }
    }

    private fun setupConversations(
        conversations: ArrayList<Conversation>,
        cached: Boolean = false,
    ) {
        val pinned = config.pinnedConversations
        val sortedConversations = conversations.sortedWith(
            compareByDescending<Conversation> { pinned.contains(it.threadId.toString()) }.thenByDescending { it.date }
        )

        // On the very first run there is nothing cached yet: keep showing the loading state
        // until the conversations come from the system
        val isFirstLoad = cached && config.appRunCount == 1 && conversations.isEmpty()
        listState.isLoading = isFirstLoad
        listState.hasLoaded = !isFirstLoad
        listState.conversations = sortedConversations
        listState.hiddenIds = pendingSwipes.keys.toSet()
        val shownIds = sortedConversations.map { it.threadId }.toSet()
        listState.selectedIds = listState.selectedIds.intersect(shownIds)
        refreshListSettings()
    }

    override fun onOpen(conversation: Conversation) {
        Intent(this, ThreadActivity::class.java).apply {
            putExtra(THREAD_ID, conversation.threadId)
            putExtra(THREAD_TITLE, conversation.title)
            startActivity(this)
        }
    }

    override fun onNewConversation() {
        hideKeyboard()
        Intent(this, NewConversationActivity::class.java).apply {
            startActivity(this)
        }
    }

    override fun onOpenSearchResult(result: SearchResult) {
        hideKeyboard()
        Intent(this, ThreadActivity::class.java).apply {
            putExtra(THREAD_ID, result.threadId)
            putExtra(THREAD_TITLE, result.title)
            putExtra(SEARCHED_MESSAGE_ID, result.messageId)
            startActivity(this)
        }
    }

    override fun onAction(action: ListAction) {
        val selected = listState.selectedConversations
        val single = selected.singleOrNull()
        when (action) {
            ListAction.RECYCLE_BIN -> launchRecycleBin()
            ListAction.ARCHIVED -> launchArchivedConversations()
            ListAction.SPAM -> launchSpam()
            ListAction.STARRED -> startActivity(Intent(applicationContext, StarredMessagesActivity::class.java))
            ListAction.SETTINGS -> launchSettings()
            ListAction.ABOUT -> launchAbout()
            ListAction.SELECT_ALL -> listState.selectedIds = listState.shownConversations.map { it.threadId }.toSet()
            else -> onSelectionAction(action, selected, single)
        }
    }

    private fun onSelectionAction(action: ListAction, selected: List<Conversation>, single: Conversation?) {
        if (selected.isEmpty()) {
            return
        }
        if (single != null && onSingleAction(action, single)) {
            return
        }
        when (action) {
            ListAction.PIN -> actions.pin(selected, true)
            ListAction.UNPIN -> actions.pin(selected, false)
            ListAction.ARCHIVE -> actions.archive(selected)
            ListAction.DELETE -> actions.delete(selected)
            ListAction.MARK_READ -> actions.markRead(selected, true)
            ListAction.MARK_UNREAD -> actions.markRead(selected, false)
            ListAction.MUTE -> actions.mute(selected, true)
            ListAction.UNMUTE -> actions.mute(selected, false)
            ListAction.BLOCK -> actions.block(selected)
            else -> Unit
        }
    }

    /** The actions on a single conversation; returns false for the others. */
    private fun onSingleAction(action: ListAction, conversation: Conversation): Boolean {
        when (action) {
            ListAction.DIAL -> actions.dial(conversation)
            ListAction.COPY_NUMBER -> actions.copyNumber(conversation)
            ListAction.ADD_TO_CONTACTS -> actions.addToContacts(conversation)
            ListAction.RENAME -> actions.rename(conversation)
            ListAction.DETAILS -> {
                launchConversationDetails(conversation.threadId)
                listState.selectedIds = emptySet()
            }
            else -> return false
        }
        return true
    }

    override fun onSwipe(swipeAction: Int, conversation: Conversation) {
        // A new swipe ends the previous bar: the screen settles it, which carries it out
        pendingSwipes[conversation.threadId] = swipeAction to conversation
        listState.hiddenIds += conversation.threadId
    }

    override fun onSwipeSettled(swipeAction: Int, conversation: Conversation, undone: Boolean) {
        if (pendingSwipes.remove(conversation.threadId) == null) {
            // Already carried out when leaving the screen
            return
        }
        if (undone) {
            listState.hiddenIds -= conversation.threadId
        } else {
            commitSwipe(swipeAction, conversation)
        }
    }

    private fun commitSwipe(swipeAction: Int, conversation: Conversation) {
        ensureBackgroundThread {
            if (swipeAction == SWIPE_ACTION_DELETE) {
                deleteConversation(conversation.threadId)
            } else {
                updateConversationArchivedStatus(conversation.threadId, true)
            }
            notificationManager.cancel(conversation.threadId.hashCode())
            runOnUiThread { refreshConversations() }
        }
    }

    override fun onToggleRead(conversation: Conversation) {
        val isNowRead = !conversation.read
        listState.conversations = listState.conversations.map {
            if (it.threadId == conversation.threadId) {
                it.copy(read = isNowRead, unreadCount = if (isNowRead) 0 else maxOf(it.unreadCount, 1))
            } else {
                it
            }
        }
        ensureBackgroundThread {
            if (isNowRead) {
                markThreadMessagesRead(conversation.threadId)
            } else {
                markThreadMessagesUnread(conversation.threadId)
            }
            runOnUiThread { refreshConversations() }
        }
    }

    override fun onQueryChange(query: String) {
        listState.query = query
        lastSearchedText = query
        if (query.trim().length < 2) {
            listState.searchResults = emptyList()
            return
        }
        ensureBackgroundThread {
            val searchQuery = "%$query%"
            val messages = if (config.useRecycleBin) {
                messagesDB.getNonRecycledMessagesWithText(searchQuery)
            } else {
                messagesDB.getMessagesWithText(searchQuery)
            }
            val conversations = conversationsDB.getConversationsWithText(searchQuery)
            val results = buildSearchResults(messages, conversations)
            runOnUiThread {
                if (query == lastSearchedText) {
                    listState.searchResults = results
                }
            }
        }
    }

    private fun buildSearchResults(messages: List<Message>, conversations: List<Conversation>): List<SearchResult> {
        val results = ArrayList<SearchResult>()
        // The conversations whose name matches come first, then the messages, each newest first
        conversations.newestFirst({ it.date }, { it.threadId }).forEach { conversation ->
            val date = (conversation.date * 1000L).formatDateOrTime(
                context = this,
                hideTimeOnOtherDays = true,
                showCurrentYear = true
            )
            results.add(
                SearchResult(
                    -1, conversation.title, conversation.phoneNumber, date, conversation.threadId, conversation.photoUri
                )
            )
        }

        messages.newestFirst({ it.date }, { it.id }).forEach { message ->
            var recipient = message.senderName
            if (recipient.isEmpty() && message.participants.isNotEmpty()) {
                recipient = TextUtils.join(", ", message.participants.map { it.name })
            }
            val date = (message.date * 1000L).formatDateOrTime(
                context = this,
                hideTimeOnOtherDays = true,
                showCurrentYear = true
            )
            results.add(
                SearchResult(message.id, recipient, message.body, date, message.threadId, message.senderPhotoUri)
            )
        }
        return results
    }

    @SuppressLint("NewApi")
    private fun checkShortcut() {
        val appIconColor = shownAppIconColor()
        if (config.lastHandledShortcutColor != appIconColor) {
            val newConversation = getCreateNewContactShortcut(appIconColor)

            val manager = getSystemService(ShortcutManager::class.java)
            try {
                manager.dynamicShortcuts = listOf(newConversation)
                config.lastHandledShortcutColor = appIconColor
            } catch (_: Exception) {
            }
        }
    }

    @SuppressLint("NewApi")
    private fun getCreateNewContactShortcut(appIconColor: Int): ShortcutInfo {
        val newEvent = getString(R.string.new_conversation)
        val drawable =
            AppCompatResources.getDrawable(this, org.fossify.commons.R.drawable.shortcut_plus)

        (drawable as LayerDrawable).findDrawableByLayerId(
            org.fossify.commons.R.id.shortcut_plus_background
        ).applyColorFilter(appIconColor)

        val bmp = drawable.convertToBitmap()

        val intent = Intent(this, NewConversationActivity::class.java)
        intent.action = Intent.ACTION_VIEW
        return ShortcutInfo.Builder(this, "new_conversation")
            .setShortLabel(newEvent)
            .setLongLabel(newEvent)
            .setIcon(Icon.createWithBitmap(bmp))
            .setIntent(intent)
            .setRank(0)
            .build()
    }

    private fun launchRecycleBin() {
        hideKeyboard()
        startActivity(Intent(applicationContext, RecycleBinConversationsActivity::class.java))
    }

    private fun launchArchivedConversations() {
        hideKeyboard()
        startActivity(Intent(applicationContext, ArchivedConversationsActivity::class.java))
    }

    private fun launchSpam() {
        hideKeyboard()
        startActivity(Intent(applicationContext, SpamActivity::class.java))
    }

    private fun launchSettings() {
        hideKeyboard()
        startActivity(Intent(applicationContext, SettingsHomeActivity::class.java))
    }

    private fun launchAbout() {
        val licenses = LICENSE_EVENT_BUS or LICENSE_SMS_MMS or LICENSE_INDICATOR_FAST_SCROLL

        val faqItems = arrayListOf(
            FAQItem(
                title = R.string.faq_2_title,
                text = R.string.faq_2_text
            ),
            FAQItem(
                title = R.string.faq_3_title,
                text = R.string.faq_3_text
            ),
            FAQItem(
                title = R.string.faq_4_title,
                text = R.string.faq_4_text
            ),
            FAQItem(
                title = org.fossify.commons.R.string.faq_9_title_commons,
                text = org.fossify.commons.R.string.faq_9_text_commons
            )
        )

        if (resources.getBoolean(org.fossify.commons.R.bool.is_google_play_build)) {
            faqItems.add(
                FAQItem(
                    title = org.fossify.commons.R.string.faq_2_title_commons,
                    text = org.fossify.commons.R.string.faq_2_text_commons
                )
            )
            faqItems.add(
                FAQItem(
                    title = org.fossify.commons.R.string.faq_6_title_commons,
                    text = org.fossify.commons.R.string.faq_6_text_commons
                )
            )
        }

        startAboutActivity(
            appNameId = R.string.app_name,
            licenseMask = licenses,
            versionName = BuildConfig.VERSION_NAME,
            faqItems = faqItems,
            showFAQBeforeMail = true
        )
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun refreshConversations(@Suppress("unused") event: Events.RefreshConversations) {
        initMessenger()
    }

    private fun checkWhatsNewDialog() {
        arrayListOf<Release>().apply {
            checkWhatsNew(this, BuildConfig.VERSION_CODE)
        }
    }
}
