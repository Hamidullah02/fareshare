package com.example.fareshare.rides

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.*
import com.example.fareshare.ui.theme.*
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch


private val VEHICLE_TYPES = listOf("CNG", "Bike", "Car", "Rickshaw", "EasyBike")
private val GENDER_PREFS = listOf("any", "male", "female")
private val MAX_PASSENGERS_BY_VEHICLE = mapOf(
    "CNG" to 3, "Bike" to 1, "Car" to 4, "Rickshaw" to 2, "EasyBike" to 3
)

/**
 * Create Ride — three-step flow:
 * Step 1: Map — tap to set pickup and destination pins
 * Step 2: Route Selection — pick from 2-3 Google Routes API options
 * Step 3: Ride Details — fill in vehicle, time, preferences and post
 */
@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRideScreen(
    accessToken: String,
    onRideCreated: (rideId: String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val bearer = "Bearer $accessToken"

    // Step state (1 = map, 2 = route selection, 3 = details)
    var step by remember { mutableIntStateOf(1) }

    // Map pins
    var pickupPin by remember { mutableStateOf<LatLng?>(null) }
    var destPin by remember { mutableStateOf<LatLng?>(null) }
    var pickingDestination by remember { mutableStateOf(false) }

    // Route options
    var routeOptions by remember { mutableStateOf<List<RouteOption>>(emptyList()) }
    var selectedRouteIndex by remember { mutableIntStateOf(0) }
    var isLoadingRoutes by remember { mutableStateOf(false) }

    // Ride details
    var pickupAddress by remember { mutableStateOf("") }
    var destAddress by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("CNG") }
    var genderPref by remember { mutableStateOf("any") }
    var communityOnly by remember { mutableStateOf(false) }
    var fareText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var scheduledAt by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(23.8103, 90.4125), 12f)
    }

    val stepTitle = when (step) {
        1 -> "Set Pickup & Destination"
        2 -> "Choose a Route"
        else -> "Ride Details"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stepTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        when (step) {
                            3 -> step = 2
                            2 -> step = 1
                            else -> onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { padding ->
        when (step) {
            // ═══════════════════════════════════════════════════════
            // STEP 1: MAP PINS
            // ═══════════════════════════════════════════════════════
            1 -> {
                Box(Modifier.fillMaxSize().padding(padding)) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraState,
                        onMapClick = { latLng ->
                            if (!pickingDestination) {
                                pickupPin = latLng
                                pickupAddress = "Lat: ${String.format("%.4f", latLng.latitude)}, " +
                                        "Lng: ${String.format("%.4f", latLng.longitude)}"
                            } else {
                                destPin = latLng
                                destAddress = "Lat: ${String.format("%.4f", latLng.latitude)}, " +
                                        "Lng: ${String.format("%.4f", latLng.longitude)}"
                            }
                        }
                    ) {
                        pickupPin?.let {
                            Marker(state = MarkerState(position = it), title = "Pickup")
                        }
                        destPin?.let {
                            Marker(state = MarkerState(position = it), title = "Destination")
                        }
                    }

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
                                .background(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                    MaterialTheme.shapes.medium
                                )
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !pickingDestination,
                                onClick = { pickingDestination = false },
                                label = { Text("📍 ${if (pickupPin != null) "Pickup set" else "Set Pickup"}") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = pickingDestination,
                                onClick = { pickingDestination = true },
                                label = { Text("🏁 ${if (destPin != null) "Dest set" else "Set Dest"}") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (pickupPin == null) { error = "Tap to set your pickup location"; return@Button }
                                if (destPin == null) { error = "Tap to set your destination"; return@Button }
                                error = null
                                isLoadingRoutes = true
                                step = 2

                                // Fetch route options
                                scope.launch {
                                    try {
                                        val resp = ApiClient.api.getRouteOptions(
                                            bearer,
                                            RouteOptionsRequest(
                                                origin_lat = pickupPin!!.latitude,
                                                origin_lng = pickupPin!!.longitude,
                                                destination_lat = destPin!!.latitude,
                                                destination_lng = destPin!!.longitude
                                            )
                                        )
                                        routeOptions = resp.routes
                                        selectedRouteIndex = 0
                                        // Pre-fill fare from first route
                                        if (resp.routes.isNotEmpty()) {
                                            fareText = resp.routes[0].estimatedFare.toString()
                                        }
                                    } catch (e: Exception) {
                                        error = e.localizedMessage ?: "Failed to fetch routes"
                                    } finally {
                                        isLoadingRoutes = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) { Text("Find Routes") }
                    }
                }
            }

            // ═══════════════════════════════════════════════════════
            // STEP 2: ROUTE SELECTION
            // ═══════════════════════════════════════════════════════
            2 -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    if (isLoadingRoutes) {
                        // Loading state
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = Teal400,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    "Finding best routes…",
                                    color = TextSecond,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else if (error != null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(error!!, color = RedBright, fontSize = 14.sp)
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(onClick = { step = 1 }) {
                                    Text("Go Back")
                                }
                            }
                        }
                    } else {
                        // Map with polylines
                        Box(Modifier.weight(1f)) {
                            GoogleMap(
                                modifier = Modifier.fillMaxSize(),
                                cameraPositionState = cameraState
                            ) {
                                // Draw all routes
                                routeOptions.forEachIndexed { index, route ->
                                    val points = decodePolyline(route.encodedPolyline)
                                    val isSelected = index == selectedRouteIndex
                                    Polyline(
                                        points = points,
                                        color = if (isSelected) Teal400 else TextMuted.copy(alpha = 0.5f),
                                        width = if (isSelected) 14f else 8f,
                                        zIndex = if (isSelected) 1f else 0f
                                    )
                                }

                                // Markers
                                pickupPin?.let {
                                    Marker(state = MarkerState(position = it), title = "Pickup")
                                }
                                destPin?.let {
                                    Marker(state = MarkerState(position = it), title = "Destination")
                                }
                            }
                        }

                        // Route option cards
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                                .background(Surface1)
                                .padding(vertical = 16.dp)
                        ) {
                            Text(
                                "Select a route",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = White,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            Spacer(Modifier.height(12.dp))

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(routeOptions) { index, route ->
                                    RouteOptionCard(
                                        route = route,
                                        isSelected = index == selectedRouteIndex,
                                        onClick = {
                                            selectedRouteIndex = index
                                            fareText = route.estimatedFare.toString()
                                        }
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = { step = 3 },
                                enabled = routeOptions.isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .height(52.dp)
                            ) {
                                Text("Next: Ride Details", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // ═══════════════════════════════════════════════════════
            // STEP 3: RIDE DETAILS
            // ═══════════════════════════════════════════════════════
            3 -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(pickupAddress, { pickupAddress = it },
                        label = { Text("Pickup Address") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true)
                    OutlinedTextField(destAddress, { destAddress = it },
                        label = { Text("Destination Address") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true)

                    // Vehicle type
                    Text("Vehicle Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VEHICLE_TYPES.forEach { vt ->
                            FilterChip(
                                selected = vehicleType == vt,
                                onClick = { vehicleType = vt },
                                label = { Text(vt, fontSize = 12.sp) }
                            )
                        }
                    }

                    // Scheduled at
                    OutlinedTextField(
                        scheduledAt, { scheduledAt = it },
                        label = { Text("Departure Time") },
                        placeholder = { Text("2025-03-10T09:00:00") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )

                    // Fare (pre-filled from route selection)
                    OutlinedTextField(fareText, { fareText = it },
                        label = { Text("Total Estimated Fare (৳)") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)

                    // Gender preference
                    Text("Passenger Gender", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GENDER_PREFS.forEach { g ->
                            FilterChip(selected = genderPref == g, onClick = { genderPref = g },
                                label = { Text(g.replaceFirstChar { it.uppercase() }) })
                        }
                    }

                    // Community only
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Community members only", Modifier.weight(1f))
                        Switch(communityOnly, { communityOnly = it })
                    }

                    // Notes
                    OutlinedTextField(notesText, { notesText = it },
                        label = { Text("Notes (optional)") },
                        modifier = Modifier.fillMaxWidth(), maxLines = 3)

                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }

                    val maxP = MAX_PASSENGERS_BY_VEHICLE[vehicleType] ?: 2

                    Button(
                        onClick = {
                            val fare = fareText.toIntOrNull()
                            if (fare == null || fare <= 0) { error = "Enter a valid fare"; return@Button }
                            if (scheduledAt.isBlank()) { error = "Set the departure time"; return@Button }
                            if (pickupPin == null || destPin == null) { error = "Map pins not set"; return@Button }
                            error = null
                            isLoading = true

                            // Use the selected route's polyline
                            val selectedPolyline = if (routeOptions.isNotEmpty()) {
                                routeOptions[selectedRouteIndex].encodedPolyline
                            } else {
                                encodeStraightLine(pickupPin!!, destPin!!) // fallback
                            }

                            scope.launch {
                                try {
                                    val ride = ApiClient.api.createRide(
                                        bearer,
                                        CreateRideRequest(
                                            pickup_lat = pickupPin!!.latitude,
                                            pickup_lng = pickupPin!!.longitude,
                                            destination_lat = destPin!!.latitude,
                                            destination_lng = destPin!!.longitude,
                                            pickup_address = pickupAddress,
                                            destination_address = destAddress,
                                            encoded_polyline = selectedPolyline,
                                            scheduled_at = scheduledAt,
                                            vehicle_type = vehicleType,
                                            max_passengers = maxP,
                                            community_only = communityOnly,
                                            gender_preference = genderPref,
                                            estimated_fare = fare,
                                            notes = notesText.ifBlank { null }
                                        )
                                    )
                                    onRideCreated(ride.id)
                                } catch (e: retrofit2.HttpException) {
                                    val errorBody = e.response()?.errorBody()?.string()
                                    error = try {
                                        org.json.JSONObject(errorBody!!).getString("message")
                                    } catch (_: Exception) {
                                        "Server error: ${e.message()}"
                                    }
                                } catch (e: Exception) {
                                    error = e.localizedMessage ?: "Network error"
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        if (isLoading) CircularProgressIndicator(Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        else Text("Post Ride", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ── Route Option Card ─────────────────────────────────────────────

@Composable
private fun RouteOptionCard(
    route: RouteOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) Teal400 else Surface3
    val bgColor = if (isSelected) TealDim.copy(alpha = 0.3f) else Surface2

    Column(
        modifier = Modifier
            .width(180.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable { onClick() }
            .then(
                if (isSelected) Modifier.background(bgColor) else Modifier
            )
            .padding(14.dp)
    ) {
        Text(
            route.description,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = White,
            maxLines = 1
        )
        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniInfoTag("${route.durationMinutes} min", Teal400)
            MiniInfoTag("${route.distanceKm} km", TextSecond)
        }

        Spacer(Modifier.height(8.dp))

        Text(
            "৳${route.estimatedFare}",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = Gold
        )

        if (route.labels.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            route.labels.forEach { label ->
                Text(label, fontSize = 10.sp, color = TextMuted)
            }
        }
    }
}

@Composable
private fun MiniInfoTag(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text,
            fontSize = 11.sp,
            color = color,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Decode a Google encoded polyline string into a list of LatLng points.
 */
private fun decodePolyline(encoded: String): List<LatLng> {
    val poly = mutableListOf<LatLng>()
    var index = 0
    var lat = 0
    var lng = 0

    while (index < encoded.length) {
        var shift = 0
        var result = 0
        var b: Int
        do {
            b = encoded[index++].code - 63
            result = result or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20)
        lat += if (result and 1 != 0) (result shr 1).inv() else result shr 1

        shift = 0
        result = 0
        do {
            b = encoded[index++].code - 63
            result = result or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20)
        lng += if (result and 1 != 0) (result shr 1).inv() else result shr 1

        poly.add(LatLng(lat / 1e5, lng / 1e5))
    }
    return poly
}

/**
 * Fallback: encodes a straight two-point polyline in Google's format.
 */
private fun encodeStraightLine(from: LatLng, to: LatLng): String {
    fun encodeValue(v: Double): String {
        var e = Math.round(v * 1e5).toInt()
        e = e shl 1
        if (e < 0) e = e.inv()
        val sb = StringBuilder()
        while (e >= 0x20) {
            sb.append(((0x20 or (e and 0x1f)) + 63).toChar())
            e = e ushr 5
        }
        sb.append((e + 63).toChar())
        return sb.toString()
    }
    val sb = StringBuilder()
    var prevLat = 0; var prevLng = 0
    for (pt in listOf(from, to)) {
        val lat = Math.round(pt.latitude * 1e5).toInt()
        val lng = Math.round(pt.longitude * 1e5).toInt()
        sb.append(encodeValue((lat - prevLat) / 1e5))
        sb.append(encodeValue((lng - prevLng) / 1e5))
        prevLat = lat; prevLng = lng
    }
    return sb.toString()
}
