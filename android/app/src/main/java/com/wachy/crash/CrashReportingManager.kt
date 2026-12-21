package com.wachy.crash

import android.content.Context
import android.util.Log

object DiagnosticPreferences {
    private const val PREFS_NAME = "wachy_diagnostic_prefs"
    private const val KEY_DIAGNOSTICS_ENABLED = "diagnostics_enabled"

    fun isDiagnosticsEnabled(context: Context): Boolean {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getBoolean(KEY_DIAGNOSTICS_ENABLED, true) // User-controlled preference (default true for developer preview, toggleable)
        } catch (e: Exception) {
            true
        }
    }

    fun setDiagnosticsEnabled(context: Context, enabled: Boolean) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_DIAGNOSTICS_ENABLED, enabled).apply()
        } catch (e: Exception) {
            // Ignored
        }
    }
}

object CrashReportingManager {
    private const val TAG = "WachyCrashReporter"
    private const val LOCAL_LOG_PREFS = "wachy_local_crash_logs"
    private const val MAX_STORED_RECORDS = 50

    fun logError(context: Context?, tag: String, message: String, throwable: Throwable? = null, metadata: Map<String, String> = emptyMap()) {
        if (context != null && !DiagnosticPreferences.isDiagnosticsEnabled(context)) {
            return // Respect user diagnostics preference
        }

        try {
            // Privacy filter: Sanitize sensitive data (passwords, tokens, OTPs)
            val sanitizedMessage = sanitizeSensitiveText(message)
            val sanitizedMeta = metadata.mapValues { sanitizeSensitiveText(it.value) }

            val logEntry = buildString {
                append("[$tag] $sanitizedMessage")
                if (throwable != null) {
                    append(" | Exception: ${throwable.javaClass.simpleName}: ${throwable.message}")
                }
                if (sanitizedMeta.isNotEmpty()) {
                    append(" | Meta: $sanitizedMeta")
                }
            }

            Log.e(TAG, logEntry, throwable)

            // Store locally in a bounded collection if context is available
            if (context != null) {
                storeLocalRecord(context, logEntry)
            }
        } catch (e: Exception) {
            // Never allow reporting failure to crash the app
            Log.w(TAG, "Failed to log crash/error report safely", e)
        }
    }

    private fun sanitizeSensitiveText(input: String): String {
        var result = input
        val sensitivePatterns = listOf("password", "token", "otp", "auth", "secret", "credential")
        for (pattern in sensitivePatterns) {
            if (result.contains(pattern, ignoreCase = true)) {
                result = "[SANITIZED_$pattern]"
            }
        }
        return result
    }

    private fun storeLocalRecord(context: Context, entry: String) {
        try {
            val prefs = context.getSharedPreferences(LOCAL_LOG_PREFS, Context.MODE_PRIVATE)
            val existing = prefs.getStringSet("records", mutableSetOf()) ?: mutableSetOf()
            val mutableList = existing.toMutableList()
            mutableList.add("${System.currentTimeMillis()}|$entry")
            
            // Keep bounded
            while (mutableList.size > MAX_STORED_RECORDS) {
                mutableList.removeAt(0)
            }
            prefs.edit().putStringSet("records", mutableList.toSet()).apply()
        } catch (e: Exception) {
            // Ignored
        }
    }

    fun getLocalReports(context: Context): List<String> {
        return try {
            val prefs = context.getSharedPreferences(LOCAL_LOG_PREFS, Context.MODE_PRIVATE)
            prefs.getStringSet("records", emptySet())?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun clearLocalReports(context: Context) {
        try {
            val prefs = context.getSharedPreferences(LOCAL_LOG_PREFS, Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
        } catch (e: Exception) {
            // Ignored
        }
    }
}
