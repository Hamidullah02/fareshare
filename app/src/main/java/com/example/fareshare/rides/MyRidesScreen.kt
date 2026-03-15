package com.example.fareshare.rides

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.RideResponse
import kotlinx.coroutines.launch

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
            TopAppBar(
                title = {
                    Text(
                        "My Rides",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            )
        }
    ) { padding ->

        when {

            isLoading -> Box(
                Modifier.fillMaxSize().padding(padding),
                Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            error != null -> Box(
                Modifier.fillMaxSize().padding(padding),
                Alignment.Center
            ) {
                Text("Error: $error", color = MaterialTheme.colorScheme.error)
            }

            rides.isEmpty() -> Box(
                Modifier.fillMaxSize().padding(padding),
                Alignment.Center
            ) {

                Column(horizontalAlignment = Alignment.CenterHorizontally) {

                    Icon(
                        Icons.Default.DirectionsCar,
                        null,
                        Modifier.size(70.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = .4f)
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "No rides yet",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        "Create or join a ride to see it here",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(.6f)
                    )
                }
            }

            else -> LazyColumn(
                Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                items(rides, key = { it.id }) { ride ->

                    PremiumRideCard(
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
fun PremiumRideCard(
    ride: RideResponse,
    isCreator: Boolean,
    onClick: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },

        shape = RoundedCornerShape(16.dp),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {

        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row(verticalAlignment = Alignment.CenterVertically) {

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(.15f),
                            CircleShape
                        ),

                    contentAlignment = Alignment.Center
                ) {

                    Text(vehicleEmoji(ride.vehicle_type), fontSize = 20.sp)
                }

                Spacer(Modifier.width(10.dp))

                Column(Modifier.weight(1f)) {

                    Text(
                        ride.vehicle_type,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    Text(
                        ride.scheduled_at.take(10),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(.6f)
                    )
                }

                StatusChip(ride.status)
            }

            Divider()

            Text(
                "📍 ${ride.pickup_address}",
                fontSize = 13.sp
            )

            Text(
                "🏁 ${ride.destination_address}",
                fontSize = 13.sp
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    "৳${ride.fare_per_person ?: ride.estimated_fare}/person",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                val approved = ride.approved_count ?: 0

                Text(
                    "${approved + 1}/${ride.max_passengers + 1} riders",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(.6f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {

                MiniTag(
                    if (isCreator) "Creator" else "Joined",
                    MaterialTheme.colorScheme.primary.copy(.15f),
                    MaterialTheme.colorScheme.primary
                )

                val seatsLeft = ride.max_passengers - (ride.approved_count ?: 0)

                MiniTag(
                    "$seatsLeft seats left",
                    Color.LightGray.copy(.3f),
                    MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun MiniTag(text: String, bg: Color, fg: Color) {

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {

        Text(
            text,
            fontSize = 11.sp,
            color = fg,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun vehicleEmoji(type: String) = when (type) {
    "CNG" -> "🛺"
    "Bike" -> "🏍️"
    "Car" -> "🚗"
    "Rickshaw" -> "🚲"
    "EasyBike" -> "⚡"
    else -> "🚗"
}