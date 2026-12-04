package com.example.concertx.util

import android.util.Base64
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH = 256
    private const val SALT_BYTES = 16
    private const val BITS_PER_BYTE = 8
    private const val HASH_PREFIX = "pbkdf2"
    private const val HASH_PART_COUNT = 4

    fun hash(password: String): String {
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)

        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val hashBytes = factory.generateSecret(spec).encoded

        val encodedSalt = Base64.encodeToString(salt, Base64.NO_WRAP)
        val encodedHash = Base64.encodeToString(hashBytes, Base64.NO_WRAP)

        return "$HASH_PREFIX\$$ITERATIONS\$$encodedSalt\$$encodedHash"
    }

    fun verify(password: String, storedHash: String): Boolean {
        return try {
            val parts = storedHash.split("$")
            if (parts.size != HASH_PART_COUNT || parts[0] != HASH_PREFIX) {
                return false
            }
            val iterations = parts[1].toInt()
            val salt = Base64.decode(parts[2], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[3], Base64.NO_WRAP)

            val keyLength = expectedHash.size * BITS_PER_BYTE
            val spec = PBEKeySpec(password.toCharArray(), salt, iterations, keyLength)
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val testHash = factory.generateSecret(spec).encoded

            MessageDigest.isEqual(testHash, expectedHash)
        } catch (error: IllegalArgumentException) {
            false
        } catch (error: GeneralSecurityException) {
            false
        }
    }
}
