package org.fossify.messages.ui.thread

import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.view.ActionMode
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.fossify.messages.R
import org.fossify.messages.activities.ThreadActivity
import org.fossify.messages.activities.ThreadSelectionActions
import org.fossify.messages.helpers.MessageQuote
import org.fossify.messages.helpers.SearchHighlight
import org.fossify.messages.models.Message
import org.fossify.messages.models.ThreadItem
import org.fossify.messages.ui.theme.MessagesTheme

/**
 * Drives the Compose list of a conversation's messages ([ThreadMessageList]) with the calls the
 * conversation screen made to its former RecyclerView adapter: new items, scrolling, the search
 * highlight, and the selection with its action bar.
 */
@Suppress("TooManyFunctions") // stands in for the whole API of the former RecyclerView adapter
class ThreadMessagesController(
    private val activity: ThreadActivity,
    val isRecycleBin: Boolean,
    val onItemClick: (Any) -> Unit,
    val onQuoteClick: (Message, MessageQuote) -> Unit,
    val onReply: (Message) -> Unit,
    deleteMessages: (messages: List<Message>, toRecycleBin: Boolean, fromRecycleBin: Boolean) -> Unit,
) {
    var currentList by mutableStateOf<List<ThreadItem>>(emptyList())
        private set
    val itemCount get() = currentList.size

    var selectedKeys by mutableStateOf<Set<Int>>(emptySet())
        private set

    /** Bumped to draw every item again: colors, text size, stars or the search highlight changed. */
    var styleVersion by mutableIntStateOf(0)
        private set

    val listState = LazyListState()
    val searchHighlight = SearchHighlight()

    private val selectionActions = ThreadSelectionActions(activity, isRecycleBin, deleteMessages)
    private var actionMode: ActionMode? = null

    fun attach(view: ComposeView) {
        view.setContent {
            MessagesTheme(styleVersion) {
                ThreadMessageList(this)
            }
        }
        keepBottomWhenShrinking()
    }

    /**
     * Like the former list stacked from the end: whenever the list changes height (the message
     * bar takes its size, the keyboard or the attachment panel opens), a conversation shown to its
     * end stays on its last message, which never hides behind the message bar.
     */
    private fun keepBottomWhenShrinking() {
        activity.lifecycleScope.launch(AndroidUiDispatcher.Main) {
            var previousHeight = 0
            var wasAtEnd = true
            snapshotFlow { listState.layoutInfo.viewportSize.height to !listState.canScrollForward }
                .distinctUntilChanged()
                .collect { (height, isAtEnd) ->
                    if (height != previousHeight && wasAtEnd && itemCount > 0) {
                        listState.scrollToItem(itemCount - 1)
                    } else {
                        wasAtEnd = isAtEnd
                    }
                    previousHeight = height
                }
        }
    }

    fun updateMessages(newMessages: List<ThreadItem>, scrollPosition: Int = -1, smoothScroll: Boolean = false) {
        val isFirstLoad = currentList.isEmpty()
        currentList = newMessages.toList()
        // Like the former list stacked from the end: a conversation opens on its last message
        val target = if (scrollPosition == -1 && isFirstLoad) newMessages.lastIndex else scrollPosition
        if (target >= 0) {
            scrollToIndex(target, smoothScroll)
        }
        val keys = newMessages.mapNotNullTo(HashSet()) { (it as? Message)?.getSelectionKey() }
        if (selectedKeys.any { it !in keys }) {
            selectedKeys = selectedKeys.intersect(keys)
            updateActionMode()
        }
    }

    /**
     * Scrolls once the list holds [index], with [offsetPx] left above it. Run on Compose's own
     * dispatcher: an animated scroll needs its frame clock, and crashes the app without it.
     */
    fun scrollToIndex(index: Int, smoothScroll: Boolean, offsetPx: Int = 0) {
        activity.lifecycleScope.launch(AndroidUiDispatcher.Main) {
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > index }
            if (smoothScroll) {
                listState.animateScrollToItem(index, -offsetPx)
            } else {
                listState.scrollToItem(index, -offsetPx)
            }
        }
    }

    fun firstVisibleIndex() = listState.firstVisibleItemIndex

    fun lastVisibleIndex() = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1

    fun viewportHeight() = listState.layoutInfo.viewportSize.height

    /** Calls [onScrolled] whenever the list moves, and [onStopped] when it comes to rest. */
    fun onScroll(onScrolled: () -> Unit, onStopped: () -> Unit) {
        activity.lifecycleScope.launch {
            snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                .distinctUntilChanged()
                .collect { onScrolled() }
        }
        activity.lifecycleScope.launch {
            snapshotFlow { listState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { moving -> if (!moving) onStopped() }
        }
    }

    fun setSearchHighlight(normalizedQuery: String, currentHit: Pair<Long, Boolean>?) {
        if (searchHighlight.update(normalizedQuery, currentHit)) {
            styleVersion++
        }
    }

    /** Draws everything again, as the former adapter's notifyItemRangeChanged did. */
    @Suppress("UNUSED_PARAMETER")
    fun notifyItemRangeChanged(start: Int, count: Int) {
        styleVersion++
    }

    fun refreshStyle() {
        styleVersion++
    }

    fun isSelecting() = selectedKeys.isNotEmpty()

    fun isSelected(message: Message) = message.getSelectionKey() in selectedKeys

    fun toggleSelection(message: Message) {
        val key = message.getSelectionKey()
        selectedKeys = if (key in selectedKeys) selectedKeys - key else selectedKeys + key
        updateActionMode()
    }

    fun finishActMode() {
        actionMode?.finish()
    }

    private fun selectedMessages() =
        currentList.filterIsInstance<Message>().filter { it.getSelectionKey() in selectedKeys }

    private fun updateActionMode() {
        if (selectedKeys.isEmpty()) {
            actionMode?.finish()
            return
        }
        val mode = actionMode ?: activity.startSupportActionMode(actionModeCallback).also { actionMode = it }
        mode?.title = selectedKeys.size.toString()
        mode?.invalidate()
    }

    private val actionModeCallback = object : ActionMode.Callback {
        override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
            mode.menuInflater.inflate(R.menu.cab_thread, menu)
            return true
        }

        override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
            selectionActions.prepare(menu, selectedMessages())
            return true
        }

        override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
            if (item.itemId == R.id.cab_select_all) {
                selectedKeys = currentList.filterIsInstance<Message>().mapTo(HashSet()) { it.getSelectionKey() }
                updateActionMode()
            } else if (selectionActions.perform(item.itemId, selectedMessages())) {
                mode.finish()
            }
            return true
        }

        override fun onDestroyActionMode(mode: ActionMode) {
            actionMode = null
            selectedKeys = emptySet()
        }
    }
}
