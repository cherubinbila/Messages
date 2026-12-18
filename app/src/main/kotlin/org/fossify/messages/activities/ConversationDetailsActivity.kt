package org.fossify.messages.activities

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Bundle
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.commons.extensions.addBlockedNumber
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.launchActivityIntent
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.helpers.KEY_PHONE
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.fossify.commons.models.SimpleContact
import org.fossify.messages.R
import org.fossify.messages.dialogs.ConfirmationDialog
import org.fossify.messages.dialogs.RadioGroupDialog
import org.fossify.messages.dialogs.RenameConversationDialog
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.deleteConversation
import org.fossify.messages.extensions.dialNumber
import org.fossify.messages.extensions.getActiveSims
import org.fossify.messages.extensions.getAddresses
import org.fossify.messages.extensions.getContactFromAddress
import org.fossify.messages.extensions.getThreadParticipants
import org.fossify.messages.extensions.launchViewIntent
import org.fossify.messages.extensions.messagesDB
import org.fossify.messages.extensions.renameConversation
import org.fossify.messages.extensions.startContactDetailsIntent
import org.fossify.messages.helpers.SharedAttachment
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.askMuteConversations
import org.fossify.messages.helpers.getStarredMessages
import org.fossify.messages.helpers.isConversationMuted
import org.fossify.messages.helpers.readConversation
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.helpers.sharedContentOf
import org.fossify.messages.helpers.unmuteConversations
import org.fossify.messages.messaging.isShortCodeWithLetters
import org.fossify.messages.models.Conversation
import org.fossify.messages.models.Message
import org.fossify.messages.ui.details.ConversationDetailsScreen
import org.fossify.messages.ui.details.DetailsActions
import org.fossify.messages.ui.details.DetailsFlags
import org.fossify.messages.ui.details.DetailsHeader
import org.fossify.messages.ui.details.DetailsModel
import org.fossify.messages.ui.setMessagesContent

/**
 * A conversation's details, drawn with Compose (ConversationDetailsScreen): who it is with, quick
 * actions, what was exchanged, the conversation's own settings, and block or delete. Searching
 * or adding people goes back to the conversation, which does it.
 */
