package org.fossify.messages.applock

import java.math.BigInteger
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Turns a code into what is stored: never the code itself, but a slow salted digest of it
 * (PBKDF2 with SHA-256), so a stolen copy of the settings cannot be turned back into the code
 * in a reasonable time. Codes saved by older versions (plain SHA-1) are still recognized, to be
 * stored again the new way once the right code is typed.
 */
object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private const val PREFIX = "pbkdf2"
    private const val LEGACY_PREFIX = "sha1"
    private const val SEPARATOR = "$"
    private const val PARTS = 4
    private const val LEGACY_PARTS = 2
    private const val HEX_RADIX = 16

    /** What to store for [pin]. Slow on purpose: call it off the main thread. */
    fun hash(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val digest = derive(pin, salt, ITERATIONS)
        return listOf(PREFIX, ITERATIONS.toString(), encode(salt), encode(digest)).joinToString(SEPARATOR)
    }

    /** What an older version stored for a code: its SHA-1 in lower case hexadecimal. */
    fun legacyRecord(sha1Hex: String) = LEGACY_PREFIX + SEPARATOR + sha1Hex.lowercase()

    /** Whether [pin] is the code [record] was made from. Slow on purpose: call it off the main thread. */
    fun verify(pin: String, record: String): Boolean {
        val parts = record.split(SEPARATOR)
        return when {
            parts.size == LEGACY_PARTS && parts[0] == LEGACY_PREFIX -> {
                MessageDigest.isEqual(sha1Hex(pin).toByteArray(), parts[1].toByteArray())
            }
            parts.size == PARTS && parts[0] == PREFIX -> {
                val (iterationText, saltText, digestText) = parts.drop(1)
                val iterations = iterationText.toIntOrNull() ?: return false
                MessageDigest.isEqual(derive(pin, decode(saltText), iterations), decode(digestText))
            }
            else -> false
        }
    }

    /** Whether [record] was made the old way and should be made again with [hash]. */
    fun isLegacy(record: String) = record.startsWith(LEGACY_PREFIX + SEPARATOR)

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun sha1Hex(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(pin.toByteArray(Charsets.UTF_8))
        return BigInteger(1, digest).toString(HEX_RADIX).padStart(digest.size * 2, '0')
    }

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    private fun decode(text: String): ByteArray = try {
        Base64.getDecoder().decode(text)
    } catch (ignored: IllegalArgumentException) {
        ByteArray(0)
    }
}
