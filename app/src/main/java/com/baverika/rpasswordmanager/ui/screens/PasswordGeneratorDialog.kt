package com.baverika.rpasswordmanager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.random.Random

@Composable
fun PasswordGeneratorDialog(
    onDismiss: () -> Unit,
    onPasswordGenerated: (String) -> Unit
) {
    var passwordLength by remember { mutableFloatStateOf(12f) }
    var includeUppercase by remember { mutableStateOf(true) }
    var includeNumbers by remember { mutableStateOf(true) }
    var includeSymbols by remember { mutableStateOf(true) }
    var generatedPassword by remember { mutableStateOf("") }

    fun generatePassword(): String {
        val lowercase = "abcdefghijklmnopqrstuvwxyz"
        val uppercase = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val numbers = "0123456789"
        val symbols = "!@#$%^&*()_+-"

        var charset = lowercase
        if (includeUppercase) charset += uppercase
        if (includeNumbers) charset += numbers
        if (includeSymbols) charset += symbols

        return (1..passwordLength.toInt())
            .map { charset[Random.nextInt(charset.length)] }
            .joinToString("")
    }

    LaunchedEffect(Unit) {
        generatedPassword = generatePassword()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Generate Password",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (generatedPassword.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = generatedPassword,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                generatedPassword = generatePassword()
                            }) {
                                Icon(Icons.Default.Refresh, "Regenerate")
                            }
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Length: ${passwordLength.toInt()}")
                        Text(
                            "${passwordLength.toInt()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = passwordLength,
                        onValueChange = {
                            passwordLength = it
                            generatedPassword = generatePassword()
                        },
                        valueRange = 8f..24f,
                        steps = 15,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Include Uppercase (A-Z)")
                        Switch(
                            checked = includeUppercase,
                            onCheckedChange = {
                                includeUppercase = it
                                generatedPassword = generatePassword()
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Include Numbers (0-9)")
                        Switch(
                            checked = includeNumbers,
                            onCheckedChange = {
                                includeNumbers = it
                                generatedPassword = generatePassword()
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Include Symbols (!@#...)")
                        Switch(
                            checked = includeSymbols,
                            onCheckedChange = {
                                includeSymbols = it
                                generatedPassword = generatePassword()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPasswordGenerated(generatedPassword) }
            ) {
                Text("Use This Password")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}