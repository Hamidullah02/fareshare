package com.example.fareshare.auth

import android.app.Activity
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

@Composable
fun PhoneScreen(
    activity: Activity,
    onCodeSent: (verificationId: String) -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val auth = remember { FirebaseAuth.getInstance() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Obsidian, Color(0xFF0D2137), Obsidian),
                    start = Offset(0f, 0f),
                    end = Offset(1000f, 2000f)
                )
            )
    ) {
        // Decorative glow circle behind logo
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-40).dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Teal400.copy(alpha = 0.12f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(50)
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Logo block ──────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(colors = listOf(Teal400, Color(0xFF0891B2)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("🚗", fontSize = 38.sp)
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "FareShare",
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                color = White,
                letterSpacing = (-1).sp
            )
            Text(
                "Carpool smarter. Split the cost.",
                fontSize = 14.sp,
                color = TextSecond,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 48.dp)
            )

            // ── Input card ──────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Surface1)
                    .padding(20.dp)
            ) {
                Text(
                    "Enter your phone",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecond,
                    letterSpacing = 0.5.sp
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; error = null },
                    placeholder = { Text("+880 1XXX XXXXXX", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    isError = error != null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Teal400,
                        unfocusedBorderColor = Surface3,
                        focusedTextColor = White,
                        unfocusedTextColor = White,
                        cursorColor = Teal400,
                        focusedContainerColor = Surface2,
                        unfocusedContainerColor = Surface2,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(visible = error != null) {
                    Text(
                        error ?: "",
                        color = RedBright,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        val trimmed = phone.trim()
                        if (trimmed.length < 7) { error = "Enter a valid phone number"; return@Button }
                        isLoading = true; error = null

                        PhoneAuthProvider.verifyPhoneNumber(
                            PhoneAuthOptions.newBuilder(auth)
                                .setPhoneNumber(trimmed)
                                .setTimeout(60L, TimeUnit.SECONDS)
                                .setActivity(activity)
                                .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                                    override fun onVerificationCompleted(c: PhoneAuthCredential) { isLoading = false }
                                    override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                                        isLoading = false; error = e.message ?: "Verification failed"
                                    }
                                    override fun onCodeSent(id: String, t: PhoneAuthProvider.ForceResendingToken) {
                                        isLoading = false; onCodeSent(id)
                                    }
                                }).build()
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Teal400, contentColor = Obsidian),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    if (isLoading) CircularProgressIndicator(Modifier.size(22.dp), color = Obsidian, strokeWidth = 2.dp)
                    else Text("Send OTP →", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "By continuing you agree to our Terms & Privacy Policy",
                fontSize = 11.sp, color = TextMuted, textAlign = TextAlign.Center
            )
        }
    }
}
