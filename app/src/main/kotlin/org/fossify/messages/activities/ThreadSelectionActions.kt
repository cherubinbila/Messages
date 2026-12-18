package org.fossify.messages.activities

import android.content.Intent
import android.view.Menu
import org.fossify.messages.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.commons.extensions.shareTextIntent
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.adapters.SelectedMessageActions
import org.fossify.messages.dialogs.DeleteConfirmationDialog
import org.fossify.messages.dialogs.MessageDetailsDialog
import org.fossify.messages.dialogs.SelectTextDialog
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.copyOtpCode
import org.fossify.messages.helpers.OtpCodeDetector
import org.fossify.messages.models.Message
import org.joda.time.DateTime

/**
 * The actions on the messages selected in a conversation, offered in the selection bar (menu
 * cab_thread) with the same confirmations as before the Compose list.
 */
class ThreadSelectionActions(
    private val activity: ThreadActivity,
    private val isRecycleBin: Boolean,
    private val deleteMessages: (messages: List<Message>, toRecycleBin: Boolean, fromRecycleBin: Boolean) -> Unit,
) {
    fun prepare(menu: Menu, selected: List<Message>) {
        val single = selected.singleOrNull()
        val hasText = selected.any { it.body.isNotEmpty() }
        val attachments = selected.flatMap { it.attachment?.attachments.orEmpty() }
        val allHaveAttachments = selected.all { (it.attachment?.attachments?.size ?: 0) > 0 }
        menu.apply {
            findItem(R.id.cab_copy_to_clipboard).isVisible = hasText
            findItem(R.id.cab_copy_code).isVisible = single != null && OtpCodeDetector.findCode(single.body) != null
            findItem(R.id.cab_save_as).isVisible = allHaveAttachments && attachments.isNotEmpty()
            findItem(R.id.cab_share).isVisible = single != null && hasText
            findItem(R.id.cab_forward_message).isVisible = single != null
            findItem(R.id.cab_select_text).isVisible = single != null && hasText
            findItem(R.id.cab_properties).isVisible = single != null
            findItem(R.id.cab_restore).isVisible = isRecycleBin
        }
        SelectedMessageActions.prepare(menu, activity, selected, isRecycleBin)
    }

    /** Runs the action [id]; returns whether the selection should end now. */
    fun perform(id: Int, selected: List<Message>): Boolean {
        if (selected.isEmpty()) {
            return true
        }
        if (SelectedMessageActions.perform(id, activity, selected)) {
            return true
        }
        val single = selected.first()
        when (id) {
            R.id.cab_copy_to_clipboard -> copy(selected)
            R.id.cab_copy_code -> OtpCodeDetector.findCode(single.body)?.let(activity::copyOtpCode)
            R.id.cab_save_as -> activity.saveMMS(selected.flatMap { it.attachment?.attachments.orEmpty() })
            R.id.cab_share -> activity.shareTextIntent(single.body)
            R.id.cab_forward_message -> forward(single)
            R.id.cab_select_text -> if (single.body.isNotBlank()) SelectTextDialog(activity, single.body)
            R.id.cab_properties -> MessageDetailsDialog(activity, single)
            R.id.cab_delete -> {
                askConfirmDelete(selected)
                return false
            }

            R.id.cab_restore -> {
                askConfirmRestore(selected)
                return false
            }

            else -> return false
        }
        // As before, only copying the code ends the selection; the others keep it
        return id == R.id.cab_copy_code
    }

    private fun copy(selected: List<Message>) {
        val text = if (selected.size == 1) {
            selected.first().body
        } else {
            selected.filter { it.body.isNotEmpty() }.joinToString("\n\n") { message ->
                val format = "${activity.config.dateFormat}, ${activity.getTimeFormat()}"
                val dateTime = DateTime(message.millis()).toString(format)
                val sender = if (message.isReceivedMessage()) message.senderName else activity.getString(R.string.me)
                "[$dateTime] $sender: ${message.body}"
            }
        }
        if (text.isNotEmpty()) {
            activity.copyToClipboard(text)
        }
    }

    private fun forward(message: Message) {
        val attachment = message.attachment?.attachments?.firstOrNull()
        Intent(activity, NewConversationActivity::class.java).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, message.body)
            if (attachment != null) {
                putExtra(Intent.EXTRA_STREAM, attachment.getUri())
            }
            activity.startActivity(this)
        }
    }

    private fun countLabel(count: Int): String? {
        // An UnknownFormatConversionException was once reported here: show it rather than crash
        return try {
            activity.resources.getQuantityString(R.plurals.delete_messages, count, count)
        } catch (e: java.util.IllegalFormatException) {
            activity.showErrorToast(e)
            null
        }
    }

    private fun askConfirmDelete(selected: List<Message>) {
        val items = countLabel(selected.size) ?: return
        val toRecycleBinOffered = activity.config.useRecycleBin && !isRecycleBin
        val baseString = if (toRecycleBinOffered) {
            org.fossify.commons.R.string.move_to_recycle_bin_confirmation
        } else {
            org.fossify.commons.R.string.deletion_confirmation
        }
        val question = activity.getString(baseString, items)
        DeleteConfirmationDialog(activity, question, toRecycleBinOffered) { skipRecycleBin ->
            ensureBackgroundThread {
                deleteMessages(selected, !skipRecycleBin && toRecycleBinOffered, false)
            }
        }
    }

    private fun askConfirmRestore(selected: List<Message>) {
        val items = countLabel(selected.size) ?: return
        val question = activity.getString(R.string.restore_confirmation, items)
        ConfirmationDialog(activity, question) {
            ensureBackgroundThread { deleteMessages(selected, false, true) }
        }
    }
}
