package com.example.fareshare.rides

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.network.ApiClient
import com.example.fareshare.network.CreateRideRequest
import com.example.fareshare.ui.theme.Surface1
import com.example.fareshare.ui.theme.Teal400
import com.example.fareshare.ui.theme.TextSecond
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

    var step by remember { mutableIntStateOf(1) }

    var pickupPin by remember { mutableStateOf<LatLng?>(null) }
    var destPin by remember { mutableStateOf<LatLng?>(null) }
    var pickingDestination by remember { mutableStateOf(false) }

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

    // departure UI states
    var selectedDate by remember { mutableStateOf("") }
    var timeInput by remember { mutableStateOf("") }
    var amPm by remember { mutableStateOf("AM") }

    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, day ->
            selectedDate = "$year-${month + 1}-$day"
            scheduledAt = formatDateTime(selectedDate, timeInput, amPm)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(23.8103, 90.4125), 12f)
    }
//    Row(
//        modifier = Modifier
//            .fillMaxWidth()
//            .statusBarsPadding()
//            .padding(horizontal = 16.dp, vertical = 12.dp)
//            .clip(RoundedCornerShape(14.dp))
//            .background(Surface1.copy(alpha = 0.92f))
//            .padding(horizontal = 16.dp, vertical = 12.dp),
//        verticalAlignment = Alignment.CenterVertically
//    ) {
//        Icon(Icons.Default.Search, null, tint = TextSecond, modifier = Modifier.size(20.dp))
//        Spacer(Modifier.width(50.dp))
//        Text("Where are you going?", color = TextSecond, fontSize = 15.sp, modifier = Modifier.weight(1f))
//        Icon(Icons.Default.Tune, null, tint = Teal400, modifier = Modifier.size(20.dp))
//    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (step == 1) "Set Pickup & Destination" else "Ride Details",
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

            Box(Modifier.fillMaxSize().padding(padding)) {

                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraState,
                    onMapClick = { latLng ->

                        if (!pickingDestination) {
                            pickupPin = latLng
                            pickupAddress =
                                "Lat: ${String.format("%.4f", latLng.latitude)}, Lng: ${
                                    String.format(
                                        "%.4f",
                                        latLng.longitude
                                    )
                                }"
                        } else {
                            destPin = latLng
                            destAddress =
                                "Lat: ${String.format("%.4f", latLng.latitude)}, Lng: ${
                                    String.format(
                                        "%.4f",
                                        latLng.longitude
                                    )
                                }"
                        }
                    }
                ) {

                    pickupPin?.let {
                        Marker(
                            state = MarkerState(position = it),
                            title = "Pickup"
                        )
                    }

                    destPin?.let {
                        Marker(
                            state = MarkerState(position = it),
                            title = "Destination"
                        )
                    }
                }

                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {

                    if (error != null) {
                        Text(
                            error!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(4.dp))
                    }

                    Row(
                        Modifier.fillMaxWidth()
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
                            if (pickupPin == null) {
                                error = "Tap to set your pickup location"
                                return@Button
                            }
                            if (destPin == null) {
                                error = "Tap to set your destination"
                                return@Button
                            }
                            error = null
                            step = 2
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("Next: Ride Details")
                    }
                }
            }
        }

        else {

            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                OutlinedTextField(
                    pickupAddress,
                    { pickupAddress = it },
                    label = { Text("Pickup Address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    destAddress,
                    { destAddress = it },
                    label = { Text("Destination Address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(
                    "Vehicle Type",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {

                    VEHICLE_TYPES.forEach { vt ->
                        FilterChip(
                            selected = vehicleType == vt,
                            onClick = { vehicleType = vt },
                            label = { Text(vt, fontSize = 12.sp) }
                        )
                    }
                }

                Text(
                    "Departure Time",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Button(
                    onClick = { datePickerDialog.show() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (selectedDate.isEmpty()) "Select Date" else selectedDate)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {

                    OutlinedTextField(
                        value = timeInput,
                        onValueChange = {
                            timeInput = it
                            scheduledAt = formatDateTime(selectedDate, timeInput, amPm)
                        },
                        label = { Text("Time") },
                        placeholder = { Text("09:00") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    var expanded by remember { mutableStateOf(false) }

                    Box {

                        OutlinedButton(onClick = { expanded = true }) {
                            Text(amPm)
                        }

                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {

                            DropdownMenuItem(
                                text = { Text("AM") },
                                onClick = {
                                    amPm = "AM"
                                    expanded = false
                                    scheduledAt =
                                        formatDateTime(selectedDate, timeInput, amPm)
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("PM") },
                                onClick = {
                                    amPm = "PM"
                                    expanded = false
                                    scheduledAt =
                                        formatDateTime(selectedDate, timeInput, amPm)
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    fareText,
                    { fareText = it },
                    label = { Text("Total Estimated Fare (৳)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(
                    "Passenger Gender",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {

                    GENDER_PREFS.forEach { g ->
                        FilterChip(
                            selected = genderPref == g,
                            onClick = { genderPref = g },
                            label = { Text(g.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {

                    Text("Community members only", Modifier.weight(1f))

                    Switch(communityOnly, { communityOnly = it })
                }

                OutlinedTextField(
                    notesText,
                    { notesText = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }

                val maxP = MAX_PASSENGERS_BY_VEHICLE[vehicleType] ?: 2

                Button(
                    onClick = {

                        val fare = fareText.toIntOrNull()
                        if (fare == null || fare <= 0) {
                            error = "Enter a valid fare"
                            return@Button
                        }

                        if (scheduledAt.isBlank()) {
                            error = "Set the departure time"
                            return@Button
                        }

                        error = null
                        isLoading = true

                        val straightPolyline =
                            encodeStraightLine(pickupPin!!, destPin!!)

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

                            } catch (e: Exception) {
                                error = e.localizedMessage
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {

                    if (isLoading)
                        CircularProgressIndicator(
                            Modifier.size(22.dp),
                            strokeWidth = 2.dp
                        )
                    else
                        Text("Post Ride", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun formatDateTime(date: String, time: String, amPm: String): String {

    if (date.isEmpty() || time.isEmpty()) return ""

    val parts = time.split(":")
    if (parts.size != 2) return ""

    var hour = parts[0].toIntOrNull() ?: return ""
    val minute = parts[1]

    if (amPm == "PM" && hour != 12) hour += 12
    if (amPm == "AM" && hour == 12) hour = 0

    return "${date}T${String.format("%02d", hour)}:${minute}:00"
}

private fun encodeStraightLine(from: LatLng, to: LatLng): String {
    return "${from.latitude},${from.longitude}|${to.latitude},${to.longitude}"
}