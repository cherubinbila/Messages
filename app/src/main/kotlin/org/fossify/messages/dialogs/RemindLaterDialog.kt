package org.fossify.messages.dialogs

import android.app.Activity
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.joda.time.DateTime

/** Asks when to be reminded of a message; [callback] gets the time in milliseconds. */
class RemindLaterDialog(
    activity: Activity,
    onCancel: () -> Unit = {},
    callback: (time: Long) -> Unit,
) {
    companion object {
        private const val EVENING_HOUR = 19
        private const val LATEST_HOUR_FOR_EVENING = 18
        private const val MORNING_HOUR = 9
        private const val SOON_HOURS = 1
        private const val LATER_HOURS = 3
    }

    init {
        val now = DateTime.now()
        val timeFormat = activity.getTimeFormat()
        val choices = buildList {
            add(activity.getString(R.string.remind_in_one_hour) to now.plusHours(SOON_HOURS))
            add(activity.getString(R.string.remind_in_three_hours) to now.plusHours(LATER_HOURS))
            if (now.hourOfDay < LATEST_HOUR_FOR_EVENING) {
                val evening = now.withTime(EVENING_HOUR, 0, 0, 0)
                add(activity.getString(R.string.remind_this_evening, evening.toString(timeFormat)) to evening)
            }
            val morning = now.plusDays(1).withTime(MORNING_HOUR, 0, 0, 0)
            add(activity.getString(R.string.remind_tomorrow_morning, morning.toString(timeFormat)) to morning)
        }

        val items = choices.mapIndexedTo(ArrayList()) { index, (label, _) -> RadioItem(index, label) }
        RadioGroupDialog(activity, items, titleId = R.string.remind_me_later, cancelCallback = onCancel) {
            callback(choices[it as Int].second.millis)
        }
    }
}
