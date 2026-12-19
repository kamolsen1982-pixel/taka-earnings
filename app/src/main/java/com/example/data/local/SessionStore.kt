package com.example.data.local

import android.content.Context
import androidx.core.content.edit

/**
 * Persists only an opaque random session token validated against the Room sessions table.
 */
class SessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "taka_session_prefs",
        Context.MODE_PRIVATE
    )

    fun saveToken(token: String) {
        prefs.edit { putString(KEY_TOKEN, token) }
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun clear() {
        prefs.edit { remove(KEY_TOKEN) }
    }

    companion object {
        private const val KEY_TOKEN = "session_token"
    }
}
