package org.fossify.messages.activities

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.views.MySearchMenu
import org.fossify.messages.R
import org.fossify.messages.helpers.getSurfaceColor
import org.fossify.messages.helpers.roundedBackground

private const val PILL_RADIUS_DP = 999f
private const val SEARCH_BAR_HEIGHT_DP = 68
private const val LIST_BOTTOM_ROOM_DP = 88

/**
 * The modern look of the conversation list: a large round search field in the surface color, and
 * a "New message" button with its label, which shrinks to its icon while scrolling down.
 */
fun Activity.styleModernHome(menu: MySearchMenu, fab: ExtendedFloatingActionButton, list: RecyclerView) {
    val density = resources.displayMetrics.density
    menu.binding.searchBarContainer.updateLayoutParams<ViewGroup.LayoutParams> {
        height = (SEARCH_BAR_HEIGHT_DP * density).toInt()
    }
    menu.binding.toolbarContainer.background = roundedBackground(getSurfaceColor(), PILL_RADIUS_DP)
    menu.updateHintText(getString(R.string.search_in_messages))

    val primary = getProperPrimaryColor()
    val onPrimary = primary.getContrastColor()
    fab.backgroundTintList = ColorStateList.valueOf(primary)
    fab.iconTint = ColorStateList.valueOf(onPrimary)
    fab.setTextColor(onPrimary)

    if (fab.getTag(R.id.modern_home_styled) == null) {
        fab.setTag(R.id.modern_home_styled, true)
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0) fab.shrink() else if (dy < 0) fab.extend()
            }
        })

        // Room under the last conversation, so the button never hides it
        val bottomRoom = (LIST_BOTTOM_ROOM_DP * density).toInt()
        list.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
                val position = parent.getChildAdapterPosition(view)
                if (position != RecyclerView.NO_POSITION && position == state.itemCount - 1) {
                    outRect.bottom = bottomRoom
                }
            }
        })

        // Above the navigation bar, as the round button was
        val margin = (fab.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin
        ViewCompat.setOnApplyWindowInsetsListener(fab) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updateLayoutParams<ViewGroup.MarginLayoutParams> { bottomMargin = margin + bars.bottom }
            insets
        }
    }
}
