package org.fossify.messages.activities

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.fossify.messages.dialogs.RadioGroupDialog
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.dialogs.EditQuickReplyDialog
import org.fossify.messages.extensions.quickReplies
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.SettingItem
import org.fossify.messages.ui.settings.SettingsPageScreen
import org.fossify.messages.ui.settings.SettingsSection

private const val ACTION_UP = 1
private const val ACTION_DOWN = 2
private const val ACTION_DELETE = 3

/**
 * The quick replies, drawn with Compose: a tap edits one, the + adds one, and a long press moves
 * it up or down (the order of the menus) or deletes it.
 */
class ManageQuickRepliesActivity : SimpleActivity() {
    private var replies by mutableStateOf<List<String>>(emptyList())

    override fun onResume() {
        super.onResume()
        replies = quickReplies
        setMessagesContent {
            val rows = replies.mapIndexed { index, reply ->
                SettingItem(id = index, title = reply) { editReply(index) }.apply {
                    onLongClick = { showReplyActions(index) }
                }
            }
            SettingsPageScreen(
                title = getString(R.string.quick_replies),
                sections = if (rows.isEmpty()) emptyList() else listOf(SettingsSection(null, rows, ::moveReply)),
                highlightId = null,
                onBack = ::finish,
                header = {
                    Text(
                        text = getString(R.string.quick_replies_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                },
                actions = {
                    IconButton(onClick = { editReply(null) }) {
                        Icon(Icons.Filled.Add, getString(R.string.add_quick_reply))
                    }
                },
            )
        }
    }

    private fun editReply(position: Int?) {
        val original = position?.let { replies.getOrNull(it) }
        EditQuickReplyDialog(this, original) { reply ->
            val updated = replies.toMutableList()
            when {
                position == null -> reply?.let { updated.add(it) }
                reply == null -> updated.removeAt(position)
                else -> updated[position] = reply
            }
            save(updated)
        }
    }

    private fun showReplyActions(position: Int) {
        val choices = arrayListOf<RadioItem>()
        if (position > 0) choices += RadioItem(ACTION_UP, getString(R.string.move_up))
        if (position < replies.lastIndex) choices += RadioItem(ACTION_DOWN, getString(R.string.move_down))
        choices += RadioItem(ACTION_DELETE, getString(org.fossify.commons.R.string.delete))
        RadioGroupDialog(activity = this, items = choices) { action ->
            val updated = replies.toMutableList()
            when (action as Int) {
                ACTION_UP -> updated.add(position - 1, updated.removeAt(position))
                ACTION_DOWN -> updated.add(position + 1, updated.removeAt(position))
                ACTION_DELETE -> updated.removeAt(position)
            }
            save(updated)
        }
    }

    private fun moveReply(from: Int, to: Int) {
        save(replies.toMutableList().apply { add(to, removeAt(from)) })
    }

    private fun save(updated: List<String>) {
        quickReplies = updated
        replies = quickReplies
    }
}
