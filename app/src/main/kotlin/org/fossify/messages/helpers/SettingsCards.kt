package org.fossify.messages.helpers

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.core.view.updateLayoutParams
import org.fossify.commons.extensions.getProperTextColor

private const val OUTER_RADIUS_DP = 22f
private const val INNER_RADIUS_DP = 4f
private const val ROW_GAP_DP = 2f
private const val RIPPLE_ALPHA = 40

/**
 * Lays [rows] out as one rounded card in the surface color: big corners at its top and bottom,
 * small ones between rows, a thin gap between them, and a touch ripple on each.
 */
fun Context.styleAsCard(rows: List<View>, sideMarginDp: Float = 0f, topMarginDp: Float = 0f) {
    val density = resources.displayMetrics.density
    val outer = OUTER_RADIUS_DP * density
    val inner = INNER_RADIUS_DP * density
    val surface = getSurfaceColor()
    val ripple = ColorStateList.valueOf(ColorUtils.setAlphaComponent(getProperTextColor(), RIPPLE_ALPHA))

    rows.forEachIndexed { index, row ->
        val top = if (index == 0) outer else inner
        val bottom = if (index == rows.lastIndex) outer else inner
        val shape = GradientDrawable().apply {
            cornerRadii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
            setColor(surface)
        }
        row.background = RippleDrawable(ripple, shape, shape)
        row.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginStart = (sideMarginDp * density).toInt()
            marginEnd = (sideMarginDp * density).toInt()
            topMargin = ((if (index == 0) topMarginDp else ROW_GAP_DP) * density).toInt()
        }
    }
}
