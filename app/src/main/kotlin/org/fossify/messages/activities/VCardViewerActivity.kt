package org.fossify.messages.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ezvcard.property.Email
import ezvcard.property.Telephone
import org.fossify.commons.extensions.normalizePhoneNumber
import org.fossify.commons.extensions.sendEmailIntent
import org.fossify.messages.R
import org.fossify.messages.extensions.dialNumber
import org.fossify.messages.helpers.EXTRA_VCARD_URI
import org.fossify.messages.helpers.parseVCardFromUri
import org.fossify.messages.models.VCardPropertyWrapper
import org.fossify.messages.models.VCardWrapper
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.SettingAvatar
import org.fossify.messages.ui.settings.SettingItem
import org.fossify.messages.ui.settings.SettingsPageScreen
import org.fossify.messages.ui.settings.SettingsSection

/**
 * A contact card received in a message, drawn with Compose: each contact with its numbers and
 * addresses and its photo, a tap calling or writing; the + adds it to the contacts.
 */
class VCardViewerActivity : SimpleActivity() {
    private var vCardUri: Uri? = null
    private var cards by mutableStateOf<List<VCardWrapper>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vCardUri = intent.getParcelableExtra(EXTRA_VCARD_URI) as? Uri
        vCardUri?.let { uri ->
            parseVCardFromUri(this, uri) { vCards ->
                val wrapped = vCards.map { VCardWrapper.from(this, it) }
                runOnUiThread { cards = wrapped }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setMessagesContent {
            SettingsPageScreen(
                title = getString(org.fossify.commons.R.string.contact_details),
                sections = cards.mapIndexed(::buildSection),
                highlightId = null,
                onBack = ::finish,
                actions = {
                    if (vCardUri != null) {
                        IconButton(onClick = ::addContact) {
                            Icon(Icons.Outlined.PersonAdd, getString(org.fossify.commons.R.string.add_contact))
                        }
                    }
                },
            )
        }
    }

    private fun buildSection(index: Int, card: VCardWrapper): SettingsSection {
        val name = card.fullName.orEmpty()
        val photo = card.vCard.photos.firstOrNull()
        val nameRow = SettingItem(
            id = index * ROWS_PER_CARD,
            title = name,
            // Only the photo inside the card, never a link from it: loading one would tell its sender
            avatar = SettingAvatar(name, null, photo?.data),
            onClick = {},
        )
        val properties = card.properties.mapIndexed { position, property ->
            SettingItem(
                id = index * ROWS_PER_CARD + position + 1,
                title = property.value,
                hint = property.type.takeIf { it.isNotEmpty() },
            ) { handleClick(property) }
        }
        return SettingsSection(null, listOf(nameRow) + properties)
    }

    private fun addContact() {
        val uri = vCardUri ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, contentResolver.getType(uri)?.lowercase())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(intent)
    }

    private fun handleClick(property: VCardPropertyWrapper) {
        when (property.property) {
            is Telephone -> dialNumber(property.value.normalizePhoneNumber())
            is Email -> sendEmailIntent(property.value)
        }
    }

    companion object {
        private const val ROWS_PER_CARD = 1000
    }
}
