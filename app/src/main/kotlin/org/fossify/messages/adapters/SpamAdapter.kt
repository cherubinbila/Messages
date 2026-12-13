package org.fossify.messages.adapters

import android.annotation.SuppressLint
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.messages.R
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.databinding.ItemSpamMessageBinding
import org.fossify.messages.extensions.config
import org.fossify.messages.models.SpamMessage
import org.joda.time.DateTime

data class SpamListItem(val message: SpamMessage, val senderName: String)

class SpamAdapter(
    private val activity: SimpleActivity,
    private val itemClick: (SpamMessage) -> Unit
) : RecyclerView.Adapter<SpamAdapter.ViewHolder>() {

    private var items: List<SpamListItem> = emptyList()

    @SuppressLint("NotifyDataSetChanged")
    fun updateItems(newItems: List<SpamListItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSpamMessageBinding.inflate(activity.layoutInflater, parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class ViewHolder(private val binding: ItemSpamMessageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: SpamListItem) {
            bindTexts(item)
            binding.root.setOnClickListener { itemClick(item.message) }
        }

        private fun bindTexts(item: SpamListItem) = binding.apply {
            val message = item.message
            val dateTimeFormat = "${activity.config.dateFormat} ${activity.getTimeFormat()}"
            spamMessageSender.text = item.senderName
            spamMessageDate.text = DateTime(message.date).toString(dateTimeFormat)
            spamMessageBody.text = message.body
            spamMessageReason.text = activity.getString(getReasonTextId(message.reason))

            val textColor = activity.getProperTextColor()
            arrayOf(spamMessageSender, spamMessageDate, spamMessageBody, spamMessageReason).forEach {
                it.setTextColor(textColor)
            }
        }
    }

    private fun getReasonTextId(reason: Int) = when (reason) {
        SpamMessage.REASON_BLOCKED_KEYWORD -> R.string.spam_reason_blocked_keyword
        SpamMessage.REASON_BLOCKED_NUMBER -> R.string.spam_reason_blocked_number
        else -> R.string.spam_reason_unknown_number
    }
}
