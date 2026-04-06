package com.example.fareshare.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST

// ── Request bodies ──────────────────────────────────────────────

data class LoginRequest(val firebaseToken: String)
data class RefreshRequest(val refreshToken: String)
data class LogoutRequest(val refreshToken: String)

data class UpdateProfileRequest(
    val full_name: String?,
    val gender: String?,
    val date_of_birth: String?,
    val profile_photo_url: String?
)

// ── Response models ─────────────────────────────────────────────

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: UserResponse
)

data class RefreshResponse(val accessToken: String)

data class UserResponse(
    val id: String,
    val phone_number: String,
    val full_name: String?,
    val gender: String?,
    val date_of_birth: String?,
    val profile_photo_url: String?,
    val nid_status: String,
    val trust_score: Int
)

// ── API endpoints ────────────────────────────────────────────────

interface ApiService {

    @POST("api/auth/session")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("api/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): RefreshResponse

    @POST("api/auth/logout")
    suspend fun logout(@Body body: LogoutRequest)

    @GET("api/users/me")
    suspend fun getMe(@Header("Authorization") bearer: String): UserResponse

    @PATCH("api/users/me")
    suspend fun updateMe(
        @Header("Authorization") bearer: String,
        @Body body: UpdateProfileRequest
    ): UserResponse
}
