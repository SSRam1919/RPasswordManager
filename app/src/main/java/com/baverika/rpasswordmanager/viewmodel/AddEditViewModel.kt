package com.baverika.rpasswordmanager.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baverika.rpasswordmanager.data.model.Credential
import com.baverika.rpasswordmanager.data.repository.CredentialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CredentialFormState(
    val siteName: String = "",
    val username: String = "",
    val password: String = "",
    val notes: String = "",
    val siteNameError: String? = null,
    val usernameError: String? = null,
    val passwordError: String? = null
)

class AddEditViewModel(private val repository: CredentialRepository) : ViewModel() {

    private val _formState = MutableStateFlow(CredentialFormState())
    val formState: StateFlow<CredentialFormState> = _formState.asStateFlow()

    private val _saveSuccess = MutableStateFlow(false)
    val saveSuccess: StateFlow<Boolean> = _saveSuccess.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var currentCredentialId: Int? = null

    fun loadCredential(id: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            val credential = repository.getCredentialById(id)
            credential?.let {
                currentCredentialId = it.id
                _formState.value = CredentialFormState(
                    siteName = it.siteName,
                    username = it.username,
                    password = it.password,
                    notes = it.notes
                )
            }
            _isLoading.value = false
        }
    }

    fun updateSiteName(value: String) {
        _formState.value = _formState.value.copy(
            siteName = value,
            siteNameError = null
        )
    }

    fun updateUsername(value: String) {
        _formState.value = _formState.value.copy(
            username = value,
            usernameError = null
        )
    }

    fun updatePassword(value: String) {
        _formState.value = _formState.value.copy(
            password = value,
            passwordError = null
        )
    }

    fun updateNotes(value: String) {
        _formState.value = _formState.value.copy(notes = value)
    }

    fun saveCredential() {
        val state = _formState.value

        // Validate inputs
        var hasError = false

        if (state.siteName.isBlank()) {
            _formState.value = state.copy(siteNameError = "Site name is required")
            hasError = true
        }

        if (state.username.isBlank()) {
            _formState.value = state.copy(usernameError = "Username/Email is required")
            hasError = true
        }

        if (state.password.isBlank()) {
            _formState.value = state.copy(passwordError = "Password is required")
            hasError = true
        }

        if (hasError) return

        viewModelScope.launch {
            _isLoading.value = true

            val credential = Credential(
                id = currentCredentialId ?: 0,
                siteName = state.siteName.trim(),
                username = state.username.trim(),
                password = state.password,
                notes = state.notes.trim()
            )

            if (currentCredentialId != null) {
                repository.updateCredential(credential)
            } else {
                repository.insertCredential(credential)
            }

            _isLoading.value = false
            _saveSuccess.value = true
        }
    }

    fun resetSaveSuccess() {
        _saveSuccess.value = false
    }

    fun resetForm() {
        _formState.value = CredentialFormState()
        currentCredentialId = null
    }
}