package com.baverika.rpasswordmanager.ui

import android.os.Bundle
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.baverika.rpasswordmanager.databinding.ActivitySettingsBinding
import com.baverika.rpasswordmanager.util.BiometricAuthManager
import com.baverika.rpasswordmanager.util.BiometricStatus
import com.baverika.rpasswordmanager.util.ProductionCryptoManager
import com.baverika.rpasswordmanager.util.ProductionPreferenceManager
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var preferenceManager: ProductionPreferenceManager
    private lateinit var biometricManager: BiometricAuthManager
    private lateinit var cryptoManager: ProductionCryptoManager
    private var isProgrammaticChange = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Block screen capture if enabled
        applyScreenCapturePolicy()

        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initializeManagers()
        setupToolbar()
        setupSecuritySettings()
        setupAppearanceSettings()
        showEncryptionStatus()
    }

    private fun applyScreenCapturePolicy() {
        try {
            val prefs = ProductionPreferenceManager(this)
            if (prefs.isScreenCaptureBlocked()) {
                window.setFlags(
                    WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE
                )
            }
        } catch (e: Exception) {
            // Continue without screen capture blocking
        }
    }

    private fun initializeManagers() {
        preferenceManager = ProductionPreferenceManager(this)
        biometricManager = BiometricAuthManager(this)
        cryptoManager = ProductionCryptoManager()

        // Initialize encryption keys
        try {
            cryptoManager.initializeKeys()
        } catch (e: Exception) {
            Toast.makeText(this, "Warning: Encryption initialization failed", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Settings"
        }
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupSecuritySettings() {
        setupBiometric()
        setupAutoLock()
        setupScreenCapture()
        setupAutoLogout()
    }

    private fun setupBiometric() {
        val status = biometricManager.canAuthenticateWithBiometric()

        when (status) {
            BiometricStatus.READY -> {
                binding.switchBiometric.isEnabled = true
                isProgrammaticChange = true
                binding.switchBiometric.isChecked = preferenceManager.isBiometricEnabled()
                isProgrammaticChange = false

                binding.switchBiometric.setOnCheckedChangeListener { _, isChecked ->
                    if (!isProgrammaticChange) {
                        handleBiometricToggle(isChecked)
                    }
                }
            }
            BiometricStatus.NOT_ENROLLED -> {
                binding.switchBiometric.isEnabled = false
                binding.tvBiometricInfo.text = "Please enroll biometric in device settings"
            }
            BiometricStatus.NO_HARDWARE -> {
                binding.switchBiometric.isEnabled = false
                binding.tvBiometricInfo.text = "Biometric hardware not available"
            }
            else -> {
                binding.switchBiometric.isEnabled = false
                binding.tvBiometricInfo.text = status.message
            }
        }
    }

    private fun handleBiometricToggle(isChecked: Boolean) {
        if (isChecked) {
            showBiometricPromptToEnable()
        } else {
            disableBiometric()
        }
    }

    private fun showBiometricPromptToEnable() {
        biometricManager.authenticate(
            activity = this,
            title = "Enable Biometric",
            subtitle = "Verify your identity",
            description = "Authenticate to enable biometric login",
            negativeButtonText = "Cancel",
            onSuccess = {
                lifecycleScope.launch {
                    try {
                        // Enable biometric
                        preferenceManager.setBiometricEnabled(true)

                        runOnUiThread {
                            isProgrammaticChange = true
                            binding.switchBiometric.isChecked = true
                            isProgrammaticChange = false
                            Toast.makeText(
                                this@SettingsActivity,
                                "Biometric authentication enabled",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            revertBiometricToggle()
                            Toast.makeText(
                                this@SettingsActivity,
                                "Failed to enable: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            },
            onError = { errorCode, _ ->
                runOnUiThread {
                    revertBiometricToggle()
                    if (errorCode != 13) { // Not user cancelled
                        Toast.makeText(
                            this,
                            "Authentication failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onFailed = {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Biometric not recognized, try again",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun disableBiometric() {
        preferenceManager.setBiometricEnabled(false)
        Toast.makeText(this, "Biometric authentication disabled", Toast.LENGTH_SHORT).show()
    }

    private fun revertBiometricToggle() {
        isProgrammaticChange = true
        binding.switchBiometric.isChecked = false
        isProgrammaticChange = false
    }

    private fun setupAutoLock() {
        val options = arrayOf("1 minute", "5 minutes", "15 minutes", "30 minutes", "Never")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerAutoLock.adapter = adapter

        val timeout = preferenceManager.getAutoLockTimeout()
        val position = when (timeout) {
            1 -> 0
            5 -> 1
            15 -> 2
            30 -> 3
            else -> 4 // Never
        }
        binding.spinnerAutoLock.setSelection(position)
    }

    private fun setupScreenCapture() {
        binding.switchScreenCapture.isChecked = preferenceManager.isScreenCaptureBlocked()
        binding.switchScreenCapture.setOnCheckedChangeListener { _, isChecked ->
            preferenceManager.setScreenCaptureBlocked(isChecked)
            Toast.makeText(
                this,
                "Restart app to apply screen capture settings",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setupAutoLogout() {
        binding.switchAutoLogout.isChecked = preferenceManager.isAutoLogoutEnabled()
        binding.switchAutoLogout.setOnCheckedChangeListener { _, isChecked ->
            preferenceManager.setAutoLogoutEnabled(isChecked)
        }
    }

    private fun setupAppearanceSettings() {
        binding.switchDarkMode.isChecked = preferenceManager.isDarkModeEnabled()
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            preferenceManager.setDarkMode(isChecked)
            Toast.makeText(this, "Restart app to apply theme", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showEncryptionStatus() {
        if (preferenceManager.isUsingEncryption()) {
            binding.tvEncryptionStatus.text = "🔒 Encrypted Storage: Active"
            binding.tvEncryptionStatus.setTextColor(getColor(android.R.color.holo_green_dark))
        } else {
            binding.tvEncryptionStatus.text = "⚠️ Encrypted Storage: Unavailable (Fallback Mode)"
            binding.tvEncryptionStatus.setTextColor(getColor(android.R.color.holo_orange_dark))
        }
    }

    override fun onPause() {
        super.onPause()
        saveAutoLockTimeout()
        preferenceManager.updateLastActiveTime()
    }

    private fun saveAutoLockTimeout() {
        val timeout = when (binding.spinnerAutoLock.selectedItemPosition) {
            0 -> 1
            1 -> 5
            2 -> 15
            3 -> 30
            else -> 0 // Never
        }
        preferenceManager.setAutoLockTimeout(timeout)
    }
}