package com.example.fareshare.navigation

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.fareshare.auth.OtpScreen
import com.example.fareshare.auth.PhoneScreen
import com.example.fareshare.auth.SplashScreen
import com.example.fareshare.auth.WelcomeScreen
import com.example.fareshare.profile.ProfileScreen
import com.example.fareshare.rides.*
import com.example.fareshare.ui.theme.Obsidian

// ── Route constants ───────────────────────────────────────────────
private const val WELCOME = "welcome"
private const val SPLASH       = "splash"
private const val PHONE        = "phone"
private const val OTP          = "otp"
private const val PROFILE      = "profile"
private const val HOME         = "home"           // NearbyRides
private const val MY_RIDES     = "my_rides"
private const val CREATE_RIDE  = "create_ride"
private const val NEARBY_RIDE  = "nearby_rides"
private const val RIDE_DETAIL  = "ride_detail/{rideId}"
private const val JOIN_REQUESTS= "join_requests/{rideId}"
private const val RATING       = "rating/{rideId}"

private fun rideDetail(rideId: String) = "ride_detail/$rideId"
private fun joinRequests(rideId: String) = "join_requests/$rideId"
private fun rating(rideId: String) = "rating/$rideId"

/**
 * Root navigation graph.
 *
 * Auth flow:  Splash → (Phone → OTP →) Home
 * Main flow:  BottomNav between Home / My Rides / Profile
 * Ride flow:  Home → RideDetail → JoinRequests (creator)
 *                              → Rating (after complete)
 *             Home → CreateRide
 */
@Composable
fun AppNavigation(activity: Activity) {
    val navController = rememberNavController()

    var verificationId by remember { mutableStateOf("") }
    var accessToken    by remember { mutableStateOf("") }
    var currentUserId  by remember { mutableStateOf("") }

    // Determine if we're in the "main" section (show bottom nav)
    val mainRoutes = setOf(HOME, MY_RIDES, PROFILE)
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    val showBottomBar = currentRoute in mainRoutes

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar (
                    containerColor = Color.Transparent,
                    modifier = Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Obsidian)
                        )
                    )
                ) {
                    NavigationBarItem(
                        selected = currentRoute == HOME,
                        onClick = { navController.navigate(HOME) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true; restoreState = true
                        }},
                        icon = { Icon(Icons.Default.Home, null) },
                        label = { Text("Explore") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == MY_RIDES,
                        onClick = { navController.navigate(MY_RIDES) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true; restoreState = true
                        }},
                        icon = { Icon(Icons.Default.ShoppingCart, null) },
                        label = { Text("My Rides") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == PROFILE,
                        onClick = { navController.navigate(PROFILE) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true; restoreState = true
                        }},
                        icon = { Icon(Icons.Default.Person, null) },
                        label = { Text("Profile") }
                    )
                }
            }
        }
    ) { _ ->
        NavHost(navController = navController, startDestination = WELCOME) {

            // ── Auth ─────────────────────────────────────────────────
            composable(SPLASH) {
                SplashScreen(
                    onLoggedIn = { at ->
                        accessToken = at
                        navController.navigate(HOME) {
                            popUpTo(SPLASH) { inclusive = true }
                        }
                    },
                    onLoggedOut = {
                        navController.navigate(PHONE) {
                            popUpTo(SPLASH) { inclusive = true }
                        }
                    }
                )
            }
            composable(WELCOME) {
                WelcomeScreen(
                    onGetStarted = {
                        navController.navigate(SPLASH) {
                            popUpTo(WELCOME) { inclusive = true }
                        }
                    }
                )
            }
            composable(PHONE) {
                PhoneScreen(
                    activity = activity,
                    onCodeSent = { id ->
                        verificationId = id
                        navController.navigate(OTP)
                    }
                )
            }

            composable(OTP) {
                OtpScreen(
                    verificationId = verificationId,
                    onLoginSuccess = { at, _ ->
                        accessToken = at
                        navController.navigate(HOME) {
                            popUpTo(PHONE) { inclusive = true }
                        }
                    }
                )
            }

            // ── Main tabs ─────────────────────────────────────────────
            composable(NEARBY_RIDE) {
                NearbyRidesScreen(
                    accessToken = accessToken,
                    onRideTapped = { rideId -> navController.navigate(rideDetail(rideId)) },
                    onCreateRide = { navController.navigate(CREATE_RIDE) }
                )
            }
            composable(HOME) {
                HomeScreenWithBottomBar(
                    accessToken = accessToken,
                    onRideTapped = { navController.navigate(NEARBY_RIDE) },
                    onCreateRide = { navController.navigate(CREATE_RIDE) }
                )
            }

            composable(MY_RIDES) {
                MyRidesScreen(
                    accessToken = accessToken,
                    currentUserId = currentUserId,
                    onRideTapped = { rideId -> navController.navigate(rideDetail(rideId)) }
                )
            }

            composable(PROFILE) {
                ProfileScreen(
                    accessToken = accessToken,
                    onLogout = {
                        accessToken = ""
                        currentUserId = ""
                        navController.navigate(PHONE) {
                            popUpTo(HOME) { inclusive = true }
                        }
                    }
                )
            }

            // ── Ride flow ─────────────────────────────────────────────
            composable(CREATE_RIDE) {
                CreateRideScreen(
                    accessToken = accessToken,
                    onRideCreated = { rideId ->
                        navController.navigate(rideDetail(rideId)) {
                            popUpTo(HOME)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(RIDE_DETAIL) { back ->
                val rideId = back.arguments?.getString("rideId") ?: return@composable
                RideDetailScreen(
                    rideId = rideId,
                    currentUserId = currentUserId,
                    accessToken = accessToken,
                    onBack = { navController.popBackStack() },
                    onRideCompleted = { id -> navController.navigate(rating(id)) },
                    onViewRequests = { id -> navController.navigate(joinRequests(id)) }
                )
            }

            composable(JOIN_REQUESTS) { back ->
                val rideId = back.arguments?.getString("rideId") ?: return@composable
                JoinRequestsScreen(
                    rideId = rideId,
                    accessToken = accessToken,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(RATING) { back ->
                val rideId = back.arguments?.getString("rideId") ?: return@composable
                RatingScreen(
                    rideId = rideId,
                    currentUserId = currentUserId,
                    accessToken = accessToken,
                    onDone = {
                        navController.navigate(HOME) {
                            popUpTo(HOME) { inclusive = false }
                        }
                    }
                )
            }
        }
    }
}
