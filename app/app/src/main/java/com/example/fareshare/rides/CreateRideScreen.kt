package com.example.fareshare.rides

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.CreateRideRequest
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import java.util.*

private val VEHICLE_TYPES = listOf("CNG", "Bike", "Car", "Rickshaw", "EasyBike")
private val GENDER_PREFS = listOf("any", "male", "female")
private val MAX_PASSENGERS_BY_VEHICLE = mapOf(
    "CNG" to 3, "Bike" to 1, "Car" to 4, "Rickshaw" to 2, "EasyBike" to 3
)

/**
 * Create Ride screen — two-step:
 * Step 1: user taps on the map to set pickup and destination
 * Step 2: fill in ride details (vehicle, time, fare, etc.)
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

    // Step state
    var step by remember { mutableIntStateOf(1) }

    // Map pins
    var pickupPin by remember { mutableStateOf<LatLng?>(null) }
    var destPin by remember { mutableStateOf<LatLng?>(null) }
    var pickingDestination by remember { mutableStateOf(false) } // false = placing pickup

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

    // Camera centred on Dhaka
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(23.8103, 90.4125), 12f)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (step == 1) "Set Pickup & Destination" else "Ride Details",
                    fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { if (step == 2) step = 1 else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { padding ->
        if (step == 1) {
            // ── MAP STEP ────────────────────────────────────────────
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

                // Overlay controls
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                    }
                    // Toggle pickup/destination placement
                    Row(
                        Modifier.fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                MaterialTheme.shapes.medium)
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
                            step = 2
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text("Next: Ride Details") }
                }
            }
        } else {
            // ── DETAILS STEP ─────────────────────────────────────────
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Addresses (read-mostly, set from map)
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

                // Scheduled departure — date + time picker
                val context = LocalContext.current
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance()
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        val picked = Calendar.getInstance()
                                        picked.set(year, month, day, hour, minute, 0)
                                        scheduledAt = String.format(
                                            "%04d-%02d-%02dT%02d:%02d:00",
                                            year, month + 1, day, hour, minute
                                        )
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DateRange, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (scheduledAt.isBlank()) "Set Departure Date & Time"
                        else scheduledAt.replace("T", "  ").take(16),
                        fontSize = 14.sp
                    )
                }

                // Fare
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

                        // For MVP: encoded_polyline is a straight line between two points.
                        // In production the app should call Google Directions API here.
                        val straightPolyline = encodeStraightLine(pickupPin!!, destPin!!)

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
                                        encoded_polyline = straightPolyline,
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

/**
 * Encodes a straight two-point polyline in Google's format.
 * Replace this with a real Directions API call for production.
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
