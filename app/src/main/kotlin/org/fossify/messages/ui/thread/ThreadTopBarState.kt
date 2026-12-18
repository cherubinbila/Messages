package org.fossify.messages.ui.thread

import android.app.Activity
import android.view.Menu
import android.view.View
import android.widget.PopupMenu
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.messages.R

/**
 * What the top of a conversation shows: the contact's photo and name, under it the SIM used (its
 * drawing with the number) and its operator, or the phone number with a single SIM, and the menu.
 *
 * The menu is the one of R.menu.menu_thread: the screen shows or hides its items as before, then
 * calls [menuChanged] so the bar follows.
 */
class ThreadTopBarState(activity: Activity) {
    var title by mutableStateOf("")
    var photoUri by mutableStateOf<String?>(null)
        private set
    var isGroup by mutableStateOf(false)
        private set
    var simNumber by mutableStateOf<Int?>(null)
        private set
    var operator by mutableStateOf<String?>(null)
        private set
    var fallbackSubtitle by mutableStateOf<String?>(null)
        private set
    var menuVersion by mutableIntStateOf(0)
        private set
    var styleVersion by mutableIntStateOf(0)
        private set

    val menu: Menu = PopupMenu(activity, View(activity)).menu.also {
        activity.menuInflater.inflate(R.menu.menu_thread, it)
    }

    fun bindTitle(title: String, photoUri: String?, isGroup: Boolean) {
        this.title = title
        this.photoUri = photoUri
        this.isGroup = isGroup
    }

    /** Shows [simNumber] (its drawing) and [operator]; with no SIM to show, [fallback] alone. */
    fun bindSubtitle(simNumber: Int?, operator: String?, fallback: String?) {
        this.simNumber = simNumber
        this.operator = operator
        fallbackSubtitle = fallback
    }

    fun menuChanged() {
        menuVersion++
    }

    fun refreshStyle() {
        styleVersion++
    }
}
