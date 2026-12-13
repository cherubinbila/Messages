package org.fossify.messages.activities

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.getTextSize
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.messages.R
import org.fossify.messages.databinding.ActivityManageQuickRepliesBinding
import org.fossify.messages.databinding.ItemQuickReplyBinding
import org.fossify.messages.dialogs.EditQuickReplyDialog
import org.fossify.messages.extensions.quickReplies
import java.util.Collections

/** Adds, edits, reorders (by dragging) and deletes the quick replies. */
class ManageQuickRepliesActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityManageQuickRepliesBinding::inflate)
    private val replies = ArrayList<String>()
    private val adapter = QuickRepliesAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.quickRepliesList))
        setupMaterialScrollListener(binding.quickRepliesList, binding.quickRepliesAppbar)

        replies.addAll(quickReplies)
        binding.quickRepliesList.adapter = adapter
        ItemTouchHelper(ReorderCallback()).attachToRecyclerView(binding.quickRepliesList)
        binding.quickRepliesToolbar.setOnMenuItemClickListener { menuItem ->
            if (menuItem.itemId == R.id.add_quick_reply) {
                editReply(null)
                true
            } else {
                false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.quickRepliesAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.quickRepliesWrapper)
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun editReply(position: Int?) {
        val original = position?.let { replies.getOrNull(it) }
        EditQuickReplyDialog(this, original) { reply ->
            when {
                position == null -> reply?.let { replies.add(it) }
                reply == null -> replies.removeAt(position)
                else -> replies[position] = reply
            }
            save()
            adapter.notifyDataSetChanged()
        }
    }

    private fun save() {
        quickReplies = replies
        replies.clear()
        replies.addAll(quickReplies)
    }

    private inner class QuickRepliesAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val itemBinding = ItemQuickReplyBinding.inflate(layoutInflater, parent, false)
            return object : RecyclerView.ViewHolder(itemBinding.root) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            ItemQuickReplyBinding.bind(holder.itemView).quickReplyText.apply {
                text = replies[position]
                setTextColor(getProperTextColor())
                setTextSize(TypedValue.COMPLEX_UNIT_PX, getTextSize())
                setOnClickListener { editReply(holder.bindingAdapterPosition) }
            }
        }

        override fun getItemCount() = replies.size
    }

    // A long press then a drag changes the order, which is the order in the menus
    private inner class ReorderCallback : ItemTouchHelper.SimpleCallback(
        ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0
    ) {
        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder,
        ): Boolean {
            val from = viewHolder.bindingAdapterPosition
            val to = target.bindingAdapterPosition
            Collections.swap(replies, from, to)
            adapter.notifyItemMoved(from, to)
            return true
        }

        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)
            save()
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit
    }
}
