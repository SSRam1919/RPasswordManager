package com.baverika.rpasswordmanager.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Production-ready preference manager using EncryptedSharedPreferences
 * Falls back to regular SharedPreferences if encryption fails
 */
class ProductionPreferenceManager(context: Context) {

    private val sharedPreferences: SharedPreferences
    private val isEncrypted: Boolean

    init {
        // Try to create EncryptedSharedPreferences
        val (prefs, encrypted) = createSecurePreferences(context)
        sharedPreferences = prefs
        isEncrypted = encrypted
    }

    private fun createSecurePreferences(context: Context): Pair<SharedPreferences, Boolean> {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            val prefs = EncryptedSharedPreferences.create(
                context,
                "r_password_secure_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            Pair(prefs, true)
        } catch (e: Exception) {
            // Fallback to regular SharedPreferences
            val prefs = context.getSharedPreferences(
                "r_password_prefs_fallback",
                Context.MODE_PRIVATE
            )
            Pair(prefs, false)
        }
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
        private const val KEY_FAILED_LOGIN_ATTEMPTS = "failed_login_attempts"
        private const val KEY_LOCK_UNTIL_TIME = "lock_until_time"
        private const val KEY_SCREEN_CAPTURE_BLOCKED = "screen_capture_blocked"
        private const val KEY_AUTO_LOGOUT_ENABLED = "auto_logout_enabled"
    }

    fun isUsingEncryption(): Boolean = isEncrypted

    // === Authentication ===

    fun isLoggedIn(): Boolean =
        sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false)

    fun setLoggedIn(isLoggedIn: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply()
        if (isLoggedIn) {
            resetFailedLoginAttempts()
            updateLastActiveTime()
        }
    }

    fun getMasterPasswordHash(): String? =
        sharedPreferences.getString(KEY_MASTER_PASSWORD_HASH, null)

    fun setMasterPasswordHash(hash: String) {
        sharedPreferences.edit().putString(KEY_MASTER_PASSWORD_HASH, hash).apply()
    }

    // === Biometric ===

    fun isBiometricEnabled(): Boolean =
        sharedPreferences.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricEnabled(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        if (!enabled) {
            clearEncryptedMasterPassword()
        }
    }

    fun getEncryptedMasterPassword(): String? =
        sharedPreferences.getString(KEY_ENCRYPTED_MASTER_PASSWORD, null)

    fun setEncryptedMasterPassword(encrypted: String) {
        sharedPreferences.edit().putString(KEY_ENCRYPTED_MASTER_PASSWORD, encrypted).apply()
    }

    fun clearEncryptedMasterPassword() {
        sharedPreferences.edit().remove(KEY_ENCRYPTED_MASTER_PASSWORD).apply()
    }

    fun isAutoShowBiometric(): Boolean =
        sharedPreferences.getBoolean(KEY_AUTO_SHOW_BIOMETRIC, true)

    fun setAutoShowBiometric(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_AUTO_SHOW_BIOMETRIC, enabled).apply()
    }

    // === Security Settings ===

    fun getAutoLockTimeout(): Int =
        sharedPreferences.getInt(KEY_AUTO_LOCK_TIMEOUT, 5)

    fun setAutoLockTimeout(minutes: Int) {
        sharedPreferences.edit().putInt(KEY_AUTO_LOCK_TIMEOUT, minutes).apply()
    }

    fun isScreenCaptureBlocked(): Boolean =
        sharedPreferences.getBoolean(KEY_SCREEN_CAPTURE_BLOCKED, true)

    fun setScreenCaptureBlocked(blocked: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_SCREEN_CAPTURE_BLOCKED, blocked).apply()
    }

    fun isAutoLogoutEnabled(): Boolean =
        sharedPreferences.getBoolean(KEY_AUTO_LOGOUT_ENABLED, true)

    fun setAutoLogoutEnabled(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_AUTO_LOGOUT_ENABLED, enabled).apply()
    }

    // === Activity Tracking ===

    fun getLastActiveTime(): Long =
        sharedPreferences.getLong(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis())

    fun updateLastActiveTime() {
        sharedPreferences.edit().putLong(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis()).apply()
    }

    fun shouldAutoLock(): Boolean {
        if (!isAutoLogoutEnabled()) return false

        val lastActive = getLastActiveTime()
        val timeout = getAutoLockTimeout() * 60 * 1000L // Convert to milliseconds
        val elapsed = System.currentTimeMillis() - lastActive

        return elapsed > timeout
    }

    // === Failed Login Attempts ===

    fun getFailedLoginAttempts(): Int =
        sharedPreferences.getInt(KEY_FAILED_LOGIN_ATTEMPTS, 0)

    fun incrementFailedLoginAttempts() {
        val current = getFailedLoginAttempts()
        sharedPreferences.edit().putInt(KEY_FAILED_LOGIN_ATTEMPTS, current + 1).apply()

        // Lock account after 5 failed attempts
        if (current + 1 >= 5) {
            lockAccountTemporarily()
        }
    }

    fun resetFailedLoginAttempts() {
        sharedPreferences.edit().putInt(KEY_FAILED_LOGIN_ATTEMPTS, 0).apply()
        clearAccountLock()
    }

    private fun lockAccountTemporarily() {
        // Lock for 30 minutes
        val lockUntil = System.currentTimeMillis() + (30 * 60 * 1000L)
        sharedPreferences.edit().putLong(KEY_LOCK_UNTIL_TIME, lockUntil).apply()
    }

    fun isAccountLocked(): Boolean {
        val lockUntil = sharedPreferences.getLong(KEY_LOCK_UNTIL_TIME, 0L)
        return System.currentTimeMillis() < lockUntil
    }

    fun getRemainingLockTime(): Long {
        val lockUntil = sharedPreferences.getLong(KEY_LOCK_UNTIL_TIME, 0L)
        val remaining = lockUntil - System.currentTimeMillis()
        return if (remaining > 0) remaining else 0L
    }

    private fun clearAccountLock() {
        sharedPreferences.edit().remove(KEY_LOCK_UNTIL_TIME).apply()
    }

    // === Appearance ===

    fun isDarkModeEnabled(): Boolean =
        sharedPreferences.getBoolean(KEY_DARK_MODE, false)

    fun setDarkMode(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    // === Data Management ===

    fun clearAll() {
        sharedPreferences.edit().clear().apply()
    }

    fun clearSession() {
        sharedPreferences.edit().apply {
            remove(KEY_IS_LOGGED_IN)
            remove(KEY_ENCRYPTED_MASTER_PASSWORD)
            remove(KEY_LAST_ACTIVE_TIME)
            apply()
        }
    }

    fun logout() {
        clearSession()
        resetFailedLoginAttempts()
    }
}