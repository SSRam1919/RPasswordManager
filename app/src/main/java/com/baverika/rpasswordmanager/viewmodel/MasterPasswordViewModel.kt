package com.baverika.rpasswordmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.baverika.rpasswordmanager.data.repository.CredentialRepository
import kotlinx.coroutines.launch
import java.security.MessageDigest
import android.util.Base64

/**
 * ViewModel to handle master password updates.
 * - reEncryptAllCredentials is called to move stored credentials from oldPassword -> newPassword
 * - after success we store a master-password hash in EncryptedSharedPreferences
 */
class MasterPasswordViewModel(
    application: Application,
    private val repository: CredentialRepository
) : AndroidViewModel(application) {

    companion object {
        private const val PREFS_NAME = "secure_prefs"
        private const val MASTER_PASSWORD_HASH_KEY = "master_password_hash"
    }

    private val context = getApplication<Application>().applicationContext

    private fun getEncryptedPrefs() =
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

    private fun hashPassword(password: String): String {
        // simple SHA-256 hash; you can replace with Argon2 / Bcrypt in production
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(password.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    /**
     * Update master password: re-encrypt all credentials and store new master hash.
     *
     * onSuccess / onError callbacks run on the main thread because we use viewModelScope.
     */
    fun updateMasterPassword(oldPassword: String, newPassword: String, onSuccess: (() -> Unit)? = null, onError: ((Throwable) -> Unit)? = null) {
        viewModelScope.launch {
            try {
                // Re-encrypt all entry passwords using repository helper
                repository.reEncryptAllCredentials(context, oldPassword, newPassword)

                // Save new master password hash to EncryptedSharedPreferences
                val prefs = getEncryptedPrefs()
                val hashed = hashPassword(newPassword)
                prefs.edit().putString(MASTER_PASSWORD_HASH_KEY, hashed).apply()

                onSuccess?.invoke()
            } catch (t: Throwable) {
                t.printStackTrace()
                onError?.invoke(t)
            }
        }
    }

    /**
     * Validate a given password against the stored hash.
     */
    fun isMasterPasswordValid(candidate: String): Boolean {
        val prefs = getEncryptedPrefs()
        val stored = prefs.getString(MASTER_PASSWORD_HASH_KEY, null) ?: return false
        return stored == hashPassword(candidate)
    }
}
