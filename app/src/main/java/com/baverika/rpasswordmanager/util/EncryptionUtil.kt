package com.baverika.rpasswordmanager.util

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Simple helper to encrypt/decrypt a text value using a key derived from a password.
 *
 * Format returned by encrypt(): Base64( iv(12) || ciphertext )
 *
 * NOTE: This helper uses PBKDF2 with stored salt (per-app) so rekeying works:
 * - We store a single salt in EncryptedSharedPreferences under KEY_SALT
 * - That salt is re-used for key derivation so decrypt(encrypt(..., oldPw), oldPw) works.
 * - When changing master password we re-encrypt each credential with the new password.
 *
 * This is NOT the best long-term design for DB-level encryption (see key-wrapping approach),
 * but it cleanly solves the "re-encrypt every credential on master password change" workflow.
 */
object EncryptionUtil {
    private const val PREFS_NAME = "secure_prefs"
    private const val KEY_SALT = "encryption_salt"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH = 256
    private const val AES_ALGORITHM = "AES/GCM/NoPadding"
    private const val IV_LENGTH = 12
    private val secureRandom = SecureRandom()

    private fun getEncryptedPrefs(context: Context) =
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

    private fun getOrCreateSalt(context: Context): ByteArray {
        val prefs = getEncryptedPrefs(context)
        val existing = prefs.getString(KEY_SALT, null)
        return if (existing != null) {
            Base64.decode(existing, Base64.NO_WRAP)
        } else {
            val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
            prefs.edit().putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP)).apply()
            salt
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    /**
     * Encrypts plainText using a key derived from `password`.
     * Returns Base64(iv || ciphertext)
     */
    fun encrypt(context: Context, plainText: String, password: String): String {
        val salt = getOrCreateSalt(context)
        val key = deriveKey(password, salt)
        val iv = ByteArray(IV_LENGTH).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        // store as iv + ciphertext, Base64 encoded
        val combined = ByteBuffer.allocate(iv.size + ciphertext.size)
            .put(iv)
            .put(ciphertext)
            .array()
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    /**
     * Decrypts a Base64(iv||ciphertext) using the key derived from `password`.
     * Returns the plaintext or throws on bad password/corrupted input.
     */
    fun decrypt(context: Context, encryptedB64: String, password: String): String {
        val salt = getOrCreateSalt(context)
        val key = deriveKey(password, salt)
        val combined = Base64.decode(encryptedB64, Base64.NO_WRAP)
        if (combined.size < IV_LENGTH) throw IllegalArgumentException("Invalid cipher text")
        val iv = combined.copyOfRange(0, IV_LENGTH)
        val ciphertext = combined.copyOfRange(IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plain = cipher.doFinal(ciphertext)
        return String(plain, Charsets.UTF_8)
    }
}
