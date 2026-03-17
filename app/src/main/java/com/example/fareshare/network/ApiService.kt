package com.example.fareshare.network

import retrofit2.Response
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.*

// ── Auth request/response ────────────────────────────────────────

data class LoginRequest(val firebaseToken: String)
data class RefreshRequest(val refreshToken: String)
data class LogoutRequest(val refreshToken: String)

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: UserResponse
)
data class RefreshResponse(val accessToken: String)

// ── User models ──────────────────────────────────────────────────

data class UserResponse(
    val id: String,
    val phone_number: String,
    val full_name: String?,
    val gender: String?,
    val date_of_birth: String?,
    val community_tag: String?,
    val profile_photo_url: String?,
    val profile_complete: Boolean = false,
    val nid_status: String,
    val trust_score: Double
)

data class UpdateProfileRequest(
    val full_name: String? = null,
    val gender: String? = null,
    val date_of_birth: String? = null,
    val community_tag: String? = null,
    val profile_photo_url: String? = null
)

data class EmergencyContact(
    val id: String,
    val name: String,
    val phone: String,
    val relationship: String?
)

data class AddContactRequest(
    val name: String,
    val phone: String,
    val relationship: String? = null
)

data class FcmTokenRequest(val fcm_token: String)

// ── Ride models ──────────────────────────────────────────────────

data class CreateRideRequest(
    val pickup_lat: Double,
    val pickup_lng: Double,
    val destination_lat: Double,
    val destination_lng: Double,
    val pickup_address: String,
    val destination_address: String,
    val encoded_polyline: String,
    val scheduled_at: String,          // ISO 8601: "2025-03-10T09:00:00"
    val vehicle_type: String,          // "CNG" | "Bike" | "Car" | "Rickshaw" | "EasyBike"
    val max_passengers: Int,
    val community_only: Boolean = false,
    val gender_preference: String = "any",
    val estimated_fare: Int,
    val notes: String? = null
)

data class RideResponse(
    val id: String,
    val creator_id: String,
    val pickup_lat: Double,
    val pickup_lng: Double,
    val destination_lat: Double,
    val destination_lng: Double,
    val pickup_address: String,
    val destination_address: String,
    val encoded_polyline: String?,
    val scheduled_at: String,
    val vehicle_type: String,
    val max_passengers: Int,
    val community_only: Boolean,
    val gender_preference: String,
    val estimated_fare: Int,
    val fare_per_person: Int?,
    val status: String,
    val notes: String?,
    // Included by getNearbyRides / getMyRides
    val creator_name: String? = null,
    val creator_trust: Double? = null,
    val creator_nid_status: String? = null,
    val creator_photo: String? = null,
    val approved_count: Int? = null,
    // Included by getRideById
    val passengers: List<PassengerResponse>? = null
)

data class PassengerResponse(
    val id: String,
    val status: String,
    val pickup_lat: Double?,
    val pickup_lng: Double?,
    val requested_at: String,
    val user_id: String,
    val full_name: String?,
    val trust_score: Double,
    val nid_status: String,
    val profile_photo_url: String?
)

data class JoinRideRequest(
    val pickup_lat: Double,
    val pickup_lng: Double
)

data class RideRating(
    val rated_user_id: String,
    val score: Int                     // 1–5
)

data class RateRideRequest(
    val ratings: List<RideRating>
)

// ── API endpoints ────────────────────────────────────────────────

interface ApiService {

    // Auth
    @POST("api/auth/session")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("api/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): RefreshResponse

    @POST("api/auth/logout")
    suspend fun logout(@Body body: LogoutRequest)

    // Users
    @GET("api/users/me")
    suspend fun getMe(@Header("Authorization") bearer: String): UserResponse

    @PATCH("api/users/me")
    suspend fun updateMe(
        @Header("Authorization") bearer: String,
        @Body body: UpdateProfileRequest
    ): UserResponse

    @Multipart
    @POST("api/users/me/photo")
    suspend fun uploadPhoto(
        @Header("Authorization") bearer: String,
        @Part image: MultipartBody.Part
    ): UserResponse

    @POST("api/users/me/fcm-token")
    suspend fun saveFcmToken(
        @Header("Authorization") bearer: String,
        @Body body: FcmTokenRequest
    )

    @GET("api/users/me/emergency-contacts")
    suspend fun getEmergencyContacts(@Header("Authorization") bearer: String): List<EmergencyContact>

    @POST("api/users/me/emergency-contacts")
    suspend fun addEmergencyContact(
        @Header("Authorization") bearer: String,
        @Body body: AddContactRequest
    ): EmergencyContact

    @DELETE("api/users/me/emergency-contacts/{id}")
    suspend fun deleteEmergencyContact(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    )

    @GET("api/users/{id}/public")
    suspend fun getPublicProfile(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    ): UserResponse

    // Rides
    @POST("api/rides")
    suspend fun createRide(
        @Header("Authorization") bearer: String,
        @Body body: CreateRideRequest
    ): RideResponse

    @GET("api/rides/nearby")
    suspend fun getNearbyRides(
        @Header("Authorization") bearer: String,
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radius_m") radiusM: Int = 1000
    ): List<RideResponse>

    @GET("api/rides/mine")
    suspend fun getMyRides(@Header("Authorization") bearer: String): List<RideResponse>

    @GET("api/rides/{id}")
    suspend fun getRideById(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    ): RideResponse

    @POST("api/rides/{id}/join")
    suspend fun joinRide(
        @Header("Authorization") bearer: String,
        @Path("id") rideId: String,
        @Body body: JoinRideRequest
    ): PassengerResponse

    @DELETE("api/rides/{id}/leave")
    suspend fun leaveRide(
        @Header("Authorization") bearer: String,
        @Path("id") rideId: String
    )

    @GET("api/rides/{id}/join")
    suspend fun getJoinRequests(
        @Header("Authorization") bearer: String,
        @Path("id") rideId: String
    ): List<PassengerResponse>

    @POST("api/rides/{id}/join/{reqId}/approve")
    suspend fun approveJoinRequest(
        @Header("Authorization") bearer: String,
        @Path("id") rideId: String,
        @Path("reqId") reqId: String
    ): PassengerResponse

    @POST("api/rides/{id}/join/{reqId}/reject")
    suspend fun rejectJoinRequest(
        @Header("Authorization") bearer: String,
        @Path("id") rideId: String,
        @Path("reqId") reqId: String
    ): PassengerResponse

    @PATCH("api/rides/{id}/lock")
    suspend fun lockRide(
        @Header("Authorization") bearer: String,
        @Path("id") rideId: String
    ): RideResponse

    @PATCH("api/rides/{id}/complete")
    suspend fun completeRide(
        @Header("Authorization") bearer: String,
        @Path("id") rideId: String
    ): RideResponse

    @DELETE("api/rides/{id}")
    suspend fun cancelRide(
        @Header("Authorization") bearer: String,
        @Path("id") rideId: String
    )

    @POST("api/rides/{id}/rate")
    suspend fun rateRide(
        @Header("Authorization") bearer: String,
        @Path("id") rideId: String,
        @Body body: RateRideRequest
    )
    @Multipart
    @POST("upload-nid")
    suspend fun uploadNid(
        @Header("Authorization") token: String,
        @Part front: MultipartBody.Part,
        @Part back: MultipartBody.Part
    ): Response<Unit>
}