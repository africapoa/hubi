package com.africapoa.hubi.data.favorites

import com.google.gson.annotations.SerializedName

data class FavoriteProviderDto(
    @SerializedName("provider_id") val providerId: String,
    @SerializedName("name") val name: String,
    @SerializedName("category") val category: String,
    @SerializedName("rating") val rating: Double,
    @SerializedName("jobs_completed") val jobsCompleted: Int,
    @SerializedName("hourly_rate") val hourlyRate: Double?,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("distance_km") val distanceKm: Double?,
    @SerializedName("is_open_now") val isOpenNow: Boolean
)

data class FavoritesResponse(
    @SerializedName("favorites") val favorites: List<FavoriteProviderDto>
)

data class AddFavoriteResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String
)

data class RemoveFavoriteResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String
)
