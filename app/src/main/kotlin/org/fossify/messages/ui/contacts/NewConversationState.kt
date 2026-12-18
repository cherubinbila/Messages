package org.fossify.messages.ui.contacts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.commons.models.SimpleContact

/** What the new conversation screen shows: what is typed, the matching contacts, the suggestions. */
class NewConversationState {
    var query by mutableStateOf("")
    var contacts by mutableStateOf<List<SimpleContact>>(emptyList())
    var suggestions by mutableStateOf<List<SimpleContact>>(emptyList())
    var hasLoaded by mutableStateOf(false)
    var canReadContacts by mutableStateOf(true)
}

/** What the new conversation screen does when touched. */
interface NewConversationCallbacks {
    fun onBack()
    fun onQueryChange(query: String)
    fun onConfirmNumber()
    fun onContact(contact: SimpleContact)
    fun onAskContactsPermission()
}
