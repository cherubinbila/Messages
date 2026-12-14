package org.fossify.messages.activities

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.NestedScrollView
import com.google.android.material.appbar.MaterialToolbar
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.messages.R
import org.fossify.messages.helpers.SettingsCategory
import org.fossify.messages.helpers.applySettingText
import org.fossify.messages.helpers.getSurfaceColor
import org.fossify.messages.helpers.styleAsCard

private const val CARD_SIDE_MARGIN_DP = 12f
private const val CARD_TOP_MARGIN_DP = 8f
private const val PREVIEW_PADDING_DP = 14
private const val BUBBLE_RADIUS_DP = 18f
private const val BUBBLE_TAIL_RADIUS_DP = 5f
private const val BUBBLE_PADDING_H_DP = 12
private const val BUBBLE_PADDING_V_DP = 8
private const val PREVIEW_STROKE_DP = 1
private const val HIGHLIGHT_MILLIS = 700L

/**
 * The settings screen opened from a category of the settings home: only the category's rows, as
 * rounded cards, its name as title, the chosen values in the main color, and for "Appearance" a
 * preview of the bubbles. Opened without a category, the screen stays the full list.
 */
fun Activity.applySettingsCategory(holder: LinearLayout, toolbar: MaterialToolbar, scrollView: NestedScrollView) {
    val category = SettingsCategory.fromName(intent.getStringExtra(SettingsCategory.EXTRA_CATEGORY)) ?: return
    toolbar.title = getString(category.titleRes)

    for (index in 0 until holder.childCount) {
        val child = holder.getChildAt(index)
        if (child.id !in category.rows && child.id != R.id.settings_preview) {
            child.visibility = View.GONE
        }
    }
    category.rows.mapNotNull { holder.findViewById<View>(it) }.forEach { row ->
        applySettingText(row)
        colorValues(row)
    }

    if (category == SettingsCategory.APPEARANCE) {
        showBubblePreview(holder)
    }
    styleVisibleRows(holder, category)
    if (holder.getTag(R.id.settings_cards_listener) == null) {
        holder.setTag(R.id.settings_cards_listener, true)
        // Rows appear and disappear with some settings (auto backup): keep the cards' corners right
        holder.viewTreeObserver.addOnGlobalLayoutListener { styleVisibleRows(holder, category) }
    }
    highlightRow(holder, scrollView)
}

private fun Activity.styleVisibleRows(holder: LinearLayout, category: SettingsCategory) {
    val rows = category.rows.mapNotNull { holder.findViewById<View>(it) }.filter { it.visibility == View.VISIBLE }
    val signature = rows.map { it.id }
    if (holder.getTag(R.id.settings_cards_rows) == signature) {
        return
    }
    holder.setTag(R.id.settings_cards_rows, signature)
    styleAsCard(rows, CARD_SIDE_MARGIN_DP, CARD_TOP_MARGIN_DP)
}

/** The value under a setting's name ("5 seconds", "1 MB") takes the main color. */
private fun Activity.colorValues(row: View) {
    val texts = collectTextViews(row)
    val hasLabel = texts.any { it.id != View.NO_ID && resources.getResourceEntryName(it.id).endsWith("_label") }
    if (!hasLabel) {
        return
    }
    texts.filter { it !is CompoundButton && it.id != View.NO_ID }
        .filter { !resources.getResourceEntryName(it.id).endsWith("_label") }
        .forEach { it.setTextColor(getProperPrimaryColor()) }
}

private fun collectTextViews(view: View): List<TextView> = when (view) {
    is TextView -> listOf(view)
    is ViewGroup -> (0 until view.childCount).flatMap { collectTextViews(view.getChildAt(it)) }
    else -> emptyList()
}

/** Two bubbles in the current colors, redrawn each time the screen comes back from the color picker. */
private fun Activity.showBubblePreview(holder: LinearLayout) {
    holder.findViewById<View>(R.id.settings_preview)?.let(holder::removeView)
    val density = resources.displayMetrics.density
    val px = { dp: Int -> (dp * density).toInt() }
    val textColor = getProperTextColor()
    val primary = getProperPrimaryColor()

    fun bubble(textId: Int, color: Int, textColor: Int, isReceived: Boolean) = TextView(this).apply {
        setText(textId)
        setTextColor(textColor)
        setPadding(px(BUBBLE_PADDING_H_DP), px(BUBBLE_PADDING_V_DP), px(BUBBLE_PADDING_H_DP), px(BUBBLE_PADDING_V_DP))
        val big = BUBBLE_RADIUS_DP * density
        val tail = BUBBLE_TAIL_RADIUS_DP * density
        background = GradientDrawable().apply {
            cornerRadii = if (isReceived) {
                floatArrayOf(big, big, big, big, big, big, tail, tail)
            } else {
                floatArrayOf(big, big, big, big, tail, tail, big, big)
            }
            setColor(color)
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = if (isReceived) Gravity.START else Gravity.END
            topMargin = px(BUBBLE_PADDING_V_DP / 2)
        }
    }

    val preview = LinearLayout(this).apply {
        id = R.id.settings_preview
        orientation = LinearLayout.VERTICAL
        setPadding(px(PREVIEW_PADDING_DP), px(PREVIEW_PADDING_DP), px(PREVIEW_PADDING_DP), px(PREVIEW_PADDING_DP))
        background = GradientDrawable().apply {
            cornerRadius = BUBBLE_RADIUS_DP * density
            setColor(getProperBackgroundColor())
            setStroke(px(PREVIEW_STROKE_DP), getSurfaceColor())
        }
        addView(bubble(R.string.preview_received_message, getSurfaceColor(), textColor, true))
        addView(bubble(R.string.preview_sent_message, primary, primary.getContrastColor(), false))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = (CARD_SIDE_MARGIN_DP * density).toInt()
            marginEnd = (CARD_SIDE_MARGIN_DP * density).toInt()
            topMargin = (CARD_TOP_MARGIN_DP * density).toInt()
        }
    }
    holder.addView(preview, 0)
}

/** Opened from a search result: brings the setting into view and flashes it once. */
private fun Activity.highlightRow(holder: LinearLayout, scrollView: NestedScrollView) {
    val rowId = intent.getIntExtra(SettingsCategory.EXTRA_HIGHLIGHT_ROW, View.NO_ID)
    intent.removeExtra(SettingsCategory.EXTRA_HIGHLIGHT_ROW)
    val row = holder.findViewById<View>(rowId) ?: return
    scrollView.post {
        scrollView.smoothScrollTo(0, row.top)
        row.isPressed = true
        row.postDelayed({ row.isPressed = false }, HIGHLIGHT_MILLIS)
    }
}
