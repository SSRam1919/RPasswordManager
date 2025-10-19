package com.baverika.rpasswordmanager.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Manages master password storage using EncryptedSharedPreferences
 * This is permanent storage for the master password hash
 */
object EncryptionManager {

    private const val PREFS_NAME = "secure_prefs"
    private const val MASTER_PASSWORD_KEY = "master_password_hash"

    private fun getEncryptedPrefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /**
     * Save master password hash
     */
    fun saveMasterPassword(context: Context, password: String) {
        val hashedPassword = hashPassword(password)
        getEncryptedPrefs(context)
            .edit()
            .putString(MASTER_PASSWORD_KEY, hashedPassword)
            .apply()
    }

    /**
     * Verify master password against stored hash
     */
    fun verifyMasterPassword(context: Context, password: String): Boolean {
        val hashedPassword = hashPassword(password)
        val storedHash = getEncryptedPrefs(context).getString(MASTER_PASSWORD_KEY, null)
        return hashedPassword == storedHash
    }

    /**
     * Check if master password is set
     */
    fun isMasterPasswordSet(context: Context): Boolean {
        return getEncryptedPrefs(context).contains(MASTER_PASSWORD_KEY)
    }

    /**
     * Simple hash function (use BCrypt/Argon2 in production)
     */
    private fun hashPassword(password: String): String {
        return password.hashCode().toString()
    }

    /**
     * Clear all stored data (for logout/reset)
     */
    fun clearAll(context: Context) {
        getEncryptedPrefs(context).edit().clear().apply()
    }
}