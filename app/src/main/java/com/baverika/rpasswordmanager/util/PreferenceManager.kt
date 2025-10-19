package com.rpasswordmanager.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class PreferenceManager(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences: SharedPreferences = try {
        EncryptedSharedPreferences.create(
            context,
            "r_password_manager_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        // Fallback to regular SharedPreferences if EncryptedSharedPreferences fails
        context.getSharedPreferences("r_password_manager_prefs", Context.MODE_PRIVATE)
    }

    companion object {
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_MASTER_PASSWORD_HASH = "master_password_hash"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_ENCRYPTED_MASTER_PASSWORD = "encrypted_master_password"
        private const val KEY_AUTO_LOCK_TIMEOUT = "auto_lock_timeout"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_AUTO_SHOW_BIOMETRIC = "auto_show_biometric"
        private const val KEY_LAST_ACTIVE_TIME = "last_active_time"
    }

    // Login status
    fun isLoggedIn(): Boolean {
        return sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    fun setLoggedIn(isLoggedIn: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply()
    }

    // Master password hash
    fun getMasterPasswordHash(): String? {
        return sharedPreferences.getString(KEY_MASTER_PASSWORD_HASH, null)
    }

    fun setMasterPasswordHash(hash: String) {
        sharedPreferences.edit().putString(KEY_MASTER_PASSWORD_HASH, hash).apply()
    }

    // Biometric authentication
    fun isBiometricEnabled(): Boolean {
        return sharedPreferences.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        if (!enabled) {
            // Clear encrypted master password when disabling biometric
            clearEncryptedMasterPassword()
        }
    }

    // Encrypted master password for biometric authentication
    fun getEncryptedMasterPassword(): String? {
        return sharedPreferences.getString(KEY_ENCRYPTED_MASTER_PASSWORD, null)
    }

    fun setEncryptedMasterPassword(encrypted: String) {
        sharedPreferences.edit().putString(KEY_ENCRYPTED_MASTER_PASSWORD, encrypted).apply()
    }

    fun clearEncryptedMasterPassword() {
        sharedPreferences.edit().remove(KEY_ENCRYPTED_MASTER_PASSWORD).apply()
    }

    // Auto-lock timeout (in minutes)
    fun getAutoLockTimeout(): Int {
        return sharedPreferences.getInt(KEY_AUTO_LOCK_TIMEOUT, 5) // default 5 minutes
    }

    fun setAutoLockTimeout(minutes: Int) {
        sharedPreferences.edit().putInt(KEY_AUTO_LOCK_TIMEOUT, minutes).apply()
    }

    // Dark mode
    fun isDarkModeEnabled(): Boolean {
        return sharedPreferences.getBoolean(KEY_DARK_MODE, false)
    }

    fun setDarkMode(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    // Auto-show biometric
    fun isAutoShowBiometric(): Boolean {
        return sharedPreferences.getBoolean(KEY_AUTO_SHOW_BIOMETRIC, true)
    }

    fun setAutoShowBiometric(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_AUTO_SHOW_BIOMETRIC, enabled).apply()
    }

    // Last active time for auto-lock
    fun getLastActiveTime(): Long {
        return sharedPreferences.getLong(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis())
    }

    fun setLastActiveTime(time: Long) {
        sharedPreferences.edit().putLong(KEY_LAST_ACTIVE_TIME, time).apply()
    }

    // Clear all preferences (for logout)
    fun clearAll() {
        sharedPreferences.edit().clear().apply()
    }

    // Clear session data but keep settings
    fun clearSession() {
        sharedPreferences.edit().apply {
            remove(KEY_IS_LOGGED_IN)
            remove(KEY_ENCRYPTED_MASTER_PASSWORD)
            remove(KEY_LAST_ACTIVE_TIME)
            apply()
        }
    }
}