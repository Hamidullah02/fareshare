package com.example.fareshare.navigation

import android.app.Activity
import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.fareshare.auth.OtpScreen
import com.example.fareshare.auth.PhoneScreen
import com.example.fareshare.profile.ProfileScreen

// Route constants
private const val ROUTE_PHONE   = "phone"
private const val ROUTE_OTP     = "otp"
private const val ROUTE_PROFILE = "profile"

/**
 * Root navigation graph.
 * State is hoisted here so tokens survive recomposition.
 */
@Composable
fun AppNavigation(activity: Activity) {
    val navController = rememberNavController()

    // Shared state passed between screens
    var verificationId by remember { mutableStateOf("") }
    var accessToken    by remember { mutableStateOf("") }

    NavHost(navController = navController, startDestination = ROUTE_PHONE) {

        composable(ROUTE_PHONE) {
            PhoneScreen(
                activity = activity,
                onCodeSent = { id ->
                    verificationId = id
                    navController.navigate(ROUTE_OTP)
                }
            )
        }

        composable(ROUTE_OTP) {
            OtpScreen(
                verificationId = verificationId,
                onLoginSuccess = { at, _ ->
                    accessToken = at
                    // Navigate to profile and clear back stack so user can't go back to OTP
                    navController.navigate(ROUTE_PROFILE) {
                        popUpTo(ROUTE_PHONE) { inclusive = true }
                    }
                }
            )
        }

        composable(ROUTE_PROFILE) {
            ProfileScreen(accessToken = accessToken)
        }
    }
}
