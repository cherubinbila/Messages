package org.fossify.messages.activities

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Bundle
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.SimpleContact
import org.fossify.messages.R
import org.fossify.messages.dialogs.RenameConversationDialog
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.getContactFromAddress
import org.fossify.messages.extensions.getThreadParticipants
import org.fossify.messages.extensions.messagesDB
import org.fossify.messages.extensions.renameConversation
import org.fossify.messages.extensions.startContactDetailsIntent
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.models.Conversation
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.ProfileHeader
import org.fossify.messages.ui.settings.SettingAvatar
import org.fossify.messages.ui.settings.SettingItem
import org.fossify.messages.ui.settings.SettingsPageScreen
import org.fossify.messages.ui.settings.SettingsSection

private const val ROW_NOTIFICATIONS = 1
private const val ROW_CUSTOMIZE = 2

/**
 * A conversation's details, drawn with Compose: its photo and name, which a tap renames, its own
 * notifications, and its members, each opening their contact.
 */
class ConversationDetailsActivity : SimpleActivity() {
    private var threadId: Long = 0L
    private var conversation: Conversation? = null
    private var participants: List<SimpleContact> = emptyList()
    private var version by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        threadId = intent.getLongExtra(THREAD_ID, 0L)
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
                version++
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setMessagesContent { Page() }
    }

    @Composable
    private fun Page() {
        val shown = version
        val sections = remember(shown) { buildSections() }
        val name = conversation?.title.orEmpty()
        val number = participants.singleOrNull()?.phoneNumbers?.firstOrNull()?.value?.takeIf { it != name }
        SettingsPageScreen(
            title = getString(R.string.conversation_details),
            sections = sections,
            highlightId = null,
            onBack = ::finish,
            header = {
                ProfileHeader(
                    name = name,
                    photoUri = conversation?.photoUri,
                    isGroup = participants.size > 1,
                    subtitle = number,
                    editLabel = getString(R.string.rename_conversation),
                    onEditName = if (conversation != null) ::rename else null,
                )
            },
        )
    }

    private fun buildSections(): List<SettingsSection> {
        val isCustom = config.customNotifications.contains(threadId.toString())
        val notifications = listOfNotNull(
            SettingItem(ROW_NOTIFICATIONS, getString(R.string.enable_custom_notifications), checked = isCustom) {
                toggleCustomNotifications(!isCustom)
            },
            if (isCustom) {
                SettingItem(ROW_CUSTOMIZE, getString(org.fossify.commons.R.string.customize_notifications)) {
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        putExtra(Settings.EXTRA_CHANNEL_ID, threadId.toString())
                        startActivity(this)
                    }
                }
            } else {
                null
            },
        )
        val members = participants.mapIndexed { index, contact ->
            SettingItem(
                id = index,
                title = contact.name,
                hint = contact.phoneNumbers.firstOrNull()?.value?.takeIf { it != contact.name },
                avatar = SettingAvatar(contact.name, contact.photoUri),
            ) { openContact(contact) }
        }
        return listOf(
            SettingsSection(getString(org.fossify.commons.R.string.notifications), notifications),
            SettingsSection(getString(R.string.members), members),
        ).filter { it.entries.isNotEmpty() }
    }

    private fun rename() {
        // the thread may have no stored conversation, e.g. if it was deleted meanwhile
        val current = conversation ?: return
        RenameConversationDialog(this, current) { title ->
            ensureBackgroundThread {
                val renamed = renameConversation(current, newTitle = title)
                runOnUiThread {
                    conversation = renamed
                    version++
                }
            }
        }
    }

    private fun openContact(contact: SimpleContact) {
        val address = contact.phoneNumbers.firstOrNull()?.normalizedNumber ?: return
        getContactFromAddress(address) { found ->
            if (found != null) {
                startContactDetailsIntent(found)
            }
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
        version++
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
}
