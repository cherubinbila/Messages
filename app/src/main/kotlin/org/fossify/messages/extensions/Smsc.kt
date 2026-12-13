package org.fossify.messages.extensions

import android.annotation.SuppressLint
import android.content.Context
import android.telephony.PhoneNumberUtils
import android.telephony.SmsManager
import android.telephony.SubscriptionInfo
import android.util.Log
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.commons.helpers.isRPlus
import org.fossify.messages.helpers.CUSTOM_SMSC_PREFIX
import org.fossify.messages.helpers.USE_CUSTOM_SMSC
import org.fossify.messages.messaging.getSmsManager

private const val TAG = "Smsc"

/** Keeps the SMSC formats accepted by modems: an optional leading "+" followed by digits. */
private val SMSC_REGEX = Regex("^\\+?[0-9]{3,20}$")

/** The subscription a message sent with [subId] actually goes through. */
fun resolveSmsSubscriptionId(subId: Int): Int {
    return if (subId >= 0) {
        subId
    } else {
        SmsManager.getDefaultSmsSubscriptionId()
    }
}

/** The SIMs SMS can be sent from, or none when the phone permission is missing. */
@SuppressLint("MissingPermission")
fun Context.getActiveSims(): List<SubscriptionInfo> {
    return try {
        subscriptionManagerCompat().activeSubscriptionInfoList.orEmpty()
    } catch (e: SecurityException) {
        Log.w(TAG, "Cannot list the SIMs", e)
        emptyList()
    }
}

/** Service center address used to send SMS from [subId], or an empty string for the SIM's own. */
fun Context.getCustomSmsc(subId: Int): String {
    return getSharedPrefs().getString(CUSTOM_SMSC_PREFIX + subId, "")!!
}

fun Context.setCustomSmsc(subId: Int, address: String) {
    val editor = getSharedPrefs().edit()
    if (address.isEmpty()) {
        editor.remove(CUSTOM_SMSC_PREFIX + subId)
    } else {
        editor.putString(CUSTOM_SMSC_PREFIX + subId, address)
    }
    editor.apply()
}

/**
 * Whether the custom service centers are used. Off by default, unless one was already entered
 * before the switch existed.
 */
fun Context.isCustomSmscEnabled(): Boolean {
    val prefs = getSharedPrefs()
    val hasCustomSmsc = prefs.all.keys.any { it.startsWith(CUSTOM_SMSC_PREFIX) }
    return prefs.getBoolean(USE_CUSTOM_SMSC, hasCustomSmsc)
}

fun Context.setCustomSmscEnabled(enabled: Boolean) {
    getSharedPrefs().edit().putBoolean(USE_CUSTOM_SMSC, enabled).apply()
}

/** The service center address chosen in the app for [subId], or null to use the SIM's own. */
fun Context.getCustomSmscOrNull(subId: Int): String? {
    if (!isCustomSmscEnabled()) {
        return null
    }
    return getCustomSmsc(resolveSmsSubscriptionId(subId)).ifEmpty { null }
}

/**
 * The service center address stored on the SIM of [subId]. Readable from Android 11 by the
 * default SMS app; null when it cannot be read.
 */
@SuppressLint("MissingPermission")
fun getSimSmsc(subId: Int): String? {
    if (!isRPlus()) {
        return null
    }

    return try {
        getSmsManager(subId).smscAddress?.let(::cleanSmscAddress)?.ifEmpty { null }
    } catch (e: SecurityException) {
        Log.w(TAG, "Cannot read the SIM service center", e)
        null
    } catch (e: UnsupportedOperationException) {
        Log.w(TAG, "This device cannot read the SIM service center", e)
        null
    }
}

/**
 * Removes separators and, on some modems, the quotes and type of number (`"+33609001390",145`)
 * around the address.
 */
fun cleanSmscAddress(address: String): String {
    val number = address.substringBefore(',').trim().trim('"')
    return PhoneNumberUtils.stripSeparators(number) ?: ""
}

fun isValidSmscAddress(address: String) = SMSC_REGEX.matches(address)
