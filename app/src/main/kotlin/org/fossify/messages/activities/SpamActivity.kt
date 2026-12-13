package org.fossify.messages.activities

import android.os.Bundle
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.beGoneIf
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.adapters.SpamAdapter
import org.fossify.messages.adapters.SpamListItem
import org.fossify.messages.databinding.ActivitySpamBinding
import org.fossify.messages.extensions.deleteSpamMessage
import org.fossify.messages.extensions.emptySpamFolder
import org.fossify.messages.extensions.getNameFromAddress
import org.fossify.messages.extensions.restoreSpamMessage
import org.fossify.messages.extensions.spamMessagesDB
import org.fossify.messages.models.Events
import org.fossify.messages.models.SpamMessage
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

class SpamActivity : SimpleActivity() {
    private val binding by viewBinding(ActivitySpamBinding::inflate)
    private val spamAdapter by lazy { SpamAdapter(this) { showSpamMessageActions(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupOptionsMenu()

        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.spamList))
        setupMaterialScrollListener(
            scrollingView = binding.spamList,
            topAppBar = binding.spamAppbar
        )

        binding.spamList.adapter = spamAdapter
        EventBus.getDefault().register(this)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.spamAppbar, NavigationIcon.Arrow)
        loadSpamMessages()
    }

    override fun onDestroy() {
        super.onDestroy()
        EventBus.getDefault().unregister(this)
    }

    private fun setupOptionsMenu() {
        binding.spamToolbar.inflateMenu(R.menu.spam_menu)
        binding.spamToolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.empty_spam_folder -> askConfirmEmptySpamFolder()
                else -> return@setOnMenuItemClickListener false
            }
            return@setOnMenuItemClickListener true
        }
    }

    private fun loadSpamMessages() {
        ensureBackgroundThread {
            val messages = runCatching { spamMessagesDB.getAll() }.getOrDefault(emptyList())
            val names = HashMap<String, String>()
            val items = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true).use { cursor ->
                messages.map { message ->
                    val name = names.getOrPut(message.address) { getNameFromAddress(message.address, cursor) }
                    SpamListItem(message, name)
                }
            }

            runOnUiThread {
                showSpamMessages(items)
            }
        }
    }

    private fun showSpamMessages(items: List<SpamListItem>) {
        spamAdapter.updateItems(items)
        binding.spamToolbar.menu.findItem(R.id.empty_spam_folder).isVisible = items.isNotEmpty()
        binding.spamFastscroller.beGoneIf(items.isEmpty())
        binding.spamPlaceholder.beVisibleIf(items.isEmpty())
        binding.spamPlaceholder.setTextColor(getProperTextColor())
    }

    private fun showSpamMessageActions(spamMessage: SpamMessage) {
        val items = arrayListOf(
            RadioItem(ACTION_NOT_SPAM, getString(R.string.not_spam)),
            RadioItem(ACTION_DELETE, getString(org.fossify.commons.R.string.delete))
        )

        RadioGroupDialog(activity = this, items = items) { action ->
            ensureBackgroundThread {
                when (action as Int) {
                    ACTION_NOT_SPAM -> markAsNotSpam(spamMessage)
                    ACTION_DELETE -> spamMessage.id?.let { deleteSpamMessage(it) }
                }
            }
        }
    }

    private fun markAsNotSpam(spamMessage: SpamMessage) {
        if (restoreSpamMessage(spamMessage)) {
            toast(R.string.spam_message_restored)
        } else {
            toast(org.fossify.commons.R.string.unknown_error_occurred)
        }
    }

    private fun askConfirmEmptySpamFolder() {
        ConfirmationDialog(
            activity = this,
            message = "",
            messageId = R.string.empty_spam_folder_confirmation,
            positive = org.fossify.commons.R.string.yes,
            negative = org.fossify.commons.R.string.no
        ) {
            ensureBackgroundThread {
                emptySpamFolder()
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun refreshSpam(@Suppress("unused") event: Events.RefreshSpam) {
        loadSpamMessages()
    }

    companion object {
        private const val ACTION_NOT_SPAM = 1
        private const val ACTION_DELETE = 2
    }
}
