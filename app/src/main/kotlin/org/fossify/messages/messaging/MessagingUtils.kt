package org.fossify.messages.messaging

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony.Sms
import android.telephony.SmsMessage
import android.widget.Toast
import com.klinker.android.send_message.Message
import com.klinker.android.send_message.Settings
import com.klinker.android.send_message.Transaction
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.messages.extensions.getCustomSmscOrNull
import org.fossify.messages.extensions.getThreadId
import org.fossify.messages.extensions.isPlainTextMimeType
import org.fossify.messages.extensions.smsSender
import org.fossify.messages.messaging.SmsException.Companion.ERROR_PERSISTING_MESSAGE
import org.fossify.messages.models.Attachment
import org.fossify.messages.receivers.MmsSentReceiver

class MessagingUtils(val context: Context) {

    /**
     * Insert an SMS to the given URI with thread_id specified.
     */
    private fun insertSmsMessage(
        subId: Int,
        dest: String,
        text: String,
        timestamp: Long,
        threadId: Long,
        status: Int = Sms.STATUS_NONE,
        type: Int = Sms.MESSAGE_TYPE_OUTBOX,
        messageId: Long? = null
    ): Uri {
        val response: Uri?
        val values = ContentValues().apply {
            put(Sms.ADDRESS, dest)
            put(Sms.DATE, timestamp)
            put(Sms.READ, 1)
            put(Sms.SEEN, 1)
            put(Sms.BODY, text)

            // insert subscription id only if it is a valid one.
            if (subId != Settings.DEFAULT_SUBSCRIPTION_ID) {
                put(Sms.SUBSCRIPTION_ID, subId)
            }

            // when updating an existing row, also reset any previous status
            if (status != Sms.STATUS_NONE || messageId != null) {
                put(Sms.STATUS, status)
            }
            if (type != Sms.MESSAGE_TYPE_ALL) {
                put(Sms.TYPE, type)
            }
            if (threadId != -1L) {
                put(Sms.THREAD_ID, threadId)
            }
        }

        try {
            if (messageId != null) {
                val selection = "${Sms._ID} = ?"
                val selectionArgs = arrayOf(messageId.toString())
                val count = context.contentResolver.update(
                    Sms.CONTENT_URI, values, selection, selectionArgs
                )
                response = if (count > 0) {
                    Uri.parse("${Sms.CONTENT_URI}/${messageId}")
                } else {
                    null
                }
            } else {
                response = context.contentResolver.insert(Sms.CONTENT_URI, values)
            }
        } catch (e: Exception) {
            throw SmsException(ERROR_PERSISTING_MESSAGE, e)
        }
        return response ?: throw SmsException(ERROR_PERSISTING_MESSAGE)
    }

    /** Send an SMS message given [text] and [addresses]. A [SmsException] is thrown in case any errors occur. */
    fun sendSmsMessage(
        text: String,
        addresses: Set<String>,
        subId: Int,
        requireDeliveryReport: Boolean,
        messageId: Long? = null
    ) {
        val isGroup = addresses.size > 1
        val summaryUri = if (isGroup) {
            // insert a dummy message for this thread if it is a group message. Nothing reports
            // the delivery of this row, so don't mark it as delivered.
            val broadCastThreadId = context.getThreadId(addresses.toSet())
            val mergedAddresses = addresses.joinToString(ADDRESS_SEPARATOR)
            insertSmsMessage(
                subId = subId, dest = mergedAddresses, text = text,
                timestamp = System.currentTimeMillis(), threadId = broadCastThreadId,
                type = Sms.Sent.MESSAGE_TYPE_SENT, messageId = messageId
            )
        } else {
            null
        }

        val serviceCenter = context.getCustomSmscOrNull(subId)
        for (address in addresses) {
            val threadId = context.getThreadId(address)
            val messageUri = insertSmsMessage(
                subId = subId, dest = address, text = text,
                timestamp = System.currentTimeMillis(), threadId = threadId,
                messageId = if (isGroup) null else messageId
            )
            try {
                context.smsSender.sendMessage(
                    subId = subId, destination = address, body = text, serviceCenter = serviceCenter,
                    requireDeliveryReport = requireDeliveryReport, messageUri = messageUri
                )
            } catch (e: Exception) {
                updateSmsMessageSendingStatus(messageUri, Sms.Outbox.MESSAGE_TYPE_FAILED)
                summaryUri?.let { updateSmsMessageSendingStatus(it, Sms.Outbox.MESSAGE_TYPE_FAILED) }
                throw e // propagate error to caller
            }
        }
    }