@Suppress("TooManyFunctions") // Every action of the details screen
class ConversationDetailsActivity : SimpleActivity(), DetailsActions {
    private var threadId: Long = 0L
    private var conversation: Conversation? = null
    private var participants: List<SimpleContact> = emptyList()
    private var messages: List<Message>? = null
    private var model by mutableStateOf<DetailsModel?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        threadId = intent.getLongExtra(THREAD_ID, 0L)
        load()
    }

    override fun onResume() {
        super.onResume()
        // Favorites or the mute may have changed meanwhile
        if (messages != null) rebuild()
        setMessagesContent { model?.let { ConversationDetailsScreen(it, this) } }
    }

    private fun load() {
        ensureBackgroundThread {
            val stored = conversationsDB.getConversationWithThreadId(threadId)
            val members = if (stored != null && stored.isScheduled) {
                messagesDB.getThreadMessages(stored.threadId).firstOrNull()?.participants ?: arrayListOf()
            } else {
                getThreadParticipants(threadId, null)
            }
            runOnUiThread {
                conversation = stored
                participants = members
                rebuild()
            }
            // The whole conversation takes longer: the rest shows meanwhile
            val read = readConversation(threadId)
            runOnUiThread {
                messages = read
                rebuild()
            }
        }
    }

    private fun rebuild() {
        val read = messages
        val isGroup = participants.size > 1
        val name = conversation?.title?.takeIf { it.isNotEmpty() } ?: participants.firstOrNull()?.name.orEmpty()
        val number = number()
        val subtitle = if (isGroup) {
            resources.getQuantityString(R.plurals.details_participants, participants.size, participants.size)
        } else {
            number?.takeIf { it != name }
        }
        val (simNumber, operator) = simOf(read)
        model = DetailsModel(
            header = DetailsHeader(name, conversation?.photoUri, isGroup, subtitle, simNumber, operator),
            participants = participants,
            shared = read?.let(::sharedContentOf),
            starredCount = getStarredMessages().count { it.threadId == threadId },
            scheduledCount = read?.count { it.isScheduled } ?: 0,
            flags = DetailsFlags(
                canCall = !isGroup && number != null && !isShortCodeWithLetters(number),
                isMuted = isConversationMuted(threadId),
                customNotifications = config.customNotifications.contains(threadId.toString()),
                canBlock = participants.isNotEmpty(),
            ),
        )
    }

    private fun number() = participants.singleOrNull()?.phoneNumbers?.firstOrNull()?.value

    /** The SIM of the latest message and its operator; the number shows only with several SIMs. */
    @SuppressLint("MissingPermission")
    private fun simOf(read: List<Message>?): Pair<Int?, String?> {
        val sims = getActiveSims()
        val lastSubscription = read?.lastOrNull { !it.isScheduled }?.subscriptionId
        val sim = sims.firstOrNull { it.subscriptionId == lastSubscription }
            ?: sims.singleOrNull()
            ?: return null to null
        val operator = (sim.carrierName ?: sim.displayName)?.toString()?.takeIf { it.isNotBlank() }
        val number = if (sims.size > 1) sims.indexOf(sim) + 1 else null
        return number to operator
    }

    override fun onBack() = finish()

    override fun onCall() {
        participants.singleOrNull()?.phoneNumbers?.firstOrNull()?.normalizedNumber?.let { dialNumber(it) }
    }

    override fun onContact() {
        val contact = participants.singleOrNull() ?: return
        val address = contact.phoneNumbers.firstOrNull()?.normalizedNumber ?: return
        getContactFromAddress(address) { found ->
            runOnUiThread {
                if (found != null) {
                    startContactDetailsIntent(found)
                } else {
                    Intent(Intent.ACTION_INSERT_OR_EDIT).apply {
                        type = "vnd.android.cursor.item/contact"
                        putExtra(KEY_PHONE, address)
                        launchActivityIntent(this)
                    }
                }
            }
        }
    }

    override fun onSearch() = backToConversation(ACTION_SEARCH)

    override fun onAddPeople() = backToConversation(ACTION_ADD_PEOPLE)

    override fun onScheduled() = backToConversation(null)

    override fun onMute() {
        if (isConversationMuted(threadId)) {
            unmuteConversations(listOf(threadId))
            rebuild()
        } else {
            askMuteConversations(listOf(threadId)) { rebuild() }
        }
    }

    override fun onRename() {
        // the thread may have no stored conversation, e.g. if it was deleted meanwhile
        val current = conversation ?: return
        RenameConversationDialog(this, current) { title ->
            ensureBackgroundThread {
                val renamed = renameConversation(current, newTitle = title)
                runOnUiThread {
                    conversation = renamed
                    rebuild()
                }
            }
        }
    }

    override fun onCopyNumber() {
        number()?.let(::copyToClipboard)
    }

    override fun onSeeAllMedia() {
        startActivity(Intent(this, ConversationMediaActivity::class.java).putExtra(THREAD_ID, threadId))
    }

    override fun onOpenAttachment(attachment: SharedAttachment) {
        launchViewIntent(android.net.Uri.parse(attachment.uri), attachment.mimetype, attachment.filename)
    }

    override fun onOpenMember(contact: SimpleContact) {
        val address = contact.phoneNumbers.firstOrNull()?.normalizedNumber ?: return
        getContactFromAddress(address) { found ->
            if (found != null) runOnUiThread { startContactDetailsIntent(found) }
        }
    }

    override fun onStarred() {
        startActivity(Intent(this, StarredMessagesActivity::class.java).putExtra(THREAD_ID, threadId))
    }

    override fun onNotifications() {
        val isCustom = config.customNotifications.contains(threadId.toString())
        val items = arrayListOf(
            RadioItem(0, getString(R.string.details_notifications_default)),
            RadioItem(
                1,
                getString(R.string.details_notifications_custom) + " · " +
                    getString(R.string.details_notifications_custom_hint),
            ),
        )
        RadioGroupDialog(this, items, if (isCustom) 1 else 0) { choice ->
            val custom = choice == 1
            if (custom != isCustom) toggleCustomNotifications(custom)
            if (custom) openChannelSettings()
            rebuild()
        }
    }

    override fun onBlock() {
        val numbers = ArrayList(participants).getAddresses()
        val question = getString(org.fossify.commons.R.string.block_confirmation, numbers.joinToString(", "))
        ConfirmationDialog(this, question) {
            ensureBackgroundThread {
                numbers.forEach { addBlockedNumber(it) }
                refreshConversations()
                runOnUiThread { closeConversation() }
            }
        }
    }

    override fun onDelete() {
        ConfirmationDialog(this, getString(R.string.delete_whole_conversation_confirmation)) {
            ensureBackgroundThread {
                deleteConversation(threadId)
                refreshConversations()
                runOnUiThread { closeConversation() }
            }
        }
    }

    /** Back to the conversation, which then does [action]; opened from the list, it opens the conversation. */
    private fun backToConversation(action: String?) {
        if (callingActivity != null) {
            setResult(RESULT_OK, Intent().putExtra(EXTRA_ACTION, action))
        } else {
            startActivity(
                Intent(this, ThreadActivity::class.java)
                    .putExtra(THREAD_ID, threadId)
                    .putExtra(EXTRA_ACTION, action)
            )
        }
        finish()
    }

    /** The conversation is gone or blocked: the conversation screen behind closes too. */
    private fun closeConversation() {
        setResult(RESULT_OK, Intent().putExtra(EXTRA_ACTION, ACTION_CLOSE))
        finish()
    }

    private fun openChannelSettings() {
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, threadId.toString())
            startActivity(this)
        }
    }

    private fun toggleCustomNotifications(enable: Boolean) {
        if (enable) {
            config.addCustomNotificationsByThreadId(threadId)
            createNotificationChannel()
        } else {
            config.removeCustomNotificationsByThreadId(threadId)
            notificationManager.deleteNotificationChannel(threadId.toString())
        }
    }

    private fun createNotificationChannel() {
        val name = conversation?.title
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setLegacyStreamType(AudioManager.STREAM_NOTIFICATION)
            .build()

        NotificationChannel(threadId.toString(), name, NotificationManager.IMPORTANCE_HIGH).apply {
            setBypassDnd(false)
            enableLights(true)
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), audioAttributes)
            enableVibration(true)
            notificationManager.createNotificationChannel(this)
        }
    }

    companion object {
        /** What the conversation does once back from its details. */
        const val EXTRA_ACTION = "details_action"
        const val ACTION_SEARCH = "search"
        const val ACTION_ADD_PEOPLE = "add_people"
        const val ACTION_CLOSE = "close"
    }
}
