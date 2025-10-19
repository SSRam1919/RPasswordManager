package com.baverika.rpasswordmanager.util

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Production-ready encryption manager using:
 * - Android KeyStore for secure key storage
 * - AES-256-GCM for encryption
 * - PBKDF2 for password hashing
 */
class ProductionCryptoManager {

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val MASTER_KEY_ALIAS = "r_password_manager_master_key"
        private const val BIOMETRIC_KEY_ALIAS = "r_password_manager_biometric_key"

        private const val AES_MODE = "AES/GCM/NoPadding"
        private const val KEY_SIZE = 256
        private const val GCM_TAG_LENGTH = 128
        private const val IV_LENGTH = 12

        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 100000
        private const val PBKDF2_KEY_LENGTH = 256
        private const val SALT_LENGTH = 32
    }

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
        load(null)
    }

    /**
     * Initialize encryption keys in Android KeyStore
     */
    fun initializeKeys() {
        try {
            // Create master key if doesn't exist
            if (!keyStore.containsAlias(MASTER_KEY_ALIAS)) {
                createKeyInKeyStore(MASTER_KEY_ALIAS, requireBiometric = false)
            }

            // Create biometric key if doesn't exist
            if (!keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) {
                createKeyInKeyStore(BIOMETRIC_KEY_ALIAS, requireBiometric = true)
            }
        } catch (e: Exception) {
            throw Exception("Failed to initialize encryption keys: ${e.message}")
        }
    }

    /**
     * Create a key in Android KeyStore
     */
    private fun createKeyInKeyStore(alias: String, requireBiometric: Boolean) {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )

        val builder = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_SIZE)
            .setRandomizedEncryptionRequired(true)

        // Require biometric authentication for biometric key
        if (requireBiometric) {
            builder.setUserAuthenticationRequired(true)
            builder.setUserAuthenticationValidityDurationSeconds(-1) // Require auth for every use
        }

        keyGenerator.init(builder.build())
        keyGenerator.generateKey()
    }

    /**
     * Encrypt data using Android KeyStore key (for app data like passwords)
     */
    fun encryptWithKeyStore(plaintext: String, useBiometric: Boolean = false): String {
        try {
            val keyAlias = if (useBiometric) BIOMETRIC_KEY_ALIAS else MASTER_KEY_ALIAS

            // Get key from KeyStore
            val secretKey = keyStore.getKey(keyAlias, null) as SecretKey

            // Generate random IV
            val iv = ByteArray(IV_LENGTH)
            SecureRandom().nextBytes(iv)

            // Encrypt
            val cipher = Cipher.getInstance(AES_MODE)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec)

            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

            // Combine IV + encrypted data
            val combined = iv + encrypted

            return Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw Exception("Encryption failed: ${e.message}")
        }
    }

    /**
     * Decrypt data using Android KeyStore key
     */
    fun decryptWithKeyStore(encryptedText: String, useBiometric: Boolean = false): String {
        try {
            val keyAlias = if (useBiometric) BIOMETRIC_KEY_ALIAS else MASTER_KEY_ALIAS

            // Get key from KeyStore
            val secretKey = keyStore.getKey(keyAlias, null) as SecretKey

            // Decode from Base64
            val combined = Base64.decode(encryptedText, Base64.NO_WRAP)

            // Extract IV and encrypted data
            val iv = combined.copyOfRange(0, IV_LENGTH)
            val encrypted = combined.copyOfRange(IV_LENGTH, combined.size)

            // Decrypt
            val cipher = Cipher.getInstance(AES_MODE)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)

            val decrypted = cipher.doFinal(encrypted)

            return String(decrypted, Charsets.UTF_8)
        } catch (e: Exception) {
            throw Exception("Decryption failed: ${e.message}")
        }
    }

    /**
     * Encrypt data with user's master password (for password database)
     * This derives a key from the master password and uses it for encryption
     */
    fun encryptWithPassword(plaintext: String, masterPassword: String): String {
        try {
            // Generate random salt
            val salt = ByteArray(SALT_LENGTH)
            SecureRandom().nextBytes(salt)

            // Derive key from password
            val key = deriveKeyFromPassword(masterPassword, salt)

            // Generate random IV
            val iv = ByteArray(IV_LENGTH)
            SecureRandom().nextBytes(iv)

            // Encrypt
            val cipher = Cipher.getInstance(AES_MODE)
            val secretKey = SecretKeySpec(key, "AES")
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec)

            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

            // Combine salt + IV + encrypted data
            val combined = salt + iv + encrypted

            return Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw Exception("Password encryption failed: ${e.message}")
        }
    }

    /**
     * Decrypt data with user's master password
     */
    fun decryptWithPassword(encryptedText: String, masterPassword: String): String {
        try {
            // Decode from Base64
            val combined = Base64.decode(encryptedText, Base64.NO_WRAP)

            // Extract salt, IV, and encrypted data
            val salt = combined.copyOfRange(0, SALT_LENGTH)
            val iv = combined.copyOfRange(SALT_LENGTH, SALT_LENGTH + IV_LENGTH)
            val encrypted = combined.copyOfRange(SALT_LENGTH + IV_LENGTH, combined.size)

            // Derive key from password
            val key = deriveKeyFromPassword(masterPassword, salt)

            // Decrypt
            val cipher = Cipher.getInstance(AES_MODE)
            val secretKey = SecretKeySpec(key, "AES")
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)

            val decrypted = cipher.doFinal(encrypted)

            return String(decrypted, Charsets.UTF_8)
        } catch (e: Exception) {
            throw Exception("Password decryption failed: ${e.message}")
        }
    }

    /**
     * Derive encryption key from password using PBKDF2
     */
    private fun deriveKeyFromPassword(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            PBKDF2_ITERATIONS,
            PBKDF2_KEY_LENGTH
        )
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        return factory.generateSecret(spec).encoded
    }

    /**
     * Hash master password for verification (separate from encryption)
     */
    fun hashMasterPassword(password: String): String {
        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)

        val hash = pbkdf2Hash(password, salt)

        // Combine salt + hash
        val combined = salt + hash

        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    /**
     * Verify master password against stored hash
     */
    fun verifyMasterPassword(password: String, storedHash: String): Boolean {
        try {
            val combined = Base64.decode(storedHash, Base64.NO_WRAP)

            val salt = combined.copyOfRange(0, SALT_LENGTH)
            val hash = combined.copyOfRange(SALT_LENGTH, combined.size)

            val inputHash = pbkdf2Hash(password, salt)

            return hash.contentEquals(inputHash)
        } catch (e: Exception) {
            return false
        }
    }

    /**
     * PBKDF2 hashing
     */
    private fun pbkdf2Hash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            PBKDF2_ITERATIONS,
            PBKDF2_KEY_LENGTH
        )
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        return factory.generateSecret(spec).encoded
    }

    /**
     * Generate secure random password
     */
    fun generateSecurePassword(
        length: Int = 16,
        includeUppercase: Boolean = true,
        includeLowercase: Boolean = true,
        includeNumbers: Boolean = true,
        includeSymbols: Boolean = true
    ): String {
        val uppercase = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val lowercase = "abcdefghijklmnopqrstuvwxyz"
        val numbers = "0123456789"
        val symbols = "!@#$%^&*()_+-=[]{}|;:,.<>?"

        val chars = buildString {
            if (includeUppercase) append(uppercase)
            if (includeLowercase) append(lowercase)
            if (includeNumbers) append(numbers)
            if (includeSymbols) append(symbols)
        }

        if (chars.isEmpty()) return ""

        val random = SecureRandom()
        val password = StringBuilder(length)

        // Ensure at least one of each selected type
        if (includeUppercase) password.append(uppercase[random.nextInt(uppercase.length)])
        if (includeLowercase) password.append(lowercase[random.nextInt(lowercase.length)])
        if (includeNumbers) password.append(numbers[random.nextInt(numbers.length)])
        if (includeSymbols) password.append(symbols[random.nextInt(symbols.length)])

        // Fill remaining length
        while (password.length < length) {
            password.append(chars[random.nextInt(chars.length)])
        }

        // Shuffle
        val passwordChars = password.toString().toCharArray()
        for (i in passwordChars.indices) {
            val j = random.nextInt(passwordChars.size)
            val temp = passwordChars[i]
            passwordChars[i] = passwordChars[j]
            passwordChars[j] = temp
        }

        return String(passwordChars)
    }

    /**
     * Calculate password strength (0-100)
     */
    fun calculatePasswordStrength(password: String): Int {
        if (password.isEmpty()) return 0

        var strength = 0

        // Length (max 40 points)
        strength += minOf(password.length * 3, 40)

        // Character variety
        if (password.any { it.isUpperCase() }) strength += 15
        if (password.any { it.isLowerCase() }) strength += 15
        if (password.any { it.isDigit() }) strength += 15
        if (password.any { !it.isLetterOrDigit() }) strength += 15

        return minOf(strength, 100)
    }

    /**
     * Clear sensitive data from memory
     */
    fun clearSensitiveData(vararg data: CharArray) {
        data.forEach { it.fill('0') }
    }
}