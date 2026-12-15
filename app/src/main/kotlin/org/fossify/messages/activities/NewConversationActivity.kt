package org.fossify.messages.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import com.google.gson.Gson
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.maybeShowNumberPickerDialog
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.SimpleContact
import org.fossify.messages.R
import org.fossify.messages.extensions.getSuggestedContacts
import org.fossify.messages.helpers.oncePerPerson
import org.fossify.messages.extensions.getThreadId
import org.fossify.messages.helpers.SmsIntentParser
import org.fossify.messages.helpers.THREAD_ATTACHMENT_URI
import org.fossify.messages.helpers.THREAD_ATTACHMENT_URIS
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.THREAD_NUMBER
import org.fossify.messages.helpers.THREAD_TEXT
import org.fossify.messages.helpers.THREAD_TITLE
import org.fossify.messages.messaging.isShortCodeWithLetters
import org.fossify.messages.ui.contacts.NewConversationCallbacks
import org.fossify.messages.ui.contacts.NewConversationScreen
import org.fossify.messages.ui.contacts.NewConversationState
import org.fossify.messages.ui.setMessagesContent
import java.net.URLDecoder

/**
 * Starting a conversation, drawn with Compose: type a number or a name, pick a suggested person or
 * a contact. Also opened by other apps sharing text, files or an sms: link.
 */
@Suppress("TooManyFunctions") // The screen callbacks, plus loading and opening
class NewConversationActivity : SimpleActivity(), NewConversationCallbacks {
    private var allContacts = ArrayList<SimpleContact>()
    private var privateContacts = ArrayList<SimpleContact>()
    private val state = NewConversationState()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = getString(R.string.new_conversation)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)

        // READ_CONTACTS is not mandatory, but without it no contact can be suggested while typing
        handlePermission(PERMISSION_READ_CONTACTS) {
            if (!isThirdPartyIntent()) {
                fetchContacts()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        state.canReadContacts = hasPermission(PERMISSION_READ_CONTACTS)
        setMessagesContent { NewConversationScreen(state, this) }
    }

    override fun onBack() = finish()

    override fun onQueryChange(query: String) {
        state.query = query
        showContacts()
    }

    override fun onConfirmNumber() {
        val number = state.query.trim()
        if (isShortCodeWithLetters(number)) {
            state.query = ""
            showContacts()
            toast(R.string.invalid_short_code, length = Toast.LENGTH_LONG)
            return
        }
        launchThreadActivity(number, number)
    }

    override fun onContact(contact: SimpleContact) {
        hideKeyboard()
        maybeShowNumberPickerDialog(contact.phoneNumbers) { number ->
            launchThreadActivity(number.normalizedNumber, contact.name)
        }
    }

    override fun onAskContactsPermission() {
        handlePermission(PERMISSION_READ_CONTACTS) {
            state.canReadContacts = it
            if (it) {
                fetchContacts()
            }
        }
    }

    private fun isThirdPartyIntent(): Boolean {
        val result = SmsIntentParser.parse(intent)

        if (result != null && (result.first.isNotEmpty() || result.second.isNotEmpty())) {
            val (body, recipients) = result
            launchThreadActivity(
                phoneNumber = URLDecoder.decode(recipients.replace("+", "%2b").trim()),
                name = "",
                body = body
            )
            finish()
            return true
        }
        return false
    }

    private fun fetchContacts() {
        val privateCursor = getMyContactsCursor(false, true)
        ensureBackgroundThread {
            privateContacts = MyContactsContentProvider.getSimpleContacts(this, privateCursor)
            val suggestions = getSuggestedContacts(privateContacts)
            runOnUiThread { state.suggestions = suggestions.oncePerPerson() }

            SimpleContactsHelper(this).getAvailableContacts(false) {
                val contacts = ArrayList(it)
                if (privateContacts.isNotEmpty()) {
                    contacts.addAll(privateContacts)
                    contacts.sort()
                }
                runOnUiThread {
                    allContacts = contacts
                    state.hasLoaded = true
                    showContacts()
                }
            }
        }
    }

    /** The contacts matching what is typed, by name or number, those starting with it first. */
    private fun showContacts() {
        val search = state.query
        if (search.isEmpty()) {
            state.contacts = allContacts
            return
        }
        val normalized = search.normalizeString()
        state.contacts = allContacts.filter { contact ->
            contact.phoneNumbers.any { it.normalizedNumber.contains(search, true) } ||
                contact.name.contains(search, true) ||
                contact.name.contains(normalized, true) ||
                contact.name.normalizeString().contains(search, true)
        }.sortedBy { !it.name.startsWith(search, true) }
    }

    private fun launchThreadActivity(phoneNumber: String, name: String, body: String = "") {
        hideKeyboard()
        val numbers = phoneNumber.split(";").toSet()
        val number = if (numbers.size == 1) phoneNumber else Gson().toJson(numbers)
        Intent(this, ThreadActivity::class.java).apply {
            putExtra(THREAD_ID, getThreadId(numbers))
            putExtra(THREAD_TITLE, name)
            putExtra(THREAD_TEXT, body.ifEmpty { intent.getStringExtra(Intent.EXTRA_TEXT) })
            putExtra(THREAD_NUMBER, number)

            if (intent.action == Intent.ACTION_SEND && intent.extras?.containsKey(Intent.EXTRA_STREAM) == true) {
                val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                uri?.let { putExtra(THREAD_ATTACHMENT_URI, it.toString()) }
            } else if (intent.action == Intent.ACTION_SEND_MULTIPLE &&
                intent.extras?.containsKey(Intent.EXTRA_STREAM) == true
            ) {
                val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                putExtra(THREAD_ATTACHMENT_URIS, uris)
            }

            startActivity(this)
        }
    }
}
