package com.baverika.rpasswordmanager.util

import android.content.Context

/**
 * Manages auto-lock timer functionality
 */
object AutoLockManager {

    private const val AUTO_LOCK_PREFS = "auto_lock_prefs"
    private const val AUTO_LOCK_ENABLED_KEY = "auto_lock_enabled"
    private const val AUTO_LOCK_TIMEOUT_KEY = "auto_lock_timeout"
    private const val LAST_ACTIVE_TIME_KEY = "last_active_time"

    // Timeout options in milliseconds
    const val TIMEOUT_IMMEDIATE = 0L
    const val TIMEOUT_30_SECONDS = 30_000L
    const val TIMEOUT_1_MINUTE = 60_000L
    const val TIMEOUT_5_MINUTES = 300_000L
    const val TIMEOUT_15_MINUTES = 900_000L
    const val TIMEOUT_NEVER = -1L

    /**
     * Check if auto-lock is enabled
     */
    fun isAutoLockEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(AUTO_LOCK_PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean(AUTO_LOCK_ENABLED_KEY, true) // Enabled by default
    }

    /**
     * Enable/disable auto-lock
     */
    fun setAutoLockEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(AUTO_LOCK_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AUTO_LOCK_ENABLED_KEY, enabled).apply()
    }

    /**
     * Get auto-lock timeout in milliseconds
     */
    fun getAutoLockTimeout(context: Context): Long {
        val prefs = context.getSharedPreferences(AUTO_LOCK_PREFS, Context.MODE_PRIVATE)
        return prefs.getLong(AUTO_LOCK_TIMEOUT_KEY, TIMEOUT_1_MINUTE) // Default 1 minute
    }

    /**
     * Set auto-lock timeout
     */
    fun setAutoLockTimeout(context: Context, timeout: Long) {
        val prefs = context.getSharedPreferences(AUTO_LOCK_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putLong(AUTO_LOCK_TIMEOUT_KEY, timeout).apply()
    }

    /**
     * Update last active time (call when user interacts with app)
     */
    fun updateLastActiveTime(context: Context) {
        val prefs = context.getSharedPreferences(AUTO_LOCK_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putLong(LAST_ACTIVE_TIME_KEY, System.currentTimeMillis()).apply()
    }

    /**
     * Check if app should be locked based on inactivity
     */
    fun shouldLock(context: Context): Boolean {
        if (!isAutoLockEnabled(context)) return false

        val timeout = getAutoLockTimeout(context)
        if (timeout == TIMEOUT_NEVER) return false
        if (timeout == TIMEOUT_IMMEDIATE) return true

        val prefs = context.getSharedPreferences(AUTO_LOCK_PREFS, Context.MODE_PRIVATE)
        val lastActiveTime = prefs.getLong(LAST_ACTIVE_TIME_KEY, System.currentTimeMillis())
        val currentTime = System.currentTimeMillis()
        val inactiveTime = currentTime - lastActiveTime

        return inactiveTime >= timeout
    }

    /**
     * Clear last active time (call on logout)
     */
    fun clearLastActiveTime(context: Context) {
        val prefs = context.getSharedPreferences(AUTO_LOCK_PREFS, Context.MODE_PRIVATE)
        prefs.edit().remove(LAST_ACTIVE_TIME_KEY).apply()
    }

    /**
     * Get timeout display name
     */
    fun getTimeoutDisplayName(timeout: Long): String {
        return when (timeout) {
            TIMEOUT_IMMEDIATE -> "Immediately"
            TIMEOUT_30_SECONDS -> "30 seconds"
            TIMEOUT_1_MINUTE -> "1 minute"
            TIMEOUT_5_MINUTES -> "5 minutes"
            TIMEOUT_15_MINUTES -> "15 minutes"
            TIMEOUT_NEVER -> "Never"
            else -> "1 minute"
        }
    }
}