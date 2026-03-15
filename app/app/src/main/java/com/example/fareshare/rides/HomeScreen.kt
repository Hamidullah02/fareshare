package com.example.fareshare.rides

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.fareshare.ui.theme.*
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.tasks.await

/**
 * Landing page — full-screen map with two floating action cards:
 * "Create a Ride" and "Find a Ride".
 */
@SuppressLint("MissingPermission")
@Composable
fun HomeScreen(
    onCreateRide: () -> Unit,
    onFindRide: () -> Unit
) {
    val context = LocalContext.current

    var userLatLng by remember { mutableStateOf(LatLng(23.8103, 90.4125)) }
    var hasPerms by remember { mutableStateOf(false) }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(userLatLng, 13f)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> hasPerms = result.values.any { it } }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        hasPerms = fine || coarse

        if (!hasPerms) {
            permLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
        } else {
            try {
                val loc = LocationServices.getFusedLocationProviderClient(context)
                    .lastLocation.await()
                if (loc != null) {
                    userLatLng = LatLng(loc.latitude, loc.longitude)
                    cameraState.position = CameraPosition.fromLatLngZoom(userLatLng, 14f)
                }
            } catch (_: Exception) {}
        }
    }

    Box(Modifier.fillMaxSize()) {
        // ── Dark map background ──────────────────────────────────
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            properties = MapProperties(isMyLocationEnabled = hasPerms),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false
            )
        )

        // ── Gradient overlay at bottom ───────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Obsidian.copy(alpha = 0f),
                            Obsidian.copy(alpha = 0.85f),
                            Obsidian
                        )
                    )
                )
        )

        // ── Action cards ─────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Where to?",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = White
            )
            Text(
                "Create a ride or find one along your route",
                fontSize = 14.sp,
                color = TextSecond
            )

            Spacer(Modifier.height(4.dp))

            // Create Ride card
            ActionCard(
                emoji = "🚗",
                title = "Create a Ride",
                subtitle = "Offer your ride and split the fare",
                accentColor = Teal400,
                onClick = onCreateRide
            )

            // Find Ride card
            ActionCard(
                emoji = "🔍",
                title = "Find a Ride",
                subtitle = "Search rides along your route",
                accentColor = Gold,
                onClick = onFindRide
            )
        }
    }
}

@Composable
private fun ActionCard(
    emoji: String,
    title: String,
    subtitle: String,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .clickable { onClick() }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Emoji circle
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 24.sp)
        }

        Spacer(Modifier.width(16.dp))

        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = White)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 13.sp, color = TextSecond)
        }

        Icon(
            Icons.Default.Add,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(22.dp)
        )
    }
}
