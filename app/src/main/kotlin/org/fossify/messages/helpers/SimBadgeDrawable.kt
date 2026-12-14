package org.fossify.messages.helpers

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import androidx.appcompat.content.res.AppCompatResources
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getContrastColor

/**
 * The SIM card drawing with its number inside, as in the message input, to put in a line of text
 * (with an ImageSpan) wherever the SIM is named.
 */
class SimBadgeDrawable(context: Context, private val number: String, color: Int) : Drawable() {

    private val sim = AppCompatResources.getDrawable(context, org.fossify.commons.R.drawable.ic_sim_vector)
        ?.mutate()
        ?.apply { applyColorFilter(color) }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.getContrastColor()
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    override fun draw(canvas: Canvas) {
        val area = bounds
        sim?.bounds = area
        sim?.draw(canvas)
        textPaint.textSize = area.height() * TEXT_RATIO
        val baseline = area.exactCenterY() - (textPaint.descent() + textPaint.ascent()) / 2
        canvas.drawText(number, area.exactCenterX(), baseline, textPaint)
    }

    override fun getIntrinsicWidth() = sim?.intrinsicWidth ?: -1

    override fun getIntrinsicHeight() = sim?.intrinsicHeight ?: -1

    override fun setAlpha(alpha: Int) {
        sim?.alpha = alpha
        textPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        sim?.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    companion object {
        private const val TEXT_RATIO = 0.6f
    }
}
