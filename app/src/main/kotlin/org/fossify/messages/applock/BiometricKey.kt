package org.fossify.messages.applock

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * A key kept by the phone's secure hardware that only a fingerprint or face can unlock, and that
 * the system destroys as soon as a new fingerprint or face is added. Unlocking with a fingerprint
 * must use it, so someone who adds their own finger to the phone cannot open the app with it.
 */
object BiometricKey {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "app_lock_biometric"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_BITS = 256
    private const val PROOF_BYTES = 16

    /** Makes the key, once the code is set and the fingerprint wanted; false when it cannot be made. */
    fun create(): Boolean = try {
        val builder = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_BITS)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
            init(builder.build())
            generateKey()
        }
        true
    } catch (ignored: GeneralSecurityException) {
        false
    } catch (ignored: IllegalStateException) {
        // No fingerprint or face is set up
        false
    }

    fun delete() {
        try {
            keyStore().deleteEntry(ALIAS)
        } catch (ignored: GeneralSecurityException) {
            // Nothing to delete
        }
    }

    /**
     * A cipher to hand to the system's window, or null when the key is missing or was destroyed
     * because a fingerprint or face was added since; the key is then removed for good.
     */
    fun cipher(): Cipher? = try {
        val key = keyStore().getKey(ALIAS, null) as? SecretKey
        key?.let { Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, it) } }
    } catch (ignored: KeyPermanentlyInvalidatedException) {
        delete()
        null
    } catch (ignored: GeneralSecurityException) {
        null
    }

    /** Whether the system's window really unlocked the key: using it fails otherwise. */
    fun confirm(cipher: Cipher?): Boolean = try {
        cipher?.doFinal(ByteArray(PROOF_BYTES)) != null
    } catch (ignored: GeneralSecurityException) {
        false
    } catch (ignored: IllegalStateException) {
        false
    }

    private fun keyStore() = KeyStore.getInstance(KEYSTORE).apply { load(null) }
}
