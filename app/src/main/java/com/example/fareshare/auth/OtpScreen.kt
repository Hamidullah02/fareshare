package com.example.fareshare.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.LoginRequest
import com.example.fareshare.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun OtpScreen(
    verificationId: String,
    onLoginSuccess: (accessToken: String, refreshToken: String) -> Unit
) {
    var otp by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Obsidian, Color(0xFF0D2137), Obsidian),
                    start = Offset(0f, 0f), end = Offset(1000f, 2000f)
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Lock icon
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Surface1)
                    .border(1.dp, Teal400.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) { Text("🔐", fontSize = 32.sp) }

            Spacer(Modifier.height(20.dp))

            Text("Verify OTP", fontSize = 28.sp, fontWeight = FontWeight.Black, color = White)
            Text(
                "Enter the 6-digit code sent to your phone",
                fontSize = 13.sp, color = TextSecond, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 40.dp)
            )

            // ── 6-box OTP input ─────────────────────────────────
            BasicTextField(
                value = otp,
                onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) { otp = it; error = null } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                cursorBrush = SolidColor(Teal400),
                textStyle = TextStyle(color = Color.Transparent),
                modifier = Modifier.focusRequester(focusRequester)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (0..5).forEach { i ->
                        val char = otp.getOrNull(i)
                        val isActive = otp.length == i
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (char != null) TealDim else Surface2)
                                .border(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) Teal400 else if (char != null) Teal600 else Surface3,
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = char?.toString() ?: "",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = White
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = error != null) {
                Text(error ?: "", color = RedBright, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 12.dp), textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(28.dp))

            Button(
                onClick = {
                    if (otp.length != 6) { error = "Enter all 6 digits"; return@Button }
                    isLoading = true; error = null
                    scope.launch {
                        try {
                            val credential = PhoneAuthProvider.getCredential(verificationId, otp)
                            val result = FirebaseAuth.getInstance().signInWithCredential(credential).await()
                            val firebaseToken = result.user?.getIdToken(false)?.await()?.token
                                ?: throw Exception("Could not get Firebase token")
                            val session = ApiClient.api.login(LoginRequest(firebaseToken))
                            SessionManager.saveTokens(session.accessToken, session.refreshToken)
                            onLoginSuccess(session.accessToken, session.refreshToken)
                        } catch (e: Exception) {
                            error = e.message ?: "Verification failed"
                        } finally { isLoading = false }
                    }
                },
                enabled = !isLoading && otp.length == 6,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal400, contentColor = Obsidian),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (isLoading) CircularProgressIndicator(Modifier.size(22.dp), color = Obsidian, strokeWidth = 2.dp)
                else Text("Verify & Continue →", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
