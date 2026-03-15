package com.example.fareshare.rides

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.RideResponse
import com.example.fareshare.ui.theme.*
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch

/**
 * Find / Join Ride flow — two steps:
 * Step 1: Tap map to set your start and end points
 * Step 2: See matching rides whose route covers your journey
 */
@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FindRidesScreen(
    accessToken: String,
    onRideTapped: (rideId: String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val bearer = "Bearer $accessToken"

    var step by remember { mutableIntStateOf(1) }

    // Map pins
    var startPin by remember { mutableStateOf<LatLng?>(null) }
    var endPin by remember { mutableStateOf<LatLng?>(null) }
    var pickingEnd by remember { mutableStateOf(false) }

    // Results
    var rides by remember { mutableStateOf<List<RideResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(23.8103, 90.4125), 12f)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (step == 1) "Set Your Journey" else "Matching Rides",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (step == 2) step = 1 else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { padding ->
        if (step == 1) {
            // ── MAP STEP — set start & end ────────────────────────
            Box(Modifier.fillMaxSize().padding(padding)) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraState,
                    onMapClick = { latLng ->
                        if (!pickingEnd) {
                            startPin = latLng
                        } else {
                            endPin = latLng
                        }
                    }
                ) {
                    startPin?.let {
                        Marker(state = MarkerState(position = it), title = "Your Start")
                    }
                    endPin?.let {
                        Marker(state = MarkerState(position = it), title = "Your End")
                    }
                }

                // Overlay controls
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                    }

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Surface1.copy(alpha = 0.95f))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !pickingEnd,
                            onClick = { pickingEnd = false },
                            label = {
                                Text(
                                    "📍 ${if (startPin != null) "Start set" else "Set Start"}"
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = pickingEnd,
                            onClick = { pickingEnd = true },
                            label = {
                                Text(
                                    "🏁 ${if (endPin != null) "End set" else "Set End"}"
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (startPin == null) {
                                error = "Tap to set your start location"; return@Button
                            }
                            if (endPin == null) {
                                error = "Tap to set your end location"; return@Button
                            }
                            error = null
                            isLoading = true
                            step = 2

                            scope.launch {
                                try {
                                    // Search rides near start with a wide radius
                                    rides = ApiClient.api.getNearbyRides(
                                        bearer,
                                        startPin!!.latitude,
                                        startPin!!.longitude,
                                        3000  // 3km radius
                                    )
                                } catch (e: Exception) {
                                    error = e.localizedMessage ?: "Failed to fetch rides"
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("Search Rides", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            // ── RESULTS STEP — matching rides ─────────────────────
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Obsidian)
            ) {
                // Summary bar
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Rides found",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = White,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isLoading) {
                        Text(
                            "${rides.size} results",
                            fontSize = 12.sp,
                            color = TextSecond
                        )
                    }
                }

                when {
                    isLoading -> {
                        Box(
                            Modifier.fillMaxWidth().height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = Teal400,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    error != null -> {
                        Box(
                            Modifier.fillMaxWidth().height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(error!!, color = RedBright, fontSize = 14.sp)
                        }
                    }
                    rides.isEmpty() -> {
                        Box(
                            Modifier.fillMaxWidth().height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("😔", fontSize = 36.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "No rides match your route right now",
                                    color = TextMuted,
                                    fontSize = 14.sp
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Try a wider area or create your own ride",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(rides, key = { it.id }) { ride ->
                                PremiumRideCard(
                                    ride = ride,
                                    onClick = { onRideTapped(ride.id) }
                                )
                            }
                            item { Spacer(Modifier.height(16.dp)) }
                        }
                    }
                }
            }
        }
    }
}
