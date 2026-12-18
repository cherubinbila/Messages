package org.fossify.messages.applock

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * The system's own unlock window: either the phone's lock (fingerprint, face, or the phone's
 * code) or a fingerprint alone, standing in for the app's code. [onSuccess] runs once the system
 * accepted; [onNoDeviceLock] when the phone has no screen lock left to check.
 */
class BiometricGate(
    private val activity: FragmentActivity,
    private val onSuccess: () -> Unit,
    private val onNoDeviceLock: () -> Unit,
) {
    private var expectsKey = false

    private val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                // A fingerprint standing in for the code counts only if it unlocked the key
                if (!expectsKey || BiometricKey.confirm(result.cryptoObject?.cipher)) {
                    onSuccess()
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (errorCode == BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL) {
                    onNoDeviceLock()
                }
            }
        },
    )

    /** Asks for the phone's own lock. */
    fun showDeviceLock(title: String) {
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setAllowedAuthenticators(DEVICE_AUTHENTICATORS)
            .build()
        expectsKey = false
        prompt.authenticate(info)
    }

    /**
     * Asks for a fingerprint or face, with a button back to the app's code, through [BiometricKey]'s
     * [cipher]: added fingerprints are refused.
     */
    fun showFingerprint(title: String, useCodeText: String, cipher: javax.crypto.Cipher) {
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setNegativeButtonText(useCodeText)
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .build()
        expectsKey = true
        prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
    }

    companion object {
        // A strong biometric with the phone's code is only accepted from Android 11
        private val DEVICE_AUTHENTICATORS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        } else {
            BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        }

        /** Whether a strong fingerprint or face is set up on this phone. */
        fun canUseFingerprint(activity: FragmentActivity) =
            BiometricManager.from(activity).canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }
}
