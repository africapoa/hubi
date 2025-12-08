package com.africapoa.hubi.data

import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.ui.screens.Area
import com.africapoa.hubi.ui.screens.ProviderSubService
import com.africapoa.hubi.ui.screens.ServiceImage
import com.africapoa.hubi.ui.screens.ServiceProvider
import com.africapoa.hubi.utils.get
import com.africapoa.hubi.utils.hubiHeaders
import com.google.gson.Gson

data class DiscoveryResult(
    val areas: List<Area>,
    val providers: List<ServiceProvider>
)

object DiscoveryRepository {
    private val gson = Gson()

    suspend fun fetchDiscovery(): DiscoveryResult {
        val baseUrl = BuildConfig.API_URL.trimEnd('/')
        val json = get(
            "$baseUrl/v1/discovery",
            hubiHeaders(mapOf(
                "Content-Type" to "application/json",
                "Accept" to "application/json"
            ))
        )
        val dto = gson.fromJson(json, DiscoveryResponseDto::class.java)
        return dto.toDomain(baseUrl)
    }

    /**
     * Fetch a single provider by public_id - used for deep links.
     * Returns null if provider not found.
     */
    suspend fun fetchProviderById(providerId: String): ServiceProvider? {
        val baseUrl = BuildConfig.API_URL.trimEnd('/')
        return try {
            val json = get(
                "$baseUrl/v1/discovery/provider/$providerId",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json"
                ))
            )
            val dto = gson.fromJson(json, DiscoveryProviderDto::class.java)
            dto?.toDomain(baseUrl, null)
        } catch (e: Exception) {
            null
        }
    }
}

private fun DiscoveryResponseDto.toDomain(baseUrl: String): DiscoveryResult {
    val areaMap = areas.associateBy({ it.id }, { it.toDomain(baseUrl) })
    val providerList = providers.map { dto ->
        dto.toDomain(baseUrl, areaMap[dto.areaId]?.name)
    }
    return DiscoveryResult(
        areas = areaMap.values.toList(),
        providers = providerList
    )
}

private fun DiscoveryAreaDto.toDomain(baseUrl: String): Area {
    return Area(
        id = id,
        name = name,
        subtitle = subtitle,
        imageUrl = resolveImageUrl(baseUrl, imageUrl)
    )
}

private fun DiscoveryProviderDto.toDomain(
    baseUrl: String,
    areaNameFromId: String?
): ServiceProvider {
    return ServiceProvider(
        id = id,
        name = name,
        category = category,
        since = since,
        distanceKm = distanceKm,
        travelTimeMinutes = travelTimeMinutes,
        isOpenNow = isOpenNow,
        rating = rating,
        areaId = areaId,
        areaName = areaName ?: areaNameFromId,
        imageUrl = resolveImageUrl(baseUrl, imageUrl),
        coverPhotoUrl = resolveImageUrl(baseUrl, coverPhotoUrl),
        latitude = latitude,
        longitude = longitude,
        phoneNumber = phoneNumber,
        subServices = subServices?.map { it.toDomain() } ?: emptyList(),
        // Service type fields (Phase 2)
        acceptsHomeVisits = acceptsHomeVisits,
        acceptsAtLocation = acceptsAtLocation,
        businessAddress = businessAddress,
        // Online status
        lastActiveAt = lastActiveAt
    )
}

private fun ProviderSubServiceDto.toDomain(): ProviderSubService {
    return ProviderSubService(
        id = id,
        name = name,
        price = price,
        duration = duration,
        availableFrom = availableFrom,
        availableTo = availableTo,
        images = images?.map { it.toDomain() } ?: emptyList()
    )
}

private fun ServiceImageDto.toDomain(): ServiceImage {
    return ServiceImage(
        id = id,
        url = url,
        caption = caption,
        displayOrder = displayOrder,
        fileSizeBytes = fileSizeBytes,
        widthPx = widthPx,
        heightPx = heightPx,
        isPrimary = isPrimary
    )
}

private fun resolveImageUrl(baseUrl: String, pathOrUrl: String?): String? {
    val raw = pathOrUrl?.takeIf { it.isNotBlank() } ?: return null
    return if (raw.startsWith("http://") || raw.startsWith("https://")) {
        raw
    } else {
        val normalizedBase = baseUrl.trimEnd('/')
        val normalizedPath = if (raw.startsWith("/")) raw else "/$raw"
        normalizedBase + normalizedPath
    }
}
