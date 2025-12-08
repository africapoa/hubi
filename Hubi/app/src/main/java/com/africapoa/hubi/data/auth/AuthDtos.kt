package com.africapoa.hubi.data.auth

import com.google.gson.annotations.SerializedName

// Request OTP
data class RequestOTPRequest(
    @SerializedName("phone") val phoneNumber: String
)

data class RequestOTPResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?
)

// Verify OTP
data class VerifyOTPRequest(
    @SerializedName("phone") val phoneNumber: String,
    @SerializedName("code") val otpCode: String
)

data class VerifyOTPResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("token") val token: String?,
    @SerializedName("refresh_token") val refreshToken: String?,
    @SerializedName("user") val user: UserDto?,
    @SerializedName("message") val message: String?
)

data class UserDto(
    @SerializedName("id") val id: String,
    @SerializedName("phone_number") val phoneNumber: String,
    @SerializedName("name") val name: String?,
    @SerializedName("email") val email: String?,
    @SerializedName("photo_url") val photoUrl: String?,
    @SerializedName("cover_photo_url") val coverPhotoUrl: String?,
    @SerializedName("role") val role: String? = "customer"
)

// Register as Provider
data class ProviderRegistrationRequest(
    @SerializedName("business_name") val businessName: String,
    @SerializedName("categories") val categories: List<String>,
    @SerializedName("bio") val bio: String,
    @SerializedName("service_area") val serviceArea: String,
    @SerializedName("years_experience") val yearsExperience: Int,
    // Service location fields (Phase 1)
    @SerializedName("business_address") val businessAddress: String? = null,
    @SerializedName("business_location_lat") val businessLocationLat: Double? = null,
    @SerializedName("business_location_lng") val businessLocationLng: Double? = null,
    @SerializedName("accepts_home_visits") val acceptsHomeVisits: Boolean = true,
    @SerializedName("accepts_at_location") val acceptsAtLocation: Boolean = false
)

data class ProviderRegistrationResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("user") val user: UserDto?
)

// Refresh Token
data class RefreshTokenRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class RefreshTokenResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("token_type") val tokenType: String = "bearer"
)
