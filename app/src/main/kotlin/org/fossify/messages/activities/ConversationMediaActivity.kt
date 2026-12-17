package org.fossify.messages.activities

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import org.fossify.commons.extensions.launchActivityIntent
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.extensions.isVCardMimeType
import org.fossify.messages.extensions.launchViewIntent
import org.fossify.messages.helpers.EXTRA_VCARD_URI
import org.fossify.messages.helpers.SharedAttachment
import org.fossify.messages.helpers.SharedContent
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.readConversation
import org.fossify.messages.helpers.sharedContentOf
import org.fossify.messages.ui.details.ConversationMediaScreen
import org.fossify.messages.ui.details.MediaActions
import org.fossify.messages.ui.setMessagesContent

/** Everything exchanged in a conversation, from its details' "See all". */
class ConversationMediaActivity : SimpleActivity() {
    private var content by mutableStateOf<SharedContent?>(null)

    private val actions = MediaActions(onBack = ::finish, onOpen = ::open, onOpenLink = ::openLink)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val threadId = intent.getLongExtra(THREAD_ID, 0L)
        ensureBackgroundThread {
            val read = sharedContentOf(readConversation(threadId))
            runOnUiThread { content = read }
        }
    }

    override fun onResume() {
        super.onResume()
        setMessagesContent { ConversationMediaScreen(content, actions) }
    }

    private fun open(item: SharedAttachment) {
        if (item.mimetype.isVCardMimeType()) {
            startActivity(Intent(this, VCardViewerActivity::class.java).putExtra(EXTRA_VCARD_URI, item.uri.toUri()))
        } else {
            launchViewIntent(item.uri.toUri(), item.mimetype, item.filename)
        }
    }

    private fun openLink(link: String) {
        val address = if (link.startsWith("http", ignoreCase = true)) link else "https://$link"
        launchActivityIntent(Intent(Intent.ACTION_VIEW, address.toUri()))
    }
}
