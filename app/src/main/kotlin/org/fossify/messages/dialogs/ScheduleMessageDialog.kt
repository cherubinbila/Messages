package org.fossify.messages.dialogs

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.roundToClosestMultipleOf
import org.fossify.messages.ui.dialogs.DialogButton
import org.fossify.messages.ui.dialogs.showComposeDialog
import org.joda.time.DateTime
import org.joda.time.DateTimeZone

/**
 * Picks when a message is sent. A new one goes through the calendar, then the clock, then a
 * summary; an existing [dateTime] opens on the summary, where a tap on the date or time changes
 * it. [callback] gets the moment once confirmed, always in the future.
 */
class ScheduleMessageDialog(
    private val activity: Activity,
    dateTime: DateTime? = null,
    private val callback: (dateTime: DateTime?) -> Unit,
) {
    private enum class Step { DATE, TIME, SUMMARY }

    private var picked by mutableStateOf(dateTime)
    private var step by mutableStateOf(if (dateTime == null) Step.DATE else Step.SUMMARY)

    // Whether the summary was reached: closing a picker then goes back to it instead of closing all
    private var summarySeen = dateTime != null

    init {
        activity.showComposeDialog { dismiss ->
            val back = { if (summarySeen) step = Step.SUMMARY else dismiss() }
            when (step) {
                Step.DATE -> DateStep(onPick = ::dateSet, onDismiss = back)
                Step.TIME -> TimeStep(onPick = ::timeSet, onDismiss = back)
                Step.SUMMARY -> SummaryStep(
                    onConfirm = {
                        if (isInFuture()) {
                            dismiss()
                            callback(picked)
                        }
                    },
                    onDismiss = dismiss,
                )
            }
        }
    }

    @Composable
    private fun DateStep(onPick: (DateTime) -> Unit, onDismiss: () -> Unit) {
        val initial = picked ?: DateTime.now()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initial.toUtcDay(),
            selectableDates = FutureDates,
        )
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                DialogButton(activity.getString(org.fossify.commons.R.string.ok), {
                    state.selectedDateMillis?.let { onPick(DateTime(it, DateTimeZone.UTC)) }
                })
            },
            dismissButton = { DialogButton(activity.getString(org.fossify.commons.R.string.cancel), onDismiss) },
        ) {
            DatePicker(state = state)
        }
    }

    @Composable
    private fun TimeStep(onPick: (hour: Int, minute: Int) -> Unit, onDismiss: () -> Unit) {
        val state = rememberTimePickerState(
            initialHour = picked?.hourOfDay ?: nextHour(),
            initialMinute = picked?.minuteOfHour ?: nextMinute(),
            is24Hour = activity.config.use24HourFormat,
        )
        BasicAlertDialog(onDismissRequest = onDismiss) {
            Surface(shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = activity.getString(R.string.schedule_message),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                    )
                    TimePicker(state = state)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        DialogButton(activity.getString(org.fossify.commons.R.string.cancel), onDismiss)
                        DialogButton(activity.getString(org.fossify.commons.R.string.ok), {
                            onPick(state.hour, state.minute)
                        })
                    }
                }
            }
        }
    }

    @Composable
    private fun SummaryStep(onConfirm: () -> Unit, onDismiss: () -> Unit) {
        val moment = picked ?: return
        AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = { DialogButton(activity.getString(org.fossify.commons.R.string.ok), onConfirm) },
            dismissButton = { DialogButton(activity.getString(org.fossify.commons.R.string.cancel), onDismiss) },
            title = { Text(activity.getString(R.string.schedule_message)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(activity.getString(R.string.schedule_send_warning), Modifier.padding(bottom = 12.dp))
                    PickedRow(Icons.Outlined.CalendarMonth, moment.toString(activity.config.dateFormat)) {
                        step = Step.DATE
                    }
                    PickedRow(Icons.Outlined.Schedule, moment.toString(activity.getTimeFormat())) {
                        step = Step.TIME
                    }
                }
            },
        )
    }

    @Composable
    private fun PickedRow(icon: ImageVector, text: String, onClick: () -> Unit) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp, horizontal = 4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
        }
    }

    /** The day picked, at the time already chosen or, for a new message, a few minutes past the next hour. */
    private fun dateSet(day: DateTime) {
        val current = picked
        val date = DateTime.now().withDate(day.year, day.monthOfYear, day.dayOfMonth)
        picked = if (current != null) {
            date.withTime(current.hourOfDay, current.minuteOfHour, 0, 0)
        } else {
            date.withTime(nextHour(), nextMinute(), 0, 0)
        }
        step = if (summarySeen) {
            isInFuture()
            Step.SUMMARY
        } else {
            Step.TIME
        }
    }

    private fun timeSet(hour: Int, minute: Int) {
        picked = picked?.withTime(hour, minute, 0, 0)
        if (isInFuture()) {
            summarySeen = true
            step = Step.SUMMARY
        }
    }

    private fun isInFuture(): Boolean {
        return if (picked?.isAfterNow == false) {
            activity.toast(R.string.must_pick_time_in_the_future)
            false
        } else {
            true
        }
    }

    private fun nextHour() = (DateTime.now().hourOfDay + 1).coerceIn(0, LAST_HOUR)

    private fun nextMinute() = (DateTime.now().minuteOfHour + MINUTE_STEP)
        .roundToClosestMultipleOf(MINUTE_STEP)
        .coerceIn(0, LAST_MINUTE)

    /** Today onwards, in the date picker's UTC days. */
    private object FutureDates : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= DateTime.now().toUtcDay()
        override fun isSelectableYear(year: Int) = year >= DateTime.now().year
    }

    companion object {
        private const val LAST_HOUR = 23
        private const val LAST_MINUTE = 59
        private const val MINUTE_STEP = 5

        /** This local day as the date picker counts days: midnight UTC. */
        private fun DateTime.toUtcDay() =
            DateTime(year, monthOfYear, dayOfMonth, 0, 0, DateTimeZone.UTC).millis
    }
}
