package com.baverika.rpasswordmanager.data.repository

import com.baverika.rpasswordmanager.data.dao.CredentialDao
import com.baverika.rpasswordmanager.data.model.Credential
import kotlinx.coroutines.flow.Flow
import com.baverika.rpasswordmanager.util.EncryptionUtil
import kotlinx.coroutines.flow.first


class CredentialRepository(private val credentialDao: CredentialDao) {
    val allCredentials: Flow<List<Credential>> = credentialDao.getAllCredentials()

    suspend fun getCredentialById(id: Int): Credential? {
        return credentialDao.getCredentialById(id)
    }

    suspend fun insertCredential(credential: Credential): Long {
        return credentialDao.insertCredential(credential)
    }

    suspend fun updateCredential(credential: Credential) {
        credentialDao.updateCredential(credential)
    }

    suspend fun deleteCredential(credential: Credential) {
        credentialDao.deleteCredential(credential)
    }

    suspend fun deleteCredentialById(id: Int) {
        credentialDao.deleteCredentialById(id)
    }

    suspend fun getCredentialCount(): Int {
        return credentialDao.getCredentialCount()
    }

    suspend fun reEncryptAllCredentials(context: android.content.Context, oldPassword: String, newPassword: String) {
        // collect the current list once
        val credentials = credentialDao.getAllCredentials().first()
        credentials.forEach { credential ->
            try {
                // decrypt with old password (if password stored encrypted previously)
                val plain = EncryptionUtil.decrypt(context, credential.password, oldPassword)
                // re-encrypt with the new password
                val reEnc = EncryptionUtil.encrypt(context, plain, newPassword)
                val updated = credential.copy(password = reEnc, updatedAt = System.currentTimeMillis())
                credentialDao.updateCredential(updated)
            } catch (e: Exception) {
                // If decryption fails for an entry, log and continue (do not stop all)
                // You might want to collect failures and notify user.
                e.printStackTrace()
            }
        }
    }
}