    /**
     * @param keepFailed when true, a message already marked as failed is left untouched. Used for
     * per-part "sent" callbacks of multipart SMS, which can arrive in any order: one failed part
     * must not be overwritten by a later successful one.
     * @param errorCode the send result code of a failed message, kept in [Sms.ERROR_CODE] so the
     * failure reason can be shown below the message.
     */
    fun updateSmsMessageSendingStatus(
        messageUri: Uri?,
        type: Int,
        keepFailed: Boolean = false,
        errorCode: Int? = null
    ) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(Sms.Outbox.TYPE, type)
            if (errorCode != null) {
                put(Sms.ERROR_CODE, errorCode)
            }
        }

        val keepFailedSelection = if (keepFailed) "${Sms.TYPE} != ?" else null
        val keepFailedArgs = if (keepFailed) arrayOf(Sms.MESSAGE_TYPE_FAILED.toString()) else null

        try {
            if (messageUri != null) {
                resolver.update(messageUri, values, keepFailedSelection, keepFailedArgs)
            } else {
                updateLatestOutboxMessage(values)
            }
        } catch (e: Exception) {
            context.showErrorToast(e)
        }
    }

    // mark latest sms as sent, need to check if this is still necessary (or reliable)
    // as this was taken from android-smsmms. The messageUri shouldn't be null anyway
    private fun updateLatestOutboxMessage(values: ContentValues) {
        val resolver = context.contentResolver
        resolver.query(Sms.Outbox.CONTENT_URI, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                @SuppressLint("Range")
                val id = cursor.getString(cursor.getColumnIndex(Sms.Outbox._ID))
                val selection = "${Sms._ID} = ?"
                val selectionArgs = arrayOf(id.toString())
                resolver.update(Sms.Outbox.CONTENT_URI, values, selection, selectionArgs)
            }
        }
    }

    /** Returns the send result code stored for a failed SMS, or null if there is none. */
    fun getSmsSendErrorCode(messageId: Long): Int? {
        val uri = Uri.withAppendedPath(Sms.CONTENT_URI, messageId.toString())
        return try {
            context.contentResolver.query(uri, arrayOf(Sms.ERROR_CODE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0).takeIf { it > 0 } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun isSmsMessageFailed(messageUri: Uri?): Boolean {
        messageUri ?: return false
        return try {
            context.contentResolver.query(messageUri, arrayOf(Sms.TYPE), null, null, null)?.use {
                it.moveToFirst() && it.getInt(0) == Sms.MESSAGE_TYPE_FAILED
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun getSmsMessageFromDeliveryReport(intent: Intent): SmsMessage? {
        val pdu = intent.getByteArrayExtra("pdu")
        val format = intent.getStringExtra("format")
        return SmsMessage.createFromPdu(pdu, format)
    }

    @Deprecated("TODO: Move/rewrite MMS code into the app.")
    fun sendMmsMessage(
        text: String,
        addresses: List<String>,
        attachment: Attachment?,
        settings: Settings,
        messageId: Long? = null
    ) {
        val transaction = Transaction(context, settings)
        val message = Message(text, addresses.toTypedArray())

        if (attachment != null) {
            try {
                val uri = attachment.getUri()
                context.contentResolver.openInputStream(uri)?.use {
                    val bytes = it.readBytes()
                    val mimeType = if (attachment.mimetype.isPlainTextMimeType()) {
                        "application/txt"
                    } else {
                        attachment.mimetype
                    }
                    val name = attachment.filename
                    message.addMedia(bytes, mimeType, name, name)
                }
            } catch (e: Exception) {
                context.showErrorToast(e)
            } catch (e: Error) {
                context.showErrorToast(e.localizedMessage ?: context.getString(org.fossify.commons.R.string.unknown_error_occurred))
            }
        }

        val mmsSentIntent = Intent(context, MmsSentReceiver::class.java)
        mmsSentIntent.putExtra(MmsSentReceiver.EXTRA_ORIGINAL_RESENT_MESSAGE_ID, messageId)
        transaction.setExplicitBroadcastForSentMms(mmsSentIntent)

        try {
            transaction.sendNewMessage(message)
        } catch (e: Exception) {
            context.showErrorToast(e)
        }
    }

    fun maybeShowErrorToast(resultCode: Int, errorCode: Int, noDefault: Boolean = false) {
        context.getSmsSendingError(resultCode, errorCode, noDefault)?.let { msg ->
            context.toast(msg = msg, length = Toast.LENGTH_LONG)
        }
    }

    companion object {
        const val ADDRESS_SEPARATOR = "|"
    }
}
