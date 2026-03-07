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
import com.example.fareshare.network.RateRideRequest
import com.example.fareshare.network.RideRating
import kotlinx.coroutines.launch

/**
 * Rating screen — shown after a ride is COMPLETED.
 * Loads the ride's passengers (excluding self) and lets the user give 1–5 stars to each.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatingScreen(
    rideId: String,
    currentUserId: String,
    accessToken: String,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val bearer = "Bearer $accessToken"

    var coRiders by remember { mutableStateOf<List<PassengerResponse>>(emptyList()) }
    var scores by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val ride = ApiClient.api.getRideById(bearer, rideId)
            // Include creator as a rateable person if I'm a passenger, and vice versa
            val participants = (ride.passengers ?: emptyList())
                .filter { it.user_id != currentUserId }
            // Add creator if I'm a passenger
            val allRaters = if (ride.creator_id != currentUserId) {
                // I'm a passenger — I can rate the creator too (they appear as a pseudo-PassengerResponse)
                participants // creator not in passenger list, skip for simplicity
            } else {
                participants
            }
            coRiders = allRaters
            scores = allRaters.associate { it.user_id to 5 } // start at 5 stars
        } catch (e: Exception) {
            error = e.message
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rate Your Co-Riders", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    // Allow skip
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            coRiders.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No co-riders to rate")
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onDone) { Text("Done") }
                }
            }
            else -> Column(Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text(
                            "How was the ride with these people?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(0.7f)
                        )
                    }

                    items(coRiders) { rider ->
                        RiderRatingCard(
                            rider = rider,
                            score = scores[rider.user_id] ?: 5,
                            onScoreChanged = { newScore ->
                                scores = scores + (rider.user_id to newScore)
                            }
                        )
                    }

                    error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) } }
                }

                // Submit button
                Column(Modifier.padding(16.dp)) {
                    Button(
                        onClick = {
                            isSubmitting = true
                            error = null
                            scope.launch {
                                try {
                                    val ratings = scores.map { (userId, score) -> RideRating(userId, score) }
                                    ApiClient.api.rateRide(bearer, rideId, RateRideRequest(ratings))
                                    onDone()
                                } catch (e: Exception) {
                                    error = e.message
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = !isSubmitting
                    ) {
                        if (isSubmitting) CircularProgressIndicator(
                            Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        else Text("Submit Ratings", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onDone, Modifier.fillMaxWidth()) {
                        Text("Skip", color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                    }
                }
            }
        }
    }
}

@Composable
private fun RiderRatingCard(
    rider: PassengerResponse,
    score: Int,
    onScoreChanged: (Int) -> Unit
) {
    Card(Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(rider.full_name ?: "Co-rider", fontWeight = FontWeight.SemiBold)
                    Text("Trust Score: ${rider.trust_score.toInt()}",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                }
                Text("$score ★", fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
            }

            // Star row
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                (1..5).forEach { star ->
                    FilterChip(
                        selected = score >= star,
                        onClick = { onScoreChanged(star) },
                        label = { Text("★", fontSize = 20.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                when (score) {
                    1 -> "😠 Very bad"
                    2 -> "😕 Not great"
                    3 -> "😐 Okay"
                    4 -> "🙂 Good"
                    5 -> "😄 Excellent!"
                    else -> ""
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(0.6f)
            )
        }
    }
}
