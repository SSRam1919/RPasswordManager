package com.baverika.rpasswordmanager.util

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.baverika.rpasswordmanager.util.EncryptionManager

/**
 * Manages biometric authentication (fingerprint/face)
 */
object BiometricAuthManager {

    private const val BIOMETRIC_ENABLED_KEY = "biometric_enabled"
    private const val ENCRYPTED_PASSWORD_KEY = "encrypted_master_password"

    /**
     * Check if device supports biometric authentication
     */
    fun isBiometricAvailable(context: Context): Boolean {
        val biometricManager = BiometricManager.from(context)
        return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> true
            else -> false
        }
    }

    /**
     * Check if biometric is enabled by user
     */
    fun isBiometricEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean(BIOMETRIC_ENABLED_KEY, false)
    }

    /**
     * Enable biometric authentication and store encrypted password
     */
    fun enableBiometric(context: Context, masterPassword: String) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

        // Store encrypted master password
        val encryptedPassword = encryptPassword(masterPassword)
        prefs.edit()
            .putBoolean(BIOMETRIC_ENABLED_KEY, true)
            .putString(ENCRYPTED_PASSWORD_KEY, encryptedPassword)
            .apply()
    }

    /**
     * Disable biometric authentication and clear stored password
     */
    fun disableBiometric(context: Context) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(BIOMETRIC_ENABLED_KEY, false)
            .remove(ENCRYPTED_PASSWORD_KEY)
            .apply()
    }

    /**
     * Get stored master password (after successful biometric auth)
     */
    fun getStoredPassword(context: Context): String? {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val encryptedPassword = prefs.getString(ENCRYPTED_PASSWORD_KEY, null) ?: return null
        return decryptPassword(encryptedPassword)
    }

    /**
     * Show biometric prompt
     */
    fun showBiometricPrompt(
        activity: FragmentActivity,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)

        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    // Get stored password after successful auth
                    val password = getStoredPassword(activity)
                    if (password != null) {
                        onSuccess(password)
                    } else {
                        onError("Failed to retrieve password")
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Authentication failed")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock SecureVault")
            .setSubtitle("Use your fingerprint or face to unlock")
            .setNegativeButtonText("Use Password")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    /**
     * Simple encryption for demo (use proper encryption in production)
     */
    private fun encryptPassword(password: String): String {
        // In production, use Android KeyStore + AES encryption
        // For now, using base64 encoding (NOT SECURE - placeholder)
        return android.util.Base64.encodeToString(
            password.toByteArray(),
            android.util.Base64.DEFAULT
        )
    }

    /**
     * Simple decryption for demo
     */
    private fun decryptPassword(encrypted: String): String {
        return String(
            android.util.Base64.decode(encrypted, android.util.Base64.DEFAULT)
        )
    }
}