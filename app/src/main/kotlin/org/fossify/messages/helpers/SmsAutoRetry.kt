package org.fossify.messages.helpers

import android.annotation.SuppressLint
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.provider.Telephony.Sms
import android.telephony.ServiceState
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.edit
import org.fossify.commons.extensions.getIntValue
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.commons.extensions.getStringValue
import org.fossify.commons.extensions.queryCursor
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.getMessageRecipientAddress
import org.fossify.messages.extensions.getNameFromAddress
import org.fossify.messages.extensions.getThreadId
import org.fossify.messages.extensions.messagingUtils
import org.fossify.messages.extensions.notificationHelper
import org.fossify.messages.services.SmsAutoRetryJobService
import java.util.concurrent.TimeUnit

/**
 * Sends again, on its own, an SMS that failed for lack of network: each failure plans a new try,
 * a little later each time, and the tries wait for the SIM to have service again.
 */

private const val SMS_AUTO_RETRY_JOB_ID = 7302
private const val AUTO_RETRY_SMS = "auto_retry_sms"
private const val TAG = "SmsAutoRetry"

internal const val MAX_AUTO_RETRIES = 5
@Suppress("MagicNumber")
private val RETRY_DELAYS_MINUTES = longArrayOf(1, 2, 5, 15, 30)
private const val NO_SERVICE_CHECK_MINUTES = 3L
@Suppress("MagicNumber")
internal val GIVE_UP_AFTER_MILLIS = TimeUnit.HOURS.toMillis(24)

private val lock = Any()

/** Failures that may go away by themselves: no network, a busy radio, a call in progress. */
@SuppressLint("InlinedApi") // plain numbers, which older systems simply never report
private val RETRYABLE_ERRORS = setOf(
    SmsManager.RESULT_ERROR_GENERIC_FAILURE,
    SmsManager.RESULT_ERROR_RADIO_OFF,
    SmsManager.RESULT_ERROR_NO_SERVICE,
    SmsManager.RESULT_ERROR_LIMIT_EXCEEDED,
    SmsManager.RESULT_RIL_REQUEST_RATE_LIMITED,
    SmsManager.RESULT_RIL_NO_NETWORK_FOUND,
    SmsManager.RESULT_RADIO_NOT_AVAILABLE,
    SmsManager.RESULT_RIL_RADIO_NOT_AVAILABLE,
    SmsManager.RESULT_RIL_NETWORK_NOT_READY,
    SmsManager.RESULT_NETWORK_ERROR,
    SmsManager.RESULT_RIL_NETWORK_ERR,
    SmsManager.RESULT_NO_RESOURCES,
    SmsManager.RESULT_RIL_NO_RESOURCES,
    SmsManager.RESULT_SMS_SEND_RETRY_FAILED,
    SmsManager.RESULT_RIL_SMS_SEND_FAIL_RETRY,
    SmsManager.RESULT_RIL_SIMULTANEOUS_SMS_AND_CALL_NOT_ALLOWED,
    SmsManager.RESULT_RIL_BLOCKED_DUE_TO_CALL,
    SmsManager.RESULT_MODEM_ERROR,
    SmsManager.RESULT_RIL_MODEM_ERR,
)

var Context.autoRetrySms: Boolean
    get() = getSharedPrefs().getBoolean(AUTO_RETRY_SMS, true)
    set(enabled) {
        getSharedPrefs().edit { putBoolean(AUTO_RETRY_SMS, enabled) }
        if (!enabled) {
            synchronized(lock) { savePendingRetries(emptyList()) }
            getSystemService(JobScheduler::class.java).cancel(SMS_AUTO_RETRY_JOB_ID)
        }
    }

/**
 * Plans a new try of the SMS [messageId] that failed with [resultCode]. Returns false when it
 * won't be sent again by itself: the failure won't go away, or the tries are used up.
 */
fun Context.queueSmsAutoRetry(messageId: Long, resultCode: Int): Boolean = synchronized(lock) {
    val pending = loadPendingRetries().toMutableList()
    val existing = pending.firstOrNull { it.messageId == messageId }
    pending.remove(existing)

    val now = System.currentTimeMillis()
    val retry = existing ?: PendingSmsRetry(messageId, attempts = 0, firstFailedAt = now)
    val willRetry = autoRetrySms && resultCode in RETRYABLE_ERRORS && !retry.isExhausted(now)
    if (willRetry) pending.add(retry)
    savePendingRetries(pending)
    scheduleNextRetry()
    willRetry
}

/** Forgets the planned tries of [messageId], once it is sent or no longer exists. */
fun Context.forgetSmsAutoRetry(messageId: Long) = synchronized(lock) {
    val pending = loadPendingRetries()
    if (pending.any { it.messageId == messageId }) {
        savePendingRetries(pending.filterNot { it.messageId == messageId })
    }
}

/** The ids of the failed SMS that will be sent again by themselves. */
fun Context.getPendingSmsAutoRetryIds(): Set<Long> = synchronized(lock) {
    loadPendingRetries().mapTo(HashSet()) { it.messageId }
}

