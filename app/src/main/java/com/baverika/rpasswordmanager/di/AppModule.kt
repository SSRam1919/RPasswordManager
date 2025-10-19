package com.baverika.rpasswordmanager.di

import android.content.Context
import com.baverika.rpasswordmanager.data.databases.AppDatabase
import com.baverika.rpasswordmanager.data.repository.CredentialRepository
import com.baverika.rpasswordmanager.viewmodel.AddEditViewModel
import com.baverika.rpasswordmanager.viewmodel.VaultViewModel

/**
 * Simple Dependency Injection module
 * Provides ViewModels and manages database lifecycle
 */
object AppModule {

    private var database: AppDatabase? = null
    private var repository: CredentialRepository? = null

    /**
     * Initialize the encrypted database with master password
     * Called after user authentication (login or setup)
     */
    fun initializeDatabase(context: Context, masterPassword: String) {
        if (database == null) {
            database = AppDatabase.getDatabase(context, masterPassword)
            repository = CredentialRepository(database!!.credentialDao())
        }
    }

    /**
     * Check if database is initialized
     */
    fun isDatabaseInitialized(): Boolean {
        return database != null && repository != null
    }

    /**
     * Provide VaultViewModel
     */
    fun provideVaultViewModel(): VaultViewModel {
        checkDatabaseInitialized()
        return VaultViewModel(repository!!)
    }

    /**
     * Provide AddEditViewModel
     */
    fun provideAddEditViewModel(): AddEditViewModel {
        checkDatabaseInitialized()
        return AddEditViewModel(repository!!)
    }

    /**
     * Close database and clear references
     * Call this on logout
     */
    fun closeDatabase() {
        AppDatabase.closeDatabase()
        database = null
        repository = null
    }

    /**
     * Safety check to ensure database is initialized
     */
    private fun checkDatabaseInitialized() {
        if (!isDatabaseInitialized()) {
            throw IllegalStateException(
                "Database not initialized. Call initializeDatabase() first."
            )
        }
    }
}