package com.africapoa.hubi.data

import com.google.gson.annotations.SerializedName

data class DiscoveryResponseDto(
    @SerializedName("areas") val areas: List<DiscoveryAreaDto>,
    @SerializedName("providers") val providers: List<DiscoveryProviderDto>
)

data class DiscoveryAreaDto(
    val id: Int,
    val name: String,
    val subtitle: String,
    @SerializedName("image_key") val imageKey: String?,
    @SerializedName("image_url") val imageUrl: String?
)

data class DiscoveryProviderDto(
    val id: String,
    val name: String,
    val category: String,
    val since: String,
    @SerializedName("distance_km") val distanceKm: Double,
    @SerializedName("travel_time_minutes") val travelTimeMinutes: Int,
    @SerializedName("sub_services") val subServices: List<ProviderSubServiceDto>?,
    @SerializedName("is_open_now") val isOpenNow: Boolean,
    val rating: Double,
    @SerializedName("area_id") val areaId: Int?,
    @SerializedName("area_name") val areaName: String?,
    @SerializedName("image_key") val imageKey: String?,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("cover_photo_url") val coverPhotoUrl: String?,
    @SerializedName("latitude") val latitude: Double?,
    @SerializedName("longitude") val longitude: Double?,
    @SerializedName("phone_number") val phoneNumber: String?,
    // Service type fields (Phase 2)
    @SerializedName("accepts_home_visits") val acceptsHomeVisits: Boolean = true,
    @SerializedName("accepts_at_location") val acceptsAtLocation: Boolean = false,
    @SerializedName("business_address") val businessAddress: String? = null,
    // Online status
    @SerializedName("last_active_at") val lastActiveAt: String? = null
)

data class ServiceImageDto(
    val id: Int,
    val url: String,
    val caption: String?,
    @SerializedName("display_order") val displayOrder: Int = 0,
    @SerializedName("file_size_bytes") val fileSizeBytes: Int?,
    @SerializedName("width_px") val widthPx: Int?,
    @SerializedName("height_px") val heightPx: Int?,
    @SerializedName("is_primary") val isPrimary: Boolean = false
)

data class ProviderSubServiceDto(
    val id: Int?,  // Service offering ID
    val name: String,
    val price: String,
    val duration: String?,
    @SerializedName("available_from") val availableFrom: String?,
    @SerializedName("available_to") val availableTo: String?,
    val images: List<ServiceImageDto>?
)
