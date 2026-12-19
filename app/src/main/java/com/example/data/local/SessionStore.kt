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

    fun savePendingReferralCode(code: String) {
        val sanitized = code.trim().uppercase()
        if (sanitized.isNotEmpty()) {
            prefs.edit { putString(KEY_PENDING_REFERRAL, sanitized) }
        }
    }

    fun getPendingReferralCode(): String? = prefs.getString(KEY_PENDING_REFERRAL, null)

    fun clearPendingReferralCode() {
        prefs.edit { remove(KEY_PENDING_REFERRAL) }
    }

    companion object {
        private const val KEY_TOKEN = "session_token"
        private const val KEY_PENDING_REFERRAL = "pending_referral_code"
    }
}
