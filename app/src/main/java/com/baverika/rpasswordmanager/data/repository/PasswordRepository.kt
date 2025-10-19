package com.baverika.rpasswordmanager.data.repository

import com.baverika.rpasswordmanager.data.dao.PasswordDao
import com.baverika.rpasswordmanager.data.model.PasswordItem
import com.baverika.rpasswordmanager.util.EncryptionUtil

class PasswordRepository(private val passwordDao: PasswordDao) {

    suspend fun getAllPasswords(): List<PasswordItem> {
        return passwordDao.getAllPasswords()
    }

    suspend fun insertPassword(password: PasswordItem) {
        passwordDao.insertPassword(password)
    }

    suspend fun updatePassword(password: PasswordItem) {
        passwordDao.updatePassword(password)
    }

    // 🔥 New function for re-encrypting all passwords
    suspend fun reEncryptAllPasswords(oldKey: String, newKey: String) {
        val passwords = passwordDao.getAllPasswords()
        passwords.forEach { item ->
            val decrypted = EncryptionUtil.decrypt(item.password, oldKey)
            val reEncrypted = EncryptionUtil.encrypt(decrypted, newKey)
            val updatedItem = item.copy(password = reEncrypted)
            passwordDao.updatePassword(updatedItem)
        }
    }
}
