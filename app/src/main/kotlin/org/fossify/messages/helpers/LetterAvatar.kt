package org.fossify.messages.helpers

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import org.fossify.commons.extensions.getProperBackgroundColor
import kotlin.math.abs

private const val AVATAR_SIZE_PX = 192
private const val TEXT_RATIO = 0.38f
private const val TWO_LETTERS_RATIO = 0.34f
private const val DARK_LUMINANCE = 0.5

// Soft tones, as background then letter: light themes first, then dark ones
private val LIGHT_TONES = intArrayOf(
    0xFFF4D9C6.toInt(), 0xFF7A3E12.toInt(), 0xFFE6DCFB.toInt(), 0xFF4C1D95.toInt(),
    0xFFCDEDE7.toInt(), 0xFF115E56.toInt(), 0xFFD8E3FB.toInt(), 0xFF1E3A8A.toInt(),
    0xFFF8D7E6.toInt(), 0xFF831843.toInt(), 0xFFDDF2E4.toInt(), 0xFF1F6A3A.toInt(),
    0xFFFBEFD0.toInt(), 0xFF86520A.toInt(), 0xFFE2E6EC.toInt(), 0xFF334155.toInt(),
)
private val DARK_TONES = intArrayOf(
    0xFF5A3A22.toInt(), 0xFFF8DCC8.toInt(), 0xFF3E2F66.toInt(), 0xFFE6DCFB.toInt(),
    0xFF1F4A44.toInt(), 0xFFCDEDE7.toInt(), 0xFF26365F.toInt(), 0xFFD8E3FB.toInt(),
    0xFF5B2740.toInt(), 0xFFF8D7E6.toInt(), 0xFF1F3A29.toInt(), 0xFFDDF2E4.toInt(),
    0xFF433722.toInt(), 0xFFFBEFD0.toInt(), 0xFF363A43.toInt(), 0xFFE2E6EC.toInt(),
)

/**
 * A round avatar with up to two initials on a soft tone picked from the name, so the same contact
 * always gets the same color. Light tones with dark letters in light themes, the reverse in dark.
 */
fun Context.getLetterAvatar(name: String): BitmapDrawable {
    val isDark = ColorUtils.calculateLuminance(getProperBackgroundColor()) < DARK_LUMINANCE
    val tones = if (isDark) DARK_TONES else LIGHT_TONES
    val index = (abs(name.hashCode()) % (tones.size / 2)) * 2
    val initials = getInitials(name)

    val bitmap: Bitmap = createBitmap(AVATAR_SIZE_PX, AVATAR_SIZE_PX)
    val canvas = Canvas(bitmap)
    val half = AVATAR_SIZE_PX / 2f
    canvas.drawCircle(half, half, half, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tones[index] })
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tones[index + 1]
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        textSize = AVATAR_SIZE_PX * if (initials.length > 1) TWO_LETTERS_RATIO else TEXT_RATIO
    }
    val baseline = half - (textPaint.descent() + textPaint.ascent()) / 2
    canvas.drawText(initials, half, baseline, textPaint)
    return bitmap.toDrawable(resources)
}

/** "Awa Kaboré" → "AK", "Maman" → "M", "+226 70…" or "1102" → "#". */
private fun getInitials(name: String): String {
    val words = name.split(' ', '-', '_').filter { it.isNotBlank() }
    val first = words.firstOrNull()?.firstOrNull() ?: return "#"
    if (!first.isLetter()) {
        return "#"
    }
    val second = words.getOrNull(1)?.firstOrNull()?.takeIf { it.isLetter() }
    return listOfNotNull(first, second).joinToString("").uppercase()
}
