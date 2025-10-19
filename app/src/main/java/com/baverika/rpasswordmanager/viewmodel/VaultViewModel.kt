package com.baverika.rpasswordmanager.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baverika.rpasswordmanager.data.model.Credential
import com.baverika.rpasswordmanager.data.repository.CredentialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VaultViewModel(private val repository: CredentialRepository) : ViewModel() {

    private val _credentials = MutableStateFlow<List<Credential>>(emptyList())
    val credentials: StateFlow<List<Credential>> = _credentials.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadCredentials()
    }

    private fun loadCredentials() {
        viewModelScope.launch {
            _isLoading.value = true
            repository.allCredentials.collect { credentialList ->
                _credentials.value = credentialList
                _isLoading.value = false
            }
        }
    }

    fun deleteCredential(credential: Credential) {
        viewModelScope.launch {
            repository.deleteCredential(credential)
        }
    }

    fun deleteCredentialById(id: Int) {
        viewModelScope.launch {
            repository.deleteCredentialById(id)
        }
    }
}