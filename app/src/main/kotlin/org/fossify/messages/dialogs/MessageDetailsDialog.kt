package org.fossify.messages.dialogs

import android.annotation.SuppressLint
import android.app.Activity
import android.telephony.SubscriptionInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.getTimeFormatWithSeconds
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.subscriptionManagerCompat
import org.fossify.messages.models.Message
import org.fossify.messages.ui.dialogs.DialogButton
import org.fossify.messages.ui.dialogs.showComposeDialog
import org.joda.time.DateTime

/** Who sent or received a message, from which SIM and when, each with its label above. */
class MessageDetailsDialog(val activity: Activity, val message: Message) {
    // A property, not a local of init: the Compose compiler loses locals of init captured in a nested lambda
    private val details = buildDetails()

    init {
        activity.showComposeDialog { dismiss ->
            AlertDialog(
                onDismissRequest = dismiss,
                confirmButton = { DialogButton(activity.getString(org.fossify.commons.R.string.ok), dismiss) },
                title = { Text(activity.getString(R.string.message_details)) },
                text = { DetailsList(details) },
            )
        }
    }

    private fun buildDetails(): List<Pair<String, String>> {
        @SuppressLint("MissingPermission")
        val availableSIMs = activity.subscriptionManagerCompat().activeSubscriptionInfoList.orEmpty()
        return buildList {
            add(activity.getString(message.getSenderOrReceiverLabel()) to message.getSenderOrReceiverPhoneNumbers())
            if (availableSIMs.size > 1) {
                add(activity.getString(R.string.message_details_sim) to message.getSIM(availableSIMs))
            }
            if (message.isReceivedMessage() && message.dateSent > 0) {
                add(activity.getString(R.string.message_details_sent_at) to formatDateTime(message.dateSent))
            }
            add(activity.getString(message.getSentOrReceivedAtLabel()) to formatDateTime(message.date))
        }
    }

    private fun Message.getSenderOrReceiverLabel(): Int {
        return if (isReceivedMessage()) {
            R.string.message_details_sender
        } else {
            R.string.message_details_receiver
        }
    }

    private fun Message.getSenderOrReceiverPhoneNumbers(): String {
        return if (isReceivedMessage()) {
            formatContactInfo(senderName, senderPhoneNumber)
        } else {
            participants.joinToString(", ") {
                formatContactInfo(it.name, it.phoneNumbers.first().value)
            }
        }
    }

    private fun formatContactInfo(name: String, phoneNumber: String): String {
        return if (name != phoneNumber) {
            "$name ($phoneNumber)"
        } else {
            phoneNumber
        }
    }

    private fun Message.getSIM(availableSIMs: List<SubscriptionInfo>): String {
        return availableSIMs.firstOrNull { it.subscriptionId == subscriptionId }?.displayName?.toString()
            ?: activity.getString(org.fossify.commons.R.string.unknown)
    }

    private fun Message.getSentOrReceivedAtLabel(): Int {
        return if (isReceivedMessage()) {
            R.string.message_details_received_at
        } else {
            R.string.message_details_sent_at
        }
    }

    private fun formatDateTime(seconds: Int): String {
        val format = "${activity.config.dateFormat} ${activity.getTimeFormatWithSeconds()}"
        return DateTime(seconds * 1000L).toString(format)
    }
}

/** Each detail's label in the main color, its value below, all selectable to be copied. */
@Composable
private fun DetailsList(details: List<Pair<String, String>>) {
    SelectionContainer {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            details.forEach { (label, value) ->
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(value, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
