package org.fossify.messages.extensions

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.messages.R

/** Copies a one-time [code], kept out of the clipboard preview Android 13 and later shows. */
fun Context.copyOtpCode(code: String) {
    val clip = ClipData.newPlainText(getString(R.string.code), code)
    if (isTiramisuPlus()) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)

    // Android 13 and later confirms the copy itself
    if (!isTiramisuPlus()) {
        toast(R.string.code_copied)
    }
}
