package com.example.fareshare.rides

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.RideResponse
import com.example.fareshare.ui.theme.*
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val FILTER_VEHICLES = listOf("All", "CNG", "Car", "Bike", "Rickshaw", "EasyBike")


@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyRidesScreen(
    accessToken: String,
    onRideTapped: (rideId: String) -> Unit,
    onCreateRide: () -> Unit
) {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()
    val bearer  = "Bearer $accessToken"

    var rides      by remember { mutableStateOf<List<RideResponse>>(emptyList()) }
    var isLoading  by remember { mutableStateOf(true) }
    var filter     by remember { mutableStateOf("All") }
    var userLatLng by remember { mutableStateOf(LatLng(23.8103, 90.4125)) }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(userLatLng, 13f)
    }

    var hasPerms by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPerms = result.values.any { it }
    }

    LaunchedEffect(Unit) {
        val fineGranted  = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        hasPerms = fineGranted || coarseGranted

        if (!hasPerms) {
            permLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
        } else {
            try {
                val loc = LocationServices.getFusedLocationProviderClient(context).lastLocation.await()
                if (loc != null) {
                    userLatLng = LatLng(loc.latitude, loc.longitude)
                    cameraState.position = CameraPosition.fromLatLngZoom(userLatLng, 14f)
                }
            } catch (_: Exception) {}
        }

        try {
            rides = ApiClient.api.getNearbyRides(bearer, userLatLng.latitude, userLatLng.longitude, 50000)
        } catch (e: Exception) {
            e.printStackTrace()
            android.util.Log.e("NearbyRides", "Error fetching nearby rides: ${e.message}")
        }
        finally { isLoading = false }
    }

    val displayed = if (filter == "All") rides else rides.filter { it.vehicle_type == filter }

    val peekHeight   = 160.dp
    var expanded     by remember { mutableStateOf(false) }
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val sheetHeight: Dp by animateDpAsState(
        targetValue = if (expanded) screenHeight * 0.62f else peekHeight,
        animationSpec = spring(dampingRatio = 0.8f),
        label = "sheetHeight"
    )

    Box(Modifier.fillMaxSize()) {
<<<<<<< HEAD
        // ── Full-screen dark map
=======
        // ── Full-screen dark map 
>>>>>>> 9e6da0b09b8257203940984973d5d49ab8f69199
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            properties = MapProperties(
                isMyLocationEnabled = hasPerms,
            ),

            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false
            )
        ) {
            // Drop a pin and draw polyline for each nearby ride
            displayed.forEach { ride ->
                Marker(
                    state = MarkerState(LatLng(ride.pickup_lat, ride.pickup_lng)),
                    title = "${ride.vehicle_type} • ৳${ride.fare_per_person ?: ride.estimated_fare}"
                )

                // Draw route polyline
                val route = remember(ride.encoded_polyline) {
                    ride.encoded_polyline?.let { decodePolyline(it) } ?: emptyList()
                }
                if (route.isNotEmpty()) {
                    Polyline(
                        points = route,
                        color = Teal400.copy(alpha = 0.5f),
                        width = 6f
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Surface2)
                .clickable { /* Future: Open search */ }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, null, tint = Teal400, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text("Where to?", color = White, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Icon(Icons.Default.Tune, null, tint = TextSecond, modifier = Modifier.size(20.dp))
        }

        FloatingActionButton(
            onClick = onCreateRide,
            shape = CircleShape,
            containerColor = Teal400,
            contentColor = Obsidian,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = sheetHeight + 16.dp)
        ) {
            Icon(Icons.Default.Add, "Create ride", modifier = Modifier.size(24.dp))
        }

        BottomSheet(
            rides = displayed,
            isLoading = isLoading,
            filter = filter,
            sheetHeight = sheetHeight,
            expanded = expanded,
            onToggle = { expanded = !expanded },
            onFilterChange = { filter = it },
            onRideTapped = onRideTapped
        )
    }
}

@Composable
private fun BoxScope.BottomSheet(
    rides: List<RideResponse>,
    isLoading: Boolean,
    filter: String,
    sheetHeight: Dp,
    expanded: Boolean,
    onToggle: () -> Unit,
    onFilterChange: (String) -> Unit,
    onRideTapped: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Surface1)
<<<<<<< HEAD
            .height(sheetHeight)
=======
            .heightIn(min = 120.dp, max = 450.dp)
            .animateContentSize()
