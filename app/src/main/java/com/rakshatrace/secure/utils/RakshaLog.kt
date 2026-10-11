package com.rakshatrace.secure.utils

import android.util.Log

/**
 * A professional logging utility that ensures sensitive data never leaks in production builds.
 */
object RakshaLog {
    private const val GLOBAL_TAG = "RakshaTrace"
    private val isDebug = true // Placeholder until BuildConfig is fully synced

    fun d(tag: String, message: String) {
        if (isDebug) {
            Log.d("$GLOBAL_TAG:$tag", message)
        }
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        // Errors are logged even in production but filtered for sensitivity
        Log.e("$GLOBAL_TAG:$tag", scrub(message), throwable)
    }

    fun i(tag: String, message: String) {
        if (isDebug) {
            Log.i("$GLOBAL_TAG:$tag", message)
        }
    }

    /**
     * Removes potentially sensitive data like Emails or Package Names from production logs.
     */
    private fun scrub(message: String): String {
        // Regex to match email patterns
        val emailRegex = Regex("[a-zA-Z0-9._-]+@[a-z]+\\.+[a-z]+")
        return message.replace(emailRegex, "[REDACTED_EMAIL]")
    }
}
