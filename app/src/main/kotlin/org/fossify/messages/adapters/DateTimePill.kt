package org.fossify.messages.adapters

import android.content.Context
import android.util.TypedValue
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.formatTime
import org.fossify.commons.extensions.getContrastColor
import org.fossify.messages.databinding.ItemThreadDateTimeBinding
import org.fossify.messages.helpers.formatRelativeDay
import org.fossify.messages.helpers.roundedBackground
import org.fossify.messages.models.ThreadItem.ThreadDateTime

private const val PILL_RADIUS_DP = 999f
private const val PILL_TEXT_SCALE = 0.72f

/**
 * The day and time above a run of messages, in a pill: "Aujourd'hui · 09:12", "Hier · 21:40",
 * "lun. · 18:05", then the date. The time follows the app's time format.
 */
fun ItemThreadDateTimeBinding.bindDateTimePill(
    context: Context,
    dateTime: ThreadDateTime,
    textColor: Int,
    surfaceColor: Int,
    fontSize: Float,
    showSim: Boolean,
) {
    val millis = dateTime.date * 1000L
    threadDateTimePill.background = context.roundedBackground(surfaceColor, PILL_RADIUS_DP)
    threadDateTime.apply {
        text = "${millis.formatRelativeDay(context)} · ${millis.formatTime(context)}"
        setTextSize(TypedValue.COMPLEX_UNIT_PX, fontSize * PILL_TEXT_SCALE)
        setTextColor(textColor)
    }

    threadSimHolder.beVisibleIf(showSim)
    if (showSim) {
        threadSimNumber.text = dateTime.simID
        threadSimNumber.setTextColor(textColor.getContrastColor())
        threadSimIcon.applyColorFilter(textColor)
    }
}
