package com.example.fareshare.auth

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists access + refresh tokens in SharedPreferences.
 * This is the single source of truth for login state.
 *
 * Usage:
 *   SessionManager(context).saveTokens(at, rt)
 *   SessionManager(context).isLoggedIn()
 *   SessionManager(context).clear()
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("fareshare_session", Context.MODE_PRIVATE)

    fun saveTokens(accessToken: String, refreshToken: String) {
        prefs.edit()
            .putString(KEY_ACCESS, accessToken)
            .putString(KEY_REFRESH, refreshToken)
            .apply()
    }

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS, null)

    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH, null)

    fun isLoggedIn(): Boolean = getRefreshToken() != null

    /** Call on logout — wipes both tokens */
    fun clear() {
        prefs.edit().clear().apply()
    }

    /** Replace only the access token after a refresh */
    fun updateAccessToken(accessToken: String) {
        prefs.edit().putString(KEY_ACCESS, accessToken).apply()
    }

    companion object {
        private const val KEY_ACCESS  = "access_token"
        private const val KEY_REFRESH = "refresh_token"
    }
}
