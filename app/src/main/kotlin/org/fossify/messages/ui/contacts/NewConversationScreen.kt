package org.fossify.messages.ui.contacts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.commons.models.SimpleContact
import org.fossify.messages.R
import org.fossify.messages.ui.Avatar

private const val MIN_NUMBER_LENGTH = 3

/**
 * Starting a conversation: a field for a name or a number, the suggested people as round photos,
 * then the contacts matching what is typed, under their first letter.
 */
@Composable
fun NewConversationScreen(
    state: NewConversationState,
    callbacks: NewConversationCallbacks,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_conversation)) },
                navigationIcon = {
                    IconButton(onClick = callbacks::onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(org.fossify.commons.R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = 16.dp),
        ) {
            item { AddressField(state, callbacks) }
            if (state.suggestions.isNotEmpty() && state.query.isEmpty()) {
                item { Suggestions(state.suggestions, callbacks) }
            }
            if (state.hasLoaded && state.contacts.isEmpty()) {
                item { NoContacts(state, callbacks) }
            }
            var previousLetter: String? = null
            // Keyed by position: the same letter or contact can come twice while searching
            state.contacts.forEachIndexed { index, contact ->
                val letter = contact.name.take(1).uppercase()
                if (letter != previousLetter) {
                    previousLetter = letter
                    item(key = "letter-$index") { LetterHeader(letter) }
                }
                item(key = "contact-$index-${contact.rawId}") {
                    ContactRow(contact) { callbacks.onContact(contact) }
                }
            }
        }
    }
}

@Composable
private fun AddressField(state: NewConversationState, callbacks: NewConversationCallbacks) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val canConfirm = state.query.trim().length >= MIN_NUMBER_LENGTH
    TextField(
        value = state.query,
        onValueChange = callbacks::onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .focusRequester(focusRequester),
        placeholder = { Text(stringResource(R.string.add_contact_or_number)) },
        leadingIcon = { Icon(Icons.Filled.PersonSearch, contentDescription = null) },
        trailingIcon = if (canConfirm) {
            {
                IconButton(onClick = callbacks::onConfirmNumber) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        stringResource(org.fossify.commons.R.string.confirm_selection),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { if (canConfirm) callbacks.onConfirmNumber() }),
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun Suggestions(suggestions: List<SimpleContact>, callbacks: NewConversationCallbacks) {
    Column {
        SectionLabel(stringResource(R.string.suggestions))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(suggestions) { contact ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(72.dp)
                        .clickable { callbacks.onContact(contact) }
                        .padding(vertical = 4.dp),
                ) {
                    Avatar(contact.name, contact.photoUri, isGroup = false, size = 56.dp)
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 22.dp, top = 12.dp, bottom = 8.dp),
    )
}

@Composable
private fun LetterHeader(letter: String) {
    SectionLabel(letter.ifEmpty { "#" })
}

@Composable
private fun ContactRow(contact: SimpleContact, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Avatar(contact.name, contact.photoUri, isGroup = false, size = 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            contact.phoneNumbers.firstOrNull()?.let {
                Text(
                    text = it.value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NoContacts(state: NewConversationState, callbacks: NewConversationCallbacks) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(32.dp),
    ) {
        Text(
            text = stringResource(
                if (state.canReadContacts) {
                    org.fossify.commons.R.string.no_contacts_found
                } else {
                    org.fossify.commons.R.string.no_access_to_contacts
                }
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        if (!state.canReadContacts) {
            Text(
                text = stringResource(org.fossify.commons.R.string.request_the_required_permissions),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clickable(onClick = callbacks::onAskContactsPermission),
            )
        }
    }
}
