package com.baverika.rpasswordmanager.util

import android.content.Context
import android.net.Uri
import com.baverika.rpasswordmanager.data.model.Credential
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * Manages CSV export/import for credentials
 * Format: Standard CSV compatible with 1Password, Bitwarden, etc.
 */
object CSVManager {

    private const val CSV_HEADER = "name,url,username,password,notes"

    /**
     * Export credentials to CSV
     */
    fun exportToCSV(context: Context, credentials: List<Credential>, uri: Uri): Result<String> {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                OutputStreamWriter(outputStream).use { writer ->
                    // Write header
                    writer.write(CSV_HEADER)
                    writer.write("\n")

                    // Write credentials
                    credentials.forEach { credential ->
                        val line = buildString {
                            append(escapeCSV(credential.siteName))
                            append(",")
                            append(escapeCSV(credential.siteName)) // URL same as name for now
                            append(",")
                            append(escapeCSV(credential.username))
                            append(",")
                            append(escapeCSV(credential.password))
                            append(",")
                            append(escapeCSV(credential.notes))
                        }
                        writer.write(line)
                        writer.write("\n")
                    }
                }
            }
            Result.success("Exported ${credentials.size} credentials successfully")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Import credentials from CSV
     */
    fun importFromCSV(context: Context, uri: Uri): Result<List<Credential>> {
        return try {
            val credentials = mutableListOf<Credential>()

            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    // Skip header
                    reader.readLine()

                    // Read credentials
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        line?.let { csvLine ->
                            val parts = parseCSVLine(csvLine)
                            if (parts.size >= 5) {
                                val credential = Credential(
                                    id = 0, // Will be auto-generated
                                    siteName = parts[0],
                                    username = parts[2],
                                    password = parts[3],
                                    notes = parts[4]
                                )
                                credentials.add(credential)
                            }
                        }
                    }
                }
            }

            Result.success(credentials)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Escape CSV special characters
     */
    private fun escapeCSV(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    /**
     * Parse CSV line handling quotes and commas
     */
    private fun parseCSVLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < line.length) {
            val char = line[i]

            when {
                char == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                char == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(char)
            }
            i++
        }

        result.add(current.toString())
        return result
    }
}