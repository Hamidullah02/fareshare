package com.example.fareshare.rides

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.RideResponse
import kotlinx.coroutines.launch

/**
 * My Rides screen — shows rides the user created OR joined.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyRidesScreen(
    accessToken: String,
    currentUserId: String,
    onRideTapped: (rideId: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val bearer = "Bearer $accessToken"

    var rides by remember { mutableStateOf<List<RideResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        scope.launch {
            try {
                rides = ApiClient.api.getMyRides(bearer)
            } catch (e: Exception) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("My Rides", fontWeight = FontWeight.Bold) })
        }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Text("Error: $error", color = MaterialTheme.colorScheme.error)
            }
            rides.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.DirectionsCar, null,
                        Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(0.3f))
                    Spacer(Modifier.height(12.dp))
                    Text("No rides yet",
                        color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                }
            }
            else -> LazyColumn(
                Modifier.padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(rides, key = { it.id }) { ride ->
                    MyRideCard(
                        ride = ride,
                        isCreator = ride.creator_id == currentUserId,
                        onClick = { onRideTapped(ride.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MyRideCard(
    ride: RideResponse,
    isCreator: Boolean,
    onClick: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth().clickable { onClick() },
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (isCreator) Icons.Default.DirectionsCar else Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isCreator) "Created by me" else "Joined",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(ride.status)
            }
            HorizontalDivider(thickness = 0.5.dp)
            Text("${ride.vehicle_type}  ·  ${ride.scheduled_at.take(10)}",
                fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text("📍 ${ride.pickup_address}", fontSize = 13.sp)
            Text("🏁 ${ride.destination_address}", fontSize = 13.sp)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("৳${ride.fare_per_person ?: ride.estimated_fare}/person",
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                val approved = ride.approved_count ?: 0
                Text("${approved + 1} / ${ride.max_passengers + 1} riders",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
            }
        }
    }
}