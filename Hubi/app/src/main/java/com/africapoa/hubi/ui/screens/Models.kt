package com.africapoa.hubi.ui.screens

data class Area(
    val id: Int,
    val name: String,
    val subtitle: String,
    val imageUrl: String? = null
)

data class ServiceImage(
    val id: Int,
    val url: String,
    val caption: String? = null,
    val displayOrder: Int = 0,
    val fileSizeBytes: Int? = null,
    val widthPx: Int? = null,
    val heightPx: Int? = null,
    val isPrimary: Boolean = false
)

data class ProviderSubService(
    val id: Int? = null,  // Service offering ID (null for legacy hardcoded services)
    val name: String,
    val price: String,
    val duration: String? = null,
    val availableFrom: String? = null,
    val availableTo: String? = null,
    val images: List<ServiceImage> = emptyList()
)

data class ServiceProvider(
    val id: String,  // public_id for URL-safe references
    val name: String,
    val category: String,
    val since: String,
    val distanceKm: Double,
    val travelTimeMinutes: Int,
    val isOpenNow: Boolean,
    val rating: Double,
    val areaId: Int? = null,
    val areaName: String? = null,
    val imageUrl: String? = null,
    val coverPhotoUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val phoneNumber: String? = null,
    val subServices: List<ProviderSubService> = emptyList(),
    // Service type fields (Phase 2)
    val acceptsHomeVisits: Boolean = true,
    val acceptsAtLocation: Boolean = false,
    val businessAddress: String? = null
) {
    val priceSummary: String
        get() = if (subServices.isEmpty()) {
            "Bei inaulizika"
        } else {
            subServices.take(2).joinToString(" • ") { subService ->
                buildString {
                    append(subService.name)
                    append(" ")
                    append(subService.price)
                    subService.duration?.takeIf { it.isNotBlank() }?.let {
                        append(" (")
                        append(it)
                        append(")")
                    }
                }.trim()
            }
        }

    val availabilitySummary: String?
        get() = subServices.firstOrNull()?.let { subService ->
            if (!subService.availableFrom.isNullOrBlank() && !subService.availableTo.isNullOrBlank()) {
                "${subService.availableFrom} - ${subService.availableTo}"
            } else {
                null
            }
        }
}
