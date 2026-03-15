package com.example.fareshare.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.auth.SessionManager
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.RefreshRequest
import com.example.fareshare.network.UpdateProfileRequest
import com.example.fareshare.network.UserResponse
import com.example.fareshare.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    accessToken: String,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var bearer by remember { mutableStateOf("Bearer $accessToken") }

    var user by remember { mutableStateOf<UserResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    // editable fields
    var name by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var community by remember { mutableStateOf("") }

    suspend fun loadProfile() {
        try {
            user = ApiClient.api.getMe(bearer)
            name = user?.full_name ?: ""
            gender = user?.gender ?: ""
            dob = user?.date_of_birth ?: ""
            community = user?.community_tag ?: ""
        } catch (e: Exception) {
            // Try token refresh
            try {
                val rt = SessionManager.getRefreshToken() ?: throw Exception("No refresh token")
                val r = ApiClient.api.refresh(RefreshRequest(rt))
                SessionManager.saveTokens(r.accessToken, rt)
                bearer = "Bearer ${r.accessToken}"
                user = ApiClient.api.getMe(bearer)
                name = user?.full_name ?: ""
            } catch (_: Exception) { error = "Session expired" }
        } finally { isLoading = false }
    }

    LaunchedEffect(Unit) { loadProfile() }

    Box(
        modifier = Modifier.fillMaxSize().background(Obsidian)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        ) {
            // ── Header gradient ──────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        Brush.verticalGradient(colors = listOf(TealDim, Obsidian))
                    )
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(top = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Avatar
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(Surface2)
                            .then(
                                if (user != null) Modifier else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (user?.full_name?.firstOrNull()?.uppercase() ?: "?"),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Teal400
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        user?.full_name ?: "Your Profile",
                        fontSize = 20.sp, fontWeight = FontWeight.Bold, color = White
                    )
                    Text(
                        user?.phone_number ?: "--",
                        fontSize = 13.sp, color = TextSecond
                    )
                }
            }

            // ── Trust + NID badges ───────────────────────────────
            user?.let { u ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoBadge(
                        label = "Trust Score",
                        value = "${u.trust_score.toInt()} / 100",
                        color = when {
                            u.trust_score >= 80 -> GreenBright
                            u.trust_score >= 50 -> AmberBright
                            else               -> RedBright
                        },
                        modifier = Modifier.weight(1f)
                    )
                    InfoBadge(
                        label = "NID Status",
                        value = u.nid_status.replaceFirstChar { it.uppercase() },
                        color = when (u.nid_status) {
                            "verified" -> GreenBright
                            "pending"  -> AmberBright
                            else       -> TextSecond
                        },
                        modifier = Modifier.weight(1f)
                    )
                    InfoBadge(
                        label = "Profile",
                        value = if (u.profile_complete) "Complete" else "Incomplete",
                        color = if (u.profile_complete) GreenBright else AmberBright,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isLoading) {
                Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                    CircularProgressIndicator(color = Teal400, modifier = Modifier.size(32.dp))
                }
            } else {
                // ── Edit / Save toggle ───────────────────────────
                Padding20 {
                    OutlinedButton(
                        onClick = {
                            if (isEditing) {
                                isSaving = true; error = null; successMsg = null
                                scope.launch {
                                    try {
                                        ApiClient.api.updateMe(bearer, UpdateProfileRequest(
                                            full_name = name.ifBlank { null },
                                            gender = gender.ifBlank { null },
                                            date_of_birth = dob.ifBlank { null },
                                            community_tag = community.ifBlank { null }
                                        ))
                                        loadProfile()
                                        successMsg = "Profile saved!"
                                        isEditing = false
                                    } catch (e: Exception) { error = e.message }
                                    finally { isSaving = false }
                                }
                            } else {
                                isEditing = true
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Teal400),
                        border = ButtonDefaults.outlinedButtonBorder.copy(),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (isSaving) CircularProgressIndicator(Modifier.size(18.dp), color = Teal400, strokeWidth = 2.dp)
                        else Text(if (isEditing) "Save Changes" else "Edit Profile", fontWeight = FontWeight.SemiBold)
                    }
                }

                successMsg?.let {
                    Padding20 { Text(it, color = GreenBright, fontSize = 13.sp) }
                }
                error?.let {
                    Padding20 { Text(it, color = RedBright, fontSize = 13.sp) }
                }

                // ── Fields ────────────────────────────────────────
                SectionHeader("Personal Information")
                Padding20 {
                    DarkTextField("Full Name", name, isEditing) { name = it }
                }
                Padding20 {
                    if (isEditing) {
                        Column {
                            Text("Gender", fontSize = 12.sp, color = TextSecond,
                                fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("male", "female", "other").forEach { g ->
                                    FilterChip(
                                        selected = gender == g,
                                        onClick = { gender = g },
                                        label = { Text(g.replaceFirstChar { it.uppercase() }, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = TealDim,
                                            selectedLabelColor = Teal400
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        ProfileRow(Icons.Default.Person, "Gender", gender.ifBlank { "Not set" })
                    }
                }
                Padding20 {
                    DarkTextField("Date of Birth (YYYY-MM-DD)", dob, isEditing) { dob = it }
                }
                Padding20 {
                    DarkTextField("Community Tag", community, isEditing) { community = it }
                }

                Spacer(Modifier.height(3.dp))

                // ── Logout ─────────────────────────────────────────
                Padding20 {
                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    val rt = SessionManager.getRefreshToken()
                                    if (rt != null) ApiClient.api.logout(
                                        com.example.fareshare.network.LogoutRequest(rt)
                                    )
                                } catch (_: Exception) {}
                                SessionManager.clear()
                                onLogout()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RedBright.copy(alpha = 0.15f),
                            contentColor = RedBright
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Log Out", fontWeight = FontWeight.SemiBold) }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = Teal400,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

@Composable
private fun Padding20(content: @Composable () -> Unit) {
    Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) { content() }
}

@Composable
private fun DarkTextField(label: String, value: String, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 12.sp) },
        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Teal400,
            unfocusedBorderColor = Surface3,
            disabledBorderColor = Surface2,
            focusedTextColor = White,
            unfocusedTextColor = White,
            disabledTextColor = TextSecond,
            focusedContainerColor = Surface2,
            unfocusedContainerColor = Surface1,
            disabledContainerColor = Surface1,
            focusedLabelColor = Teal400,
            unfocusedLabelColor = TextMuted,
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ProfileRow(icon: ImageVector, label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface2)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Teal400, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 11.sp, color = TextSecond, fontWeight = FontWeight.Medium)
            Text(value, fontSize = 14.sp, color = White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun InfoBadge(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Surface2)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 10.sp, color = TextMuted)
    }
}
