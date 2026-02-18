package com.example.fareshare.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.LoginRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.launch

/**
 * Screen 2 — Enter the 6-digit OTP received via SMS.
 * On success: gets Firebase ID token → calls our backend → navigates to profile.
 */
@Composable
fun OtpScreen(
    verificationId: String,
    onLoginSuccess: (accessToken: String, refreshToken: String) -> Unit
) {
    var otp by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val auth = remember { FirebaseAuth.getInstance() }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "🔐", fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Verify OTP",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Enter the 6-digit code sent to your phone",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 40.dp)
        )

        OutlinedTextField(
            value = otp,
            onValueChange = { if (it.length <= 6) { otp = it; error = null } },
            label = { Text("OTP Code") },
            placeholder = { Text("123456") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                if (otp.length != 6) {
                    error = "Enter the 6-digit OTP"
                    return@Button
                }
                isLoading = true
                error = null

                // 1. Build Firebase credential from OTP
                val credential: PhoneAuthCredential =
                    PhoneAuthProvider.getCredential(verificationId, otp)

                // 2. Sign in with Firebase
                auth.signInWithCredential(credential)
                    .addOnSuccessListener { result ->
                        // 3. Get Firebase ID token
                        result.user?.getIdToken(false)
                            ?.addOnSuccessListener { tokenResult ->
                                val firebaseToken = tokenResult.token ?: run {
                                    isLoading = false
                                    error = "Could not get Firebase token"
                                    return@addOnSuccessListener
                                }
                                // 4. Send token to our backend
                                scope.launch {
                                    try {
                                        val response = ApiClient.api.login(
                                            LoginRequest(firebaseToken)
                                        )
                                        isLoading = false
                                        onLoginSuccess(response.accessToken, response.refreshToken)
                                    } catch (e: Exception) {
                                        isLoading = false
                                        error = "Server error: ${e.message}"
                                    }
                                }
                            }
                            ?.addOnFailureListener {
                                isLoading = false
                                error = it.message ?: "Token fetch failed"
                            }
                    }
                    .addOnFailureListener {
                        isLoading = false
                        error = it.message ?: "Invalid OTP"
                    }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Verify & Login", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
