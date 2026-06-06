package com.example.fareshare.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.R
import com.example.fareshare.R.drawable.splash

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit
) {

    Box(modifier = Modifier.fillMaxSize()) {

        // Background image
        Image(
            painter = painterResource(id = splash),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Dark gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.7f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
<<<<<<< HEAD
                .navigationBarsPadding() // ✅ FIX: handle bottom safe area
                .padding(horizontal = 32.dp, vertical = 32.dp),
=======
                .padding(start = 32.dp, end = 32.dp, bottom = 80.dp),
>>>>>>> 9e6da0b09b8257203940984973d5d49ab8f69199
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // Push content toward bottom
            Spacer(modifier = Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = "FareShare",
                    color = Color.White,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Share rides. Save money.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 20.sp
                )

                Spacer(modifier = Modifier.height(40.dp))
            }

<<<<<<< HEAD
            // Button section (safe + visible)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Button(
                    onClick = { onGetStarted() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White
                    )
                ) {
                    Text(
                        text = "Get Started",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.Black
                    )
                }

                Spacer(modifier = Modifier.height(8.dp)) // ✅ small spacing for safety
=======
            // Get Started button
            Button(
                onClick = { onGetStarted() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White
                )
            ) {

                Text(
                    text = "Get Started",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.Black
                )
>>>>>>> 9e6da0b09b8257203940984973d5d49ab8f69199
            }
        }
    }
}