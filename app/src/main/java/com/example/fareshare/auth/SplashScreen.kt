package com.example.fareshare.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.RefreshRequest
import com.example.fareshare.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Splash screen — checks stored session and routes accordingly.
 * Shows animated logo while verifying token silently.
 */
@Composable
fun SplashScreen(
    onLoggedIn: (accessToken: String) -> Unit,
    onLoggedOut: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(600)
        val refreshToken = SessionManager.getRefreshToken()
        if (refreshToken == null) {
            onLoggedOut(); return@LaunchedEffect
        }
        try {
            val response = ApiClient.api.refresh(RefreshRequest(refreshToken))
            SessionManager.updateAccessToken(response.accessToken)
            onLoggedIn(response.accessToken)
        } catch (_: Exception) {
            SessionManager.clear()
            onLoggedOut()
        }
    }

    // Premium splash UI
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Obsidian, Color(0xFF0D2137), Obsidian),
                    start = Offset(0f, 0f), end = Offset(1000f, 2000f)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(colors = listOf(Teal400, Color(0xFF0891B2)))
                    ),
                contentAlignment = Alignment.Center
            ) { Text("🚗", fontSize = 42.sp) }

            Spacer(Modifier.height(20.dp))
            Text("FareShare", fontSize = 32.sp, fontWeight = FontWeight.Black, color = White)
            Spacer(Modifier.height(8.dp))
            Text("Carpool smarter. Split the cost.", fontSize = 13.sp, color = TextSecond)
            Spacer(Modifier.height(40.dp))
            CircularProgressIndicator(
                color = Teal400,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