>>>>>>> 9e6da0b09b8257203940984973d5d49ab8f69199
    ) {
        // ── Drag handle — tap to toggle ─────────────────────
        Box(
            Modifier
<<<<<<< HEAD
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {},
                        onVerticalDrag = { _, dragAmount ->
                            // drag up → expand, drag down → collapse
                            if (dragAmount < -12f && !expanded) onToggle()
                            if (dragAmount > 12f && expanded) onToggle()
                        }
                    )
                }
                .clickable { onToggle() }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(width = 48.dp, height = 5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Surface3)
            )
        }
=======
                .padding(top = 12.dp)
                .size(width = 48.dp, height = 5.dp)
                .clip(RoundedCornerShape(50))
                .background(Surface3)
                .align(Alignment.CenterHorizontally)
        )
>>>>>>> 9e6da0b09b8257203940984973d5d49ab8f69199

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Nearby Rides", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = White, modifier = Modifier.weight(1f))
            if (!isLoading) Text("${rides.size} found", fontSize = 12.sp, color = TextSecond)
        }

        // Filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(FILTER_VEHICLES) { v ->
                val selected = filter == v
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) Teal400 else Surface2,
                    modifier = Modifier.clickable { onFilterChange(v) }
                ) {
                    Text(
                        v, fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) Obsidian else TextSecond,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        when {
            isLoading -> Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) {
                CircularProgressIndicator(color = Teal400, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
            }
            rides.isEmpty() -> Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) {
                Text("No rides nearby right now", color = TextMuted, fontSize = 14.sp)
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(rides, key = { it.id }) { ride ->
                    PremiumRideCard(ride = ride, onClick = { onRideTapped(ride.id) })
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun PremiumRideCard(ride: RideResponse, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Surface2),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Vehicle icon circle
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(TealDim.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Text(vehicleEmoji(ride.vehicle_type), fontSize = 24.sp)
            }

            Spacer(Modifier.width(16.dp))

            Column(Modifier.weight(1f)) {
<<<<<<< HEAD
                Text(
                    "${ride.pickup_address.take(22)}…",
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = White
                )
                Text(
                    "→ ${ride.destination_address.take(22)}…",
                    fontSize = 12.sp, color = TextSecond,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniTag(ride.vehicle_type, Teal400.copy(0.15f), Teal400)
                    val seatsLeft = ride.max_passengers - (ride.approved_count ?: 0)
                    MiniTag("$seatsLeft seat${if (seatsLeft != 1) "s" else ""}", Surface3, TextSecond)
                    ride.creator_nid_status?.let { nid ->
                        if (nid == "verified") MiniTag("✓ NID", GreenBright.copy(0.15f), GreenBright)
                    }
=======
            Text(
                "${ride.pickup_address.take(22)}…",
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = White
            )
            Text(
                "→ ${ride.destination_address.take(22)}…",
                fontSize = 12.sp, color = TextSecond,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniTag(ride.vehicle_type, Teal400.copy(0.15f), Teal400)
                val seatsLeft = ride.max_passengers - (ride.approved_count ?: 0)
                MiniTag("$seatsLeft seat${if (seatsLeft != 1) "s" else ""}", Surface3, TextSecond)
                ride.creator_nid_status?.let { nid ->
                    if (nid == "verified") MiniTag("✓ NID", GreenBright.copy(0.15f), GreenBright)
>>>>>>> 9e6da0b09b8257203940984973d5d49ab8f69199
                }
            }

<<<<<<< HEAD
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "৳${ride.fare_per_person ?: ride.estimated_fare}",
                    fontSize = 20.sp, fontWeight = FontWeight.Black, color = Gold
                )
                Text("/person", fontSize = 11.sp, color = TextMuted)
                Spacer(Modifier.height(6.dp))
                Text(
                    ride.scheduled_at.take(10),
                    fontSize = 11.sp, color = TextSecond
                )
            }
=======
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "৳${ride.fare_per_person ?: ride.estimated_fare}",
                fontSize = 20.sp, fontWeight = FontWeight.Black, color = Gold
            )
            Text("/person", fontSize = 11.sp, color = TextMuted)
            Spacer(Modifier.height(6.dp))
            Text(
                ride.scheduled_at.take(10),
                fontSize = 11.sp, color = TextSecond
            )
>>>>>>> 9e6da0b09b8257203940984973d5d49ab8f69199
        }
    }
}
}



@Composable
private fun MiniTag(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(text, fontSize = 10.sp, color = fg, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
    }
}



private fun vehicleEmoji(type: String) = when (type) {
    "CNG"       -> "🛺"
    "Bike"      -> "🏍️"
    "Car"       -> "🚗"
    "Rickshaw"  -> "🚲"
    "EasyBike"  -> "⚡"
    else        -> "🚗"
<<<<<<< HEAD
}
=======
}



>>>>>>> 9e6da0b09b8257203940984973d5d49ab8f69199
