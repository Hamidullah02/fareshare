package com.example.fareshare.navigation

import android.app.Activity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.fareshare.auth.OtpScreen
import com.example.fareshare.auth.PhoneScreen
import com.example.fareshare.auth.SplashScreen
import com.example.fareshare.profile.ProfileScreen

// Route constants — simple strings, easy to read
private const val ROUTE_SPLASH  = "splash"
private const val ROUTE_PHONE   = "phone"
private const val ROUTE_OTP     = "otp"
private const val ROUTE_PROFILE = "profile"

/**
 * Root navigation graph.
 *
 * Startup flow:
 *   SplashScreen → checks stored tokens
 *     ├─ valid session → Profile
 *     └─ no session    → Phone → OTP → Profile
 *
 * Logout flow:
 *   Profile (logout button) → clears tokens → Phone
 *   (back stack cleared so user can't go back to Profile)
 */
@Composable
fun AppNavigation(activity: Activity) {
    val navController = rememberNavController()
    val context = LocalContext.current

    // Shared state — only lives while the app is in memory
    var verificationId by remember { mutableStateOf("") }
    var accessToken    by remember { mutableStateOf("") }

    NavHost(navController = navController, startDestination = ROUTE_SPLASH) {

        // ── Splash ──────────────────────────────────────────────
        composable(ROUTE_SPLASH) {
            SplashScreen(
                context = context,
                onLoggedIn = { at ->
                    accessToken = at
                    navController.navigate(ROUTE_PROFILE) {
                        popUpTo(ROUTE_SPLASH) { inclusive = true }
                    }
                },
                onLoggedOut = {
                    navController.navigate(ROUTE_PHONE) {
                        popUpTo(ROUTE_SPLASH) { inclusive = true }
                    }
                }
            )
        }

        // ── Phone number entry ───────────────────────────────────
        composable(ROUTE_PHONE) {
            PhoneScreen(
                activity = activity,
                onCodeSent = { id ->
                    verificationId = id
                    navController.navigate(ROUTE_OTP)
                }
            )
        }

        // ── OTP entry ────────────────────────────────────────────
        composable(ROUTE_OTP) {
            OtpScreen(
                verificationId = verificationId,
                onLoginSuccess = { at, _ ->
                    accessToken = at
                    navController.navigate(ROUTE_PROFILE) {
                        popUpTo(ROUTE_PHONE) { inclusive = true }
                    }
                }
            )
        }

        // ── Profile (authenticated) ──────────────────────────────
        composable(ROUTE_PROFILE) {
            ProfileScreen(
                accessToken = accessToken,
                onLogout = {
                    accessToken = ""
                    navController.navigate(ROUTE_PHONE) {
                        popUpTo(ROUTE_PROFILE) { inclusive = true }
                    }
                }
            )
        }
    }
}
