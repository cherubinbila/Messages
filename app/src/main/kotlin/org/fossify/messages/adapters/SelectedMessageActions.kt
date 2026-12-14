package org.fossify.messages.adapters

import android.app.Activity
import android.view.Menu
import org.fossify.messages.R
import org.fossify.messages.activities.ThreadActivity
import org.fossify.messages.dialogs.ReactionPickerDialog
import org.fossify.messages.helpers.isMessageStarred
import org.fossify.messages.models.Message

/** The actions on selected messages that go through the conversation: remind, react, star. */
internal object SelectedMessageActions {
    fun prepare(menu: Menu, activity: Activity, selected: List<Message>, isRecycleBin: Boolean) {
        val canAct = selected.isNotEmpty() && !isRecycleBin && selected.none { it.isScheduled }
        val single = selected.singleOrNull()?.takeIf { canAct && it.body.isNotEmpty() }
        val addsStar = selected.any { !activity.isMessageStarred(it) }
        menu.findItem(R.id.cab_remind_later).isVisible = single != null
        menu.findItem(R.id.cab_react).isVisible = single != null
        menu.findItem(R.id.cab_star).isVisible = canAct && addsStar
        menu.findItem(R.id.cab_unstar).isVisible = canAct && !addsStar
    }

    /** Runs the action [id] on [selected]; returns false when [id] is not one of these actions. */
    fun perform(id: Int, activity: ThreadActivity, selected: List<Message>): Boolean {
        when (id) {
            R.id.cab_remind_later -> selected.singleOrNull()?.let { activity.remindLater(it) }
            R.id.cab_react -> selected.singleOrNull()?.let { message ->
                ReactionPickerDialog(activity, activity.getMyReaction(message)) { emoji, remove ->
                    activity.sendReaction(message, emoji, remove)
                }
            }

            R.id.cab_star -> activity.setMessagesStarred(selected, true)
            R.id.cab_unstar -> activity.setMessagesStarred(selected, false)
            else -> return false
        }
        return true
    }
}
