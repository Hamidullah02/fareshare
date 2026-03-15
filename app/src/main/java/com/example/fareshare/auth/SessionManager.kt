package com.example.fareshare.auth

import android.content.Context
import android.content.SharedPreferences

/**
 * Singleton session manager — call SessionManager.init(context) from MainActivity.
 * Then use SessionManager.saveTokens(), .getRefreshToken(), .clear() anywhere.
 */
object SessionManager {

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences("fareshare_session", Context.MODE_PRIVATE)
    }

    fun saveTokens(accessToken: String, refreshToken: String) {
        prefs.edit()
            .putString(KEY_ACCESS, accessToken)
            .putString(KEY_REFRESH, refreshToken)
            .apply()
    }

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS, null)

    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH, null)

    fun isLoggedIn(): Boolean = getRefreshToken() != null

    fun updateAccessToken(at: String) {
        prefs.edit().putString(KEY_ACCESS, at).apply()
    }

    fun clear() { prefs.edit().clear().apply() }

    private const val KEY_ACCESS  = "access_token"
    private const val KEY_REFRESH = "refresh_token"
}
