package org.fossify.messages.ui.thread

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.models.SimpleContact
import org.fossify.messages.R
import org.fossify.messages.ui.Avatar

private const val MIN_QUERY = 2
private const val MAX_SUGGESTIONS = 5
private const val MIN_NUMBER_LENGTH = 3
private const val SUGGESTIONS_MAX_HEIGHT = 168

/** Who takes part in the conversation, and the contacts that can be added, while the panel is open. */
class ManagePeopleState {
    var isOpen by mutableStateOf(false)
    var participants by mutableStateOf<List<SimpleContact>>(emptyList())
    var contacts by mutableStateOf<List<SimpleContact>>(emptyList())
    var query by mutableStateOf("")

    /** The contacts whose name or number holds what was typed, at most a few. */
    fun suggestions(): List<SimpleContact> {
        val typed = query.trim()
        if (typed.length < MIN_QUERY) {
            return emptyList()
        }
        val normalized = typed.normalizeString()
        val taken = participants.map { it.rawId }.toSet()
        return contacts.asSequence()
            .filter { it.rawId !in taken }
            .filter { it.doesContainPhoneNumber(normalized) || it.name.contains(normalized, ignoreCase = true) }
            .take(MAX_SUGGESTIONS)
            .toList()
    }
}

/** What the panel's buttons do. */
class ManagePeopleActions(
    val onAddContact: (SimpleContact) -> Unit,
    val onAddNumber: (String) -> Unit,
    val onRemove: (SimpleContact) -> Unit,
    val onConfirm: () -> Unit,
)

/**
 * The panel over the messages to change who takes part: each person as a chip with a cross (but
 * the first, who stays), a field to find a contact or type a number, the contacts found, and a
 * button that opens the conversation with the new people.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManagePeoplePanel(state: ManagePeopleState, actions: ManagePeopleActions, modifier: Modifier = Modifier) {
    if (!state.isOpen) {
        return
    }
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            // OK stays beside the people, so the keyboard and the suggestions never hide it
            Row(verticalAlignment = Alignment.Top) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    state.participants.forEachIndexed { index, contact ->
                        PersonChip(contact, removable = index > 0) { actions.onRemove(contact) }
                    }
                }
                Button(onClick = actions.onConfirm, modifier = Modifier.padding(start = 8.dp)) {
                    Text(stringResource(org.fossify.commons.R.string.ok))
                }
            }
            NumberField(state, actions)
            Column(Modifier.heightIn(max = SUGGESTIONS_MAX_HEIGHT.dp).verticalScroll(rememberScrollState())) {
                state.suggestions().forEach { contact ->
                    SuggestionRow(contact) {
                        state.query = ""
                        actions.onAddContact(contact)
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonChip(contact: SimpleContact, removable: Boolean, onRemove: () -> Unit) {
    InputChip(
        selected = false,
        onClick = { if (removable) onRemove() },
        label = { Text(contact.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        avatar = { Avatar(contact.name, contact.photoUri, isGroup = false, size = InputChipDefaults.AvatarSize) },
        trailingIcon = if (removable) {
            { Icon(Icons.Filled.Close, stringResource(org.fossify.commons.R.string.remove), Modifier.size(18.dp)) }
        } else {
            null
        },
        shape = RoundedCornerShape(50),
    )
}

@Composable
private fun NumberField(state: ManagePeopleState, actions: ManagePeopleActions) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    OutlinedTextField(
        value = state.query,
        onValueChange = { state.query = it },
        placeholder = { Text(stringResource(R.string.add_contact_or_number)) },
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        trailingIcon = if (state.query.trim().length >= MIN_NUMBER_LENGTH) {
            {
                IconButton(onClick = {
                    val number = state.query.trim()
                    state.query = ""
                    actions.onAddNumber(number)
                }) {
                    Icon(Icons.Filled.Check, stringResource(org.fossify.commons.R.string.confirm_selection))
                }
            }
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).focusRequester(focus),
    )
}

@Composable
private fun SuggestionRow(contact: SimpleContact, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
        Avatar(contact.name, contact.photoUri, isGroup = false, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            contact.phoneNumbers.firstOrNull()?.let {
                Text(
                    text = it.normalizedNumber,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
