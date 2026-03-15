package com.example.fareshare.rides

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.PassengerResponse
import kotlinx.coroutines.launch

/**
 * Join requests screen — creator only.
 * Lists all pending, approved, and rejected requests.
 * Creator can approve or reject pending ones.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinRequestsScreen(
    rideId: String,
    accessToken: String,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val bearer = "Bearer $accessToken"

    var requests by remember { mutableStateOf<List<PassengerResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch {
            try {
                requests = ApiClient.api.getJoinRequests(bearer, rideId)
            } catch (e: Exception) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) { reload() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Join Requests", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                }}
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            requests.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Text("No join requests yet", color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                error?.let { err ->
                    item { Text(err, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                }

                // Pending first
                val pending  = requests.filter { it.status == "pending" }
                val approved = requests.filter { it.status == "approved" }
                val rejected = requests.filter { it.status in listOf("rejected", "left") }

                if (pending.isNotEmpty()) {
                    item { SectionLabel("Pending (${pending.size})") }
                    items(pending, key = { it.id }) { req ->
                        JoinRequestCard(
                            passenger = req,
                            showActions = true,
                            onApprove = {
                                scope.launch {
                                    try {
                                        ApiClient.api.approveJoinRequest(bearer, rideId, req.id)
                                        reload()
                                    } catch (e: Exception) { error = e.message }
                                }
                            },
                            onReject = {
                                scope.launch {
                                    try {
                                        ApiClient.api.rejectJoinRequest(bearer, rideId, req.id)
                                        reload()
                                    } catch (e: Exception) { error = e.message }
                                }
                            }
                        )
                    }
                }

                if (approved.isNotEmpty()) {
                    item { SectionLabel("Approved (${approved.size})") }
                    items(approved, key = { it.id }) { req ->
                        JoinRequestCard(req, showActions = false)
                    }
                }

                if (rejected.isNotEmpty()) {
                    item { SectionLabel("Rejected / Left (${rejected.size})") }
                    items(rejected, key = { it.id }) { req ->
                        JoinRequestCard(req, showActions = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun JoinRequestCard(
    passenger: PassengerResponse,
    showActions: Boolean,
    onApprove: (() -> Unit)? = null,
    onReject: (() -> Unit)? = null
) {
    Card(Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(passenger.full_name ?: "User", fontWeight = FontWeight.SemiBold)
                    Text("Trust Score: ${passenger.trust_score.toInt()} / 100",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                }
                StatusChip(passenger.status)
            }

            // NID badge
            val nidColor = when (passenger.nid_status) {
                "verified" -> MaterialTheme.colorScheme.primary
                "pending"  -> MaterialTheme.colorScheme.tertiary
                else       -> MaterialTheme.colorScheme.error
            }
            Text("NID: ${passenger.nid_status}",
                fontSize = 11.sp, color = nidColor, fontWeight = FontWeight.Medium)

            // Pickup location
            passenger.pickup_lat?.let { lat ->
                passenger.pickup_lng?.let { lng ->
                    Text("Pickup: Lat ${String.format("%.4f", lat)}, Lng ${String.format("%.4f", lng)}",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                }
            }

            if (showActions) {
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onReject?.invoke() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Reject") }
                    Button(
                        onClick = { onApprove?.invoke() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Approve") }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
}
