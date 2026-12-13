package org.fossify.messages.helpers

import android.net.Uri
import android.util.Xml
import kotlinx.serialization.SerializationException
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isUpsideDownCakePlus
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.dialogs.ImportMessagesDialog
import org.fossify.messages.extensions.config
import org.fossify.messages.models.ImportResult
import org.fossify.messages.models.MessagesBackup
import org.fossify.messages.models.MmsBackup
import org.fossify.messages.models.SmsBackup
import org.fossify.messages.models.decodeMessagesBackup
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream


class MessagesImporter(private val activity: SimpleActivity) {

    private val messageWriter = MessagesWriter(activity)
    private val config = activity.config
    private var messagesImported = 0
    private var messagesFailed = 0

    // workaround for messages not being imported on Android 14 when the device
    // has a different subscriptionId (see #191)
    private val resetSubscriptionId = isUpsideDownCakePlus()

    /** Must be called on a background thread; UI work is posted back to the main thread. */
    fun importMessages(uri: Uri) {
        try {
            val fileType = activity.contentResolver.getType(uri).orEmpty()
            val isXml =
                isXmlMimeType(fileType) || (uri.path?.endsWith("txt") == true && isFileXml(uri))
            if (isXml) {
                activity.toast(org.fossify.commons.R.string.importing)
                getInputStreamFromUri(uri)!!.importXml()
            } else {
                importJson(uri)
            }
        } catch (e: Throwable) { // also catch OutOfMemoryError etc.
            activity.showErrorToast(e.toString())
        }
    }

    private fun importJson(uri: Uri) {
        try {
            // only decode the first message here to validate the file, the rest is streamed while restoring
            val hasMessages = activity.contentResolver.openInputStream(uri)!!.buffered().use { inputStream ->
                decodeMessagesBackup(inputStream).firstOrNull() != null
            }

            if (!hasMessages) {
                activity.toast(org.fossify.commons.R.string.no_entries_for_importing)
                return
            }

            activity.runOnUiThread {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    ImportMessagesDialog(activity, uri)
                }
            }
        } catch (_: SerializationException) {
            activity.toast(org.fossify.commons.R.string.invalid_file_format)
        } catch (_: IllegalArgumentException) {
            activity.toast(org.fossify.commons.R.string.invalid_file_format)
        } catch (e: Exception) {
            activity.showErrorToast(e)
        }
    }

    /**
     * Restores the messages of a JSON backup. Messages are decoded and written one at a time, so memory usage is
     * bounded by the largest message instead of the whole backup.
     */
    fun restoreMessages(uri: Uri, callback: (ImportResult) -> Unit) {
        ensureBackgroundThread {
            try {
                activity.contentResolver.openInputStream(uri)!!.buffered().use { inputStream ->
                    decodeMessagesBackup(inputStream).forEach(::restoreMessage)
                }
            } catch (e: Exception) {
                // the rest of the file could not be read, so the remaining messages were not imported
                activity.showErrorToast(e)
                messagesFailed++
            }

            try {
                messageWriter.fixConversationDates()
                refreshConversations()
            } catch (e: Exception) {
                activity.showErrorToast(e)
            }

            callback.invoke(
                when {
                    messagesImported == 0 && messagesFailed == 0 -> ImportResult.IMPORT_NOTHING_NEW
                    messagesFailed > 0 && messagesImported > 0 -> ImportResult.IMPORT_PARTIAL
                    messagesFailed > 0 -> ImportResult.IMPORT_FAIL
                    else -> ImportResult.IMPORT_OK
                }
            )
        }
    }

    private fun restoreMessage(message: MessagesBackup) {
        try {
            when {
                message is SmsBackup && config.importSms -> {
                    val sms = if (resetSubscriptionId) message.copy(subscriptionId = -1) else message
                    messageWriter.writeSmsMessage(sms)
                    messagesImported++
                }

                message is MmsBackup && config.importMms -> {
                    val mms = if (resetSubscriptionId) message.copy(subscriptionId = -1) else message
                    messageWriter.writeMmsMessage(mms)
                    messagesImported++
                }
            }
        } catch (e: Exception) {
            activity.showErrorToast(e)
            messagesFailed++
        }
    }

    private fun InputStream.importXml() {
        try {
            bufferedReader().use { reader ->
                val xmlParser = Xml.newPullParser().apply {
                    setInput(reader)
                }

                xmlParser.nextTag()
                xmlParser.require(XmlPullParser.START_TAG, null, "smses")

                var depth = 1
                while (depth != 0) {
                    when (xmlParser.next()) {
                        XmlPullParser.END_TAG -> depth--
                        XmlPullParser.START_TAG -> depth++
                    }

                    if (xmlParser.eventType != XmlPullParser.START_TAG) {
                        continue
                    }

                    try {
                        if (xmlParser.name == "sms") {
                            if (config.importSms) {
                                val message = xmlParser.readSms()
                                messageWriter.writeSmsMessage(message)
                                messagesImported++
                            } else {
                                xmlParser.skip()
                            }
                        } else {
                            xmlParser.skip()
                        }
                    } catch (e: Exception) {
                        activity.showErrorToast(e)
                        messagesFailed++
                    }
                }
                messageWriter.fixConversationDates()
                refreshConversations()
            }
            when {
                messagesFailed > 0 && messagesImported > 0 -> {
                    activity.toast(org.fossify.commons.R.string.importing_some_entries_failed)
                }

                messagesFailed > 0 -> activity.toast(org.fossify.commons.R.string.importing_failed)
                else -> activity.toast(org.fossify.commons.R.string.importing_successful)
            }
        } catch (_: Exception) {
            activity.toast(org.fossify.commons.R.string.invalid_file_format)
        }
    }

    private fun XmlPullParser.readSms(): SmsBackup {
        require(XmlPullParser.START_TAG, null, "sms")

        val date = getAttributeValue(null, "date").toLong()
        return SmsBackup(
            subscriptionId = 0,
            address = getAttributeValue(null, "address"),
            body = getAttributeValue(null, "body"),
            date = date,
            dateSent = readDateSent(fallback = date),
            locked = getAttributeValue(null, "locked").toInt(),
            protocol = getAttributeValue(null, "protocol"),
            read = getAttributeValue(null, "read").toInt(),
            status = getAttributeValue(null, "status").toInt(),
            type = getAttributeValue(null, "type").toInt(),
            serviceCenter = getAttributeValue(null, "service_center")
        )
    }

    private fun XmlPullParser.readDateSent(fallback: Long): Long {
        val dateSent = getAttributeValue(null, "date_sent")?.toLongOrNull() ?: 0L
        return if (dateSent > 0L) dateSent else fallback
    }

    private fun XmlPullParser.skip() {
        if (eventType != XmlPullParser.START_TAG) {
            throw IllegalStateException()
        }
        var depth = 1
        while (depth != 0) {
            when (next()) {
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.START_TAG -> depth++
            }
        }
    }

    private fun getInputStreamFromUri(uri: Uri): InputStream? {
        return try {
            activity.contentResolver.openInputStream(uri)
        } catch (_: Exception) {
            null
        }
    }

    private fun isFileXml(uri: Uri): Boolean {
        val inputStream = getInputStreamFromUri(uri)
        return inputStream?.bufferedReader()?.use { reader ->
            reader.readLine()?.startsWith("<?xml") == true
        } == true
    }
}

private fun isXmlMimeType(mimeType: String): Boolean {
    return mimeType.equals("application/xml", ignoreCase = true)
            || mimeType.equals(other = "text/xml", ignoreCase = true)
}
