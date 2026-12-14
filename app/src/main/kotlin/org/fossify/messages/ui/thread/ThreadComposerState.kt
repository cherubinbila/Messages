package org.fossify.messages.ui.thread

import android.content.Context
import android.view.LayoutInflater
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.views.MyEditText
import org.fossify.messages.R

/** What the send button shows. */
enum class SendButtonIcon { SEND, MIC, SCHEDULE }

/**
 * What the bottom of a conversation shows: the reply and scheduling bars, the attachments to send,
 * the message being typed with its SIM and character counter, and the send button.
 *
 * The message itself stays an Android text field, [input], so the keyboard features (send on
 * enter, inserted pictures, the draft) keep working as before. The attachments too stay a list,
 * [attachmentsList], filled by AttachmentsAdapter.
 */
class ThreadComposerState(context: Context) {
    val input = LayoutInflater.from(context).inflate(R.layout.layout_thread_message_input, null) as MyEditText
    val attachmentsList = RecyclerView(context).apply {
        layoutManager = LinearLayoutManager(context, RecyclerView.HORIZONTAL, false)
        clipToPadding = false
        overScrollMode = RecyclerView.OVER_SCROLL_NEVER
    }

    var showAttachments by mutableStateOf(false)
    var replyTitle by mutableStateOf<String?>(null)
        private set
    var replyExcerpt by mutableStateOf("")
        private set

    /** When the scheduled message leaves, null when the message is not scheduled. */
    var scheduledText by mutableStateOf<String?>(null)

    /** The number of the SIM the message leaves from, null with a single SIM. */
    var simNumber by mutableStateOf<String?>(null)

    /** The characters typed and left in the current SMS part, null when hidden. */
    var counterText by mutableStateOf<String?>(null)
    var sendIcon by mutableStateOf(SendButtonIcon.SEND)
    var sendEnabled by mutableStateOf(true)
    var isPickerOpen by mutableStateOf(false)
    var styleVersion by mutableIntStateOf(0)
        private set

    fun showReply(title: String, excerpt: String) {
        replyTitle = title
        replyExcerpt = excerpt
    }

    fun hideReply() {
        replyTitle = null
        replyExcerpt = ""
    }

    fun refreshStyle() {
        styleVersion++
    }
}

/** What the bottom of a conversation does when touched. */
class ThreadComposerActions(
    val onAddAttachment: () -> Unit,
    val onQuickReplies: () -> Unit,
    val onSimClick: () -> Unit,
    val onSend: () -> Unit,
    val onSendLongClick: () -> Unit,
    val onCancelReply: () -> Unit,
    /** A touch on the scheduling bar, to change the time, or with [discard] on its cross. */
    val onScheduled: (discard: Boolean) -> Unit,
)
