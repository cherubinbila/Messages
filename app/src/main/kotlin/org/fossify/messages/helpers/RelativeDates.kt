package org.fossify.messages.helpers

import android.content.Context
import android.text.format.DateUtils
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.formatTime
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val DAYS_SHOWN_AS_WEEKDAY = 6

/** "Aujourd'hui", "Hier", "lun." for the past week, then the date. */
fun Long.formatRelativeDay(context: Context): String {
    val days = daysAgo(this)
    return when {
        days == 0 -> context.getString(org.fossify.commons.R.string.today)
        days == 1 -> context.getString(org.fossify.commons.R.string.yesterday)
        days in 2..DAYS_SHOWN_AS_WEEKDAY -> SimpleDateFormat("EEE", Locale.getDefault()).format(this)
        else -> formatDateOrTime(context, hideTimeOnOtherDays = true, showCurrentYear = false)
    }
}

/** The date of a conversation in the list: the time today, then as [formatRelativeDay]. */
fun Long.formatConversationDate(context: Context): String {
    return if (daysAgo(this) == 0) formatTime(context) else formatRelativeDay(context)
}

/** Whole calendar days between [millis] and today: 0 today, 1 yesterday. */
private fun daysAgo(millis: Long): Int {
    fun startOfDay(time: Long) = Calendar.getInstance().apply {
        timeInMillis = time
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    // Rounded, as a day across a daylight saving change lasts 23 or 25 hours
    val difference = startOfDay(System.currentTimeMillis()) - startOfDay(millis)
    return Math.round(difference.toDouble() / DateUtils.DAY_IN_MILLIS).toInt()
}
