package org.fossify.messages.helpers

import android.content.Context
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperTextColor

/** How much of the text color tints the background to make the one surface color of the app. */
private const val SURFACE_TINT = 0.07f

/**
 * The single light surface color laid on the background everywhere: received bubbles, date pills,
 * the message input and search fields, settings cards. Derived from the theme, so it also works in
 * dark themes and with custom colors.
 */
fun Context.getSurfaceColor(): Int {
    return ColorUtils.blendARGB(getProperBackgroundColor(), getProperTextColor(), SURFACE_TINT)
}

/** A plain rounded shape filled with [color]. */
fun Context.roundedBackground(color: Int, radiusDp: Float): GradientDrawable {
    return GradientDrawable().apply {
        cornerRadius = radiusDp * resources.displayMetrics.density
        setColor(color)
    }
}