/** Sends again the failed SMS whose SIM has service. Called by [SmsAutoRetryJobService]. */
fun Context.runSmsAutoRetries() {
    val toSend = ArrayList<Pair<PendingSmsRetry, FailedSms>>()
    val givenUp = ArrayList<Long>()
    synchronized(lock) {
        val now = System.currentTimeMillis()
        val kept = ArrayList<PendingSmsRetry>()
        val noServiceIds = HashSet<Long>()
        for (retry in loadPendingRetries()) {
            val sms = getRetryableSms(retry.messageId)
            when {
                sms == null -> Unit // sent meanwhile, or deleted
                // its result plans the next try; one stuck in the outbox is dropped after a day
                sms.isSending -> if (now - retry.firstFailedAt <= GIVE_UP_AFTER_MILLIS) kept.add(retry)
                retry.isExhausted(now) -> givenUp.add(retry.messageId)
                !hasService(sms.subscriptionId) -> {
                    kept.add(retry)
                    noServiceIds.add(retry.messageId)
                }

                else -> {
                    val sent = retry.copy(attempts = retry.attempts + 1)
                    kept.add(sent)
                    toSend.add(sent to sms)
                }
            }
        }
        savePendingRetries(kept)
        scheduleNextRetry(noServiceIds)
    }

    toSend.forEach { (retry, sms) -> resend(retry, sms) }
    givenUp.forEach { notifySendingFailed(it) }
    if (toSend.isNotEmpty() || givenUp.isNotEmpty()) {
        refreshMessages()
        refreshConversations()
    }
}

private data class FailedSms(val address: String, val body: String, val subscriptionId: Int, val isSending: Boolean)

/** The SMS [messageId] if it failed or is being sent, or null once sent or deleted. */
private fun Context.getRetryableSms(messageId: Long): FailedSms? {
    var sms: FailedSms? = null
    val projection = arrayOf(Sms.TYPE, Sms.ADDRESS, Sms.BODY, Sms.SUBSCRIPTION_ID)
    queryCursor(Sms.CONTENT_URI, projection, "${Sms._ID} = ?", arrayOf(messageId.toString())) { cursor ->
        val type = cursor.getIntValue(Sms.TYPE)
        val isSending = type == Sms.MESSAGE_TYPE_OUTBOX || type == Sms.MESSAGE_TYPE_QUEUED
        if (type == Sms.MESSAGE_TYPE_FAILED || isSending) {
            val address = cursor.getStringValue(Sms.ADDRESS) ?: return@queryCursor
            val body = cursor.getStringValue(Sms.BODY) ?: return@queryCursor
            sms = FailedSms(address, body, cursor.getIntValue(Sms.SUBSCRIPTION_ID), isSending)
        }
    }
    return sms
}

/** Whether the SIM [subscriptionId] can send. True when the system won't tell: then just try. */
@SuppressLint("MissingPermission")
private fun Context.hasService(subscriptionId: Int): Boolean {
    val subId = if (subscriptionId >= 0) subscriptionId else SubscriptionManager.getDefaultSmsSubscriptionId()
    return try {
        val telephony = getSystemService(TelephonyManager::class.java).createForSubscriptionId(subId)
        val state = telephony.serviceState?.state ?: return true
        state == ServiceState.STATE_IN_SERVICE
    } catch (e: SecurityException) {
        Log.w(TAG, "Can't read the service state", e)
        true
    }
}

@Suppress("TooGenericExceptionCaught") // A failed try is planned again by the sent receiver
private fun Context.resend(retry: PendingSmsRetry, sms: FailedSms) {
    try {
        messagingUtils.sendSmsMessage(
            text = sms.body,
            addresses = setOf(sms.address),
            subId = if (sms.subscriptionId >= 0) sms.subscriptionId else SmsManager.getDefaultSmsSubscriptionId(),
            requireDeliveryReport = config.enableDeliveryReports,
            messageId = retry.messageId
        )
    } catch (e: Exception) {
        Log.w(TAG, "Auto retry of SMS ${retry.messageId} failed", e)
        if (!queueSmsAutoRetry(retry.messageId, SmsManager.RESULT_ERROR_GENERIC_FAILURE)) {
            notifySendingFailed(retry.messageId)
        }
    }
}

/**
 * Plans the next run: soon after a failure, a little later after each try, and at a steady pace
 * while waiting for the network ([noServiceIds]).
 */
private fun Context.scheduleNextRetry(noServiceIds: Set<Long> = emptySet()) {
    val jobScheduler = getSystemService(JobScheduler::class.java)
    val pending = loadPendingRetries()
    if (pending.isEmpty()) {
        jobScheduler.cancel(SMS_AUTO_RETRY_JOB_ID)
        return
    }

    val delayMinutes = pending.minOf { retry ->
        if (retry.messageId in noServiceIds) {
            NO_SERVICE_CHECK_MINUTES
        } else {
            RETRY_DELAYS_MINUTES[retry.attempts.coerceIn(0, RETRY_DELAYS_MINUTES.lastIndex)]
        }
    }
    val job = JobInfo.Builder(SMS_AUTO_RETRY_JOB_ID, ComponentName(this, SmsAutoRetryJobService::class.java))
        .setMinimumLatency(TimeUnit.MINUTES.toMillis(delayMinutes))
        .setOverrideDeadline(TimeUnit.MINUTES.toMillis(delayMinutes * 2))
        .setPersisted(true)
        .build()
    jobScheduler.schedule(job)
}

private fun Context.notifySendingFailed(messageId: Long) {
    val address = getMessageRecipientAddress(messageId)
    val threadId = getThreadId(address)
    val recipientName = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
        .use { getNameFromAddress(address, it) }
    notificationHelper.showSendingFailedNotification(recipientName, threadId, messageId)
}
