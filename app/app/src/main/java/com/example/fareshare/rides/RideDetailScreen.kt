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
import com.example.fareshare.network.JoinRideRequest
import com.example.fareshare.network.RideResponse
import kotlinx.coroutines.launch

/**
 * Ride detail screen — works for both creator and passenger views.
 * Creator sees: status, passengers, lock/complete/cancel buttons.
 * Passenger sees: status, fare, join button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideDetailScreen(
    rideId: String,
    currentUserId: String,
    accessToken: String,
    onBack: () -> Unit,
    onRideCompleted: (rideId: String) -> Unit,  // navigate to rating screen
    onViewRequests: (rideId: String) -> Unit     // creator-only
) {
    val scope = rememberCoroutineScope()
    val bearer = "Bearer $accessToken"

    var ride by remember { mutableStateOf<RideResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var actionLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch {
            try {
                ride = ApiClient.api.getRideById(bearer, rideId)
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
                title = { Text("Ride Detail", fontWeight = FontWeight.Bold) },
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
            ride == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Text("Ride not found", color = MaterialTheme.colorScheme.error)
            }
            else -> {
                val r = ride!!
                val isCreator = r.creator_id == currentUserId
                val myPassenger = r.passengers?.firstOrNull { it.user_id == currentUserId }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // ── Route Info ──────────────────────────────────
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row {
                                    Text(r.vehicle_type, color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.weight(1f))
                                    StatusChip(r.status)
                                }
                                HorizontalDivider()
                                Text("📍 From: ${r.pickup_address}", fontSize = 14.sp)
                                Text("🏁 To: ${r.destination_address}", fontSize = 14.sp)
                                Text("🕐  ${r.scheduled_at.take(16).replace("T", " ")}", fontSize = 14.sp)
                                HorizontalDivider()
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Total Fare", fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                                        Text("৳${r.estimated_fare}", fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Per Person", fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                                        Text("৳${r.fare_per_person ?: r.estimated_fare}",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Seats Left", fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                                        val left = r.max_passengers - (r.approved_count ?: 0)
                                        Text("$left / ${r.max_passengers}", fontWeight = FontWeight.Bold)
                                    }
                                }
                                r.notes?.let {
                                    Text("📝 $it", fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                                }
                            }
                        }
                    }

                    // ── Error / Success ─────────────────────────────
                    if (error != null || successMsg != null) item {
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                        successMsg?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp) }
                    }

                    // ── Creator actions ─────────────────────────────
                    if (isCreator) {
                        item {
                            Text("Creator Actions", style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold)
                        }
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // View join requests
                                OutlinedButton(
                                    onClick = { onViewRequests(rideId) },
                                    modifier = Modifier.weight(1f),
                                    enabled = r.status == "OPEN" || r.status == "ACTIVE"
                                ) { Text("Requests") }

                                // Lock ride
                                Button(
                                    onClick = {
                                        actionLoading = true; error = null; successMsg = null
                                        scope.launch {
                                            try {
                                                ApiClient.api.lockRide(bearer, rideId)
                                                successMsg = "Ride locked! You're on your way."
                                                reload()
                                            } catch (e: Exception) { error = e.message }
                                            finally { actionLoading = false }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = !actionLoading && r.status == "OPEN"
                                ) { Text("Start") }
                            }
                        }
                        if (r.status == "LOCKED") item {
                            Button(
                                onClick = {
                                    actionLoading = true; error = null; successMsg = null
                                    scope.launch {
                                        try {
                                            ApiClient.api.completeRide(bearer, rideId)
                                            onRideCompleted(rideId)
                                        } catch (e: Exception) { error = e.message }
                                        finally { actionLoading = false }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                enabled = !actionLoading
                            ) { Text("Complete Ride", fontWeight = FontWeight.SemiBold) }
                        }
                        if (r.status in listOf("OPEN", "ACTIVE")) item {
                            OutlinedButton(
                                onClick = {
                                    actionLoading = true; error = null
                                    scope.launch {
                                        try {
                                            ApiClient.api.cancelRide(bearer, rideId)
                                            onBack()
                                        } catch (e: Exception) { error = e.message }
                                        finally { actionLoading = false }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !actionLoading,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error)
                            ) { Text("Cancel Ride") }
                        }
                    }

                    // ── Passenger actions ───────────────────────────
                    if (!isCreator) {
                        item {
                            when {
                                myPassenger == null && r.status == "OPEN" -> Button(
                                    onClick = {
                                        actionLoading = true; error = null; successMsg = null
                                        scope.launch {
                                            try {
                                                ApiClient.api.joinRide(bearer, rideId,
                                                    JoinRideRequest(r.pickup_lat, r.pickup_lng))
                                                successMsg = "Join request sent!"
                                                reload()
                                            } catch (e: Exception) { error = e.message }
                                            finally { actionLoading = false }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    enabled = !actionLoading
                                ) { Text("Request to Join — ৳${r.fare_per_person ?: r.estimated_fare}") }

                                myPassenger?.status == "pending" -> OutlinedButton(
                                    onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false
                                ) { Text("Request Pending…") }

                                myPassenger?.status == "approved" && r.status in listOf("OPEN", "LOCKED") ->
                                    OutlinedButton(
                                        onClick = {
                                            actionLoading = true; error = null
                                            scope.launch {
                                                try {
                                                    ApiClient.api.leaveRide(bearer, rideId)
                                                    reload()
                                                } catch (e: Exception) { error = e.message }
                                                finally { actionLoading = false }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error)
                                    ) { Text("Leave Ride") }

                                myPassenger?.status == "rejected" -> Text(
                                    "Your request was rejected.",
                                    color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                            }
                        }
                    }

                    // ── Rate Co-Riders (creator + approved passengers) ──
                    if (r.status == "COMPLETED" && (isCreator || myPassenger?.status == "approved")) {
                        item {
                            Button(
                                onClick = { onRideCompleted(rideId) },
                                modifier = Modifier.fillMaxWidth().height(52.dp)
                            ) { Text("⭐ Rate Co-Riders", fontWeight = FontWeight.SemiBold) }
                        }
                    }

                    // ── Passenger list ───────────────────────────────
                    val approved = r.passengers?.filter { it.status == "approved" } ?: emptyList()
                    if (approved.isNotEmpty()) {
                        item { Text("Approved Passengers (${approved.size})",
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                        items(approved) { p ->
                            PassengerRow(p)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PassengerRow(p: com.example.fareshare.network.PassengerResponse) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(p.full_name ?: "User", fontWeight = FontWeight.Medium)
            Text("Trust: ${p.trust_score.toInt()} · NID: ${p.nid_status}",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
        }
        InfoChip(p.status)
    }
}
