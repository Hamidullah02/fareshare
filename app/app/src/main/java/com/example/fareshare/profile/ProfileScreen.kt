package com.example.fareshare.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.auth.SessionManager
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.RefreshRequest
import com.example.fareshare.network.UpdateProfileRequest
import com.example.fareshare.network.UserResponse
import kotlinx.coroutines.launch

/**
 * Profile screen — shows user info and allows editing name, gender, date of birth.
 * Also handles:
 *   - Auto token refresh when the access token is expired (401)
 *   - Logout (clears session and navigates back to phone screen)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    accessToken: String,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val session = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()

    // Use stored access token as initial value, refreshable
    var currentAccessToken by remember { mutableStateOf(accessToken) }
    var bearer by remember { mutableStateOf("Bearer $accessToken") }

    var user by remember { mutableStateOf<UserResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    var fullName by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }

    // Refreshes the access token silently, then retries the given block
    suspend fun <T> withFreshToken(block: suspend (bearer: String) -> T): T {
        return try {
            block(bearer)
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 401) {
                // Try to refresh
                val rt = session.getRefreshToken()
                    ?: throw Exception("Session expired. Please log in again.")
                val refreshed = ApiClient.api.refresh(RefreshRequest(rt))
                session.updateAccessToken(refreshed.accessToken)
                currentAccessToken = refreshed.accessToken
                bearer = "Bearer ${refreshed.accessToken}"
                block(bearer) // retry once with new token
            } else throw e
        }
    }

    // Load profile on first composition
    LaunchedEffect(Unit) {
        try {
            val result = withFreshToken { ApiClient.api.getMe(it) }
            user = result
            fullName = result.full_name ?: ""
            gender = result.gender ?: ""
            dob = result.date_of_birth?.take(10) ?: ""
        } catch (e: Exception) {
            error = e.message ?: "Failed to load profile"
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Profile", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            // Tell backend to delete the session
                            try {
                                session.getRefreshToken()?.let {
                                    ApiClient.api.logout(com.example.fareshare.network.LogoutRequest(it))
                                }
                            } catch (_: Exception) { /* ignore — clear locally anyway */ }
                            session.clear()
                            onLogout()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Logout"
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            user?.phone_number?.let {
                Text(it, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }

            user?.let {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Trust score: ${it.trust_score}  •  NID: ${it.nid_status}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; successMsg = null },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = gender,
                onValueChange = { gender = it; successMsg = null },
                label = { Text("Gender") },
                placeholder = { Text("male / female / other") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = dob,
                onValueChange = { dob = it; successMsg = null },
                label = { Text("Date of Birth") },
                placeholder = { Text("YYYY-MM-DD") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
            }
            successMsg?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
            }

            Button(
                onClick = {
                    isSaving = true; error = null; successMsg = null
                    scope.launch {
                        try {
                            val updated = withFreshToken {
                                ApiClient.api.updateMe(
                                    it,
                                    UpdateProfileRequest(
                                        full_name = fullName.ifBlank { null },
                                        gender = gender.ifBlank { null },
                                        date_of_birth = dob.ifBlank { null },
                                        profile_photo_url = null
                                    )
                                )
                            }
                            user = updated
                            successMsg = "Profile updated ✓"
                        } catch (e: Exception) {
                            error = "Save failed: ${e.message}"
                        } finally {
                            isSaving = false
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Save Changes", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
