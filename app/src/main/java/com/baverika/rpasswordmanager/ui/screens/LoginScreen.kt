package com.baverika.rpasswordmanager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.baverika.rpasswordmanager.ui.viewmodel.MasterPasswordViewModel
import com.baverika.rpasswordmanager.util.BiometricAuthManager
//import com.baverika.rpasswordmanager.viewmodel.MasterPasswordViewModel

@Composable
fun LoginScreen(
    viewModel: MasterPasswordViewModel,
    onNavigateToVault: (masterPassword: String) -> Unit
) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val loginSuccess by viewModel.loginSuccess.collectAsState()
    val viewModelError by viewModel.errorMessage.collectAsState()

    // Check if biometric is available and enabled
    val isBiometricAvailable = remember {
        BiometricAuthManager.isBiometricAvailable(context)
    }
    val isBiometricEnabled = remember {
        BiometricAuthManager.isBiometricEnabled(context)
    }

    // Auto-trigger biometric on screen load if enabled
    LaunchedEffect(Unit) {
        if (isBiometricAvailable && isBiometricEnabled) {
            val activity = context as? FragmentActivity
            activity?.let {
                BiometricAuthManager.showBiometricPrompt(
                    activity = it,
                    onSuccess = { masterPassword ->
                        isLoading = true
                        viewModel.verifyMasterPassword(masterPassword)
                    },
                    onError = { error ->
                        errorMessage = error
                    }
                )
            }
        }
    }

    // Navigate to Vault if login successful
    LaunchedEffect(loginSuccess) {
        if (loginSuccess) {
            isLoading = false
            onNavigateToVault(password)
            viewModel.resetLoginSuccess()
        }
    }

    // Update error message from ViewModel
    LaunchedEffect(viewModelError) {
        if (viewModelError.isNotEmpty()) {
            errorMessage = viewModelError
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Enter Master Password",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Unlock your vault",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                errorMessage = ""
                viewModel.resetError()
            },
            label = { Text("Master Password") },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isLoading,
            isError = errorMessage.isNotEmpty()
        )

        if (errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (password.isBlank()) {
                    errorMessage = "Please enter your password"
                } else {
                    isLoading = true
                    viewModel.verifyMasterPassword(password)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("Login", style = MaterialTheme.typography.bodyLarge)
            }
        }

        // Show biometric button only if available and enabled
        if (isBiometricAvailable && isBiometricEnabled) {
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    val activity = context as? FragmentActivity
                    if (activity != null) {
                        BiometricAuthManager.showBiometricPrompt(
                            activity = activity,
                            onSuccess = { masterPassword ->
                                isLoading = true
                                password = masterPassword
                                viewModel.verifyMasterPassword(masterPassword)
                            },
                            onError = { error ->
                                errorMessage = error
                            }
                        )
                    } else {
                        errorMessage = "Biometric authentication not available"
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isLoading
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = "Biometric",
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Use Biometric", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}