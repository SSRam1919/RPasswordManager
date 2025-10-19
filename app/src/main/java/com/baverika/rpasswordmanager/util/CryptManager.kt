package com.rpasswordmanager.utils

import android.content.Context
import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class CryptoManager(private val context: Context) {

    companion object {
        private const val ALGORITHM = "AES/GCM/NoPadding"
        private const val KEY_SIZE = 256
        private const val GCM_TAG_LENGTH = 128
        private const val ITERATION_COUNT = 65536
        private const val SALT_LENGTH = 32
        private const val IV_LENGTH = 12
    }

    /**
     * Encrypt data using AES-GCM
     */
    fun encryptData(plainText: String, masterPassword: String? = null): String {
        try {
            val password = masterPassword ?: "default_key_${context.packageName}"

            // Generate random salt and IV
            val salt = ByteArray(SALT_LENGTH)
            val iv = ByteArray(IV_LENGTH)
            SecureRandom().apply {
                nextBytes(salt)
                nextBytes(iv)
            }

            // Derive key from password
            val key = deriveKey(password, salt)

            // Encrypt
            val cipher = Cipher.getInstance(ALGORITHM)
            val secretKey = SecretKeySpec(key, "AES")
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)

            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

            // Combine salt + iv + encrypted data
            val combined = salt + iv + encrypted

            // Return as Base64 string
            return Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw Exception("Encryption failed: ${e.message}")
        }
    }

    /**
     * Decrypt data using AES-GCM
     */
    fun decryptData(encryptedText: String, masterPassword: String? = null): String {
        try {
            val password = masterPassword ?: "default_key_${context.packageName}"

            // Decode from Base64
            val combined = Base64.decode(encryptedText, Base64.NO_WRAP)

            // Extract salt, IV, and encrypted data
            val salt = combined.copyOfRange(0, SALT_LENGTH)
            val iv = combined.copyOfRange(SALT_LENGTH, SALT_LENGTH + IV_LENGTH)
            val encrypted = combined.copyOfRange(SALT_LENGTH + IV_LENGTH, combined.size)

            // Derive key from password
            val key = deriveKey(password, salt)

            // Decrypt
            val cipher = Cipher.getInstance(ALGORITHM)
            val secretKey = SecretKeySpec(key, "AES")
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

            val decrypted = cipher.doFinal(encrypted)

            return String(decrypted, Charsets.UTF_8)
        } catch (e: Exception) {
            throw Exception("Decryption failed: ${e.message}")
        }
    }

    /**
     * Hash password using PBKDF2
     */
    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)

        val hash = pbkdf2(password, salt)

        // Combine salt + hash
        val combined = salt + hash

        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    /**
     * Verify password against hash
     */
    fun verifyPassword(password: String, storedHash: String): Boolean {
        try {
            // Decode stored hash
            val combined = Base64.decode(storedHash, Base64.NO_WRAP)

            // Extract salt and hash
            val salt = combined.copyOfRange(0, SALT_LENGTH)
            val hash = combined.copyOfRange(SALT_LENGTH, combined.size)

            // Hash the input password with the same salt
            val inputHash = pbkdf2(password, salt)

            // Compare hashes
            return hash.contentEquals(inputHash)
        } catch (e: Exception) {
            return false
        }
    }

    /**
     * Derive key from password using PBKDF2
     */
    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        return pbkdf2(password, salt)
    }

    /**
     * PBKDF2 key derivation
     */
    private fun pbkdf2(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATION_COUNT, KEY_SIZE)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    /**
     * Generate random password
     */
    fun generateRandomPassword(length: Int = 16, includeSymbols: Boolean = true): String {
        val uppercase = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val lowercase = "abcdefghijklmnopqrstuvwxyz"
        val digits = "0123456789"
        val symbols = "!@#$%^&*()_+-=[]{}|;:,.<>?"

        val chars = buildString {
            append(uppercase)
            append(lowercase)
            append(digits)
            if (includeSymbols) append(symbols)
        }

        val random = SecureRandom()
        return (1..length)
            .map { chars[random.nextInt(chars.length)] }
            .joinToString("")
    }

    /**
     * Calculate password strength (0-100)
     */
    fun calculatePasswordStrength(password: String): Int {
        if (password.isEmpty()) return 0

        var strength = 0

        // Length score (max 40 points)
        strength += minOf(password.length * 4, 40)

        // Character variety (max 30 points)
        if (password.any { it.isUpperCase() }) strength += 10
        if (password.any { it.isLowerCase() }) strength += 10
        if (password.any { it.isDigit() }) strength += 10

        // Special characters (max 20 points)
        val specialChars = "!@#$%^&*()_+-=[]{}|;:,.<>?"
        if (password.any { it in specialChars }) strength += 20

        // No repeated characters (max 10 points)
        val hasRepeats = password.zipWithNext().any { (a, b) -> a == b }
        if (!hasRepeats) strength += 10

        return minOf(strength, 100)
    }
}