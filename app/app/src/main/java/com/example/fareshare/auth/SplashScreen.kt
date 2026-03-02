package com.example.fareshare.auth

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.RefreshRequest
import kotlinx.coroutines.delay

/**
 * Shown on app startup.
 * Checks if a valid session exists → routes to Profile or Phone screen.
 *
 * Flow:
 *  1. If no refresh token → go to PhoneScreen
 *  2. If refresh token exists → try to refresh the access token
 *     - Success → go to ProfileScreen with new access token
 *     - Failure (expired/invalid) → clear tokens, go to PhoneScreen
 */
@Composable
fun SplashScreen(
    context: Context,
    onLoggedIn: (accessToken: String) -> Unit,
    onLoggedOut: () -> Unit
) {
    val session = remember { SessionManager(context) }

    LaunchedEffect(Unit) {
        delay(300) // brief pause so the screen doesn't flash

        val refreshToken = session.getRefreshToken()

        if (refreshToken == null) {
            // No session at all
            onLoggedOut()
            return@LaunchedEffect
        }

        try {
            // Try to get a fresh access token
            val response = ApiClient.api.refresh(RefreshRequest(refreshToken))
            session.updateAccessToken(response.accessToken)
            onLoggedIn(response.accessToken)
        } catch (e: Exception) {
            // Refresh token is expired or invalid — force re-login
            session.clear()
            onLoggedOut()
        }
    }

    // Show a centered spinner while deciding
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}
