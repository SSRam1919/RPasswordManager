package com.baverika.rpasswordmanager

import android.os.Bundle
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.baverika.rpasswordmanager.di.AppModule
import com.baverika.rpasswordmanager.ui.screens.*
import com.baverika.rpasswordmanager.ui.theme.PasswordManagerTheme
import com.baverika.rpasswordmanager.viewmodel.MasterPasswordViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PasswordManagerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val context = LocalContext.current

                    // ViewModel for master password (expects Application)
                    val masterPasswordViewModel = remember {
                        MasterPasswordViewModel(context.applicationContext as Application)
                    }

                    NavHost(
                        navController = navController,
                        startDestination = "splash"
                    ) {
                        composable("splash") {
                            SplashScreen(
                                onNavigateToSetup = {
                                    navController.navigate("setup") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                },
                                onNavigateToLogin = {
                                    navController.navigate("login") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("setup") {
                            MasterPasswordSetupScreen(
                                viewModel = masterPasswordViewModel,
                                onNavigateToVault = { masterPassword: String ->
                                    // Initialize encrypted database with master password
                                    AppModule.initializeDatabase(context, masterPassword)
                                    navController.navigate("vault") {
                                        popUpTo("setup") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("login") {
                            LoginScreen(
                                viewModel = masterPasswordViewModel,
                                onNavigateToVault = { masterPassword: String ->
                                    AppModule.initializeDatabase(context, masterPassword)
                                    navController.navigate("vault") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("vault") {
                            VaultScreen(
                                onNavigateToAdd = {
                                    navController.navigate("add_edit/new/-1")
                                },
                                onNavigateToEdit = { id ->
                                    navController.navigate("add_edit/edit/$id")
                                },
                                onNavigateToSettings = {
                                    navController.navigate("settings")
                                }
                            )
                        }

                        composable("add_edit/{mode}/{id}") { backStackEntry ->
                            val mode = backStackEntry.arguments?.getString("mode") ?: "new"
                            val id = backStackEntry.arguments?.getString("id")?.toIntOrNull() ?: -1

                            AddEditCredentialScreen(
                                mode = mode,
                                credentialId = id,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
