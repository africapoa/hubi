package com.africapoa.hubi.data

import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.ui.screens.Area
import com.africapoa.hubi.ui.screens.ProviderSubService
import com.africapoa.hubi.ui.screens.ServiceProvider
import com.africapoa.hubi.utils.get
import com.google.gson.Gson

data class DiscoveryResult(
    val areas: List<Area>,
    val providers: List<ServiceProvider>
)

object DiscoveryRepository {
    private val gson = Gson()

    suspend fun fetchDiscovery(): DiscoveryResult {
        val baseUrl = BuildConfig.API_URL.trimEnd('/')
        val json = get("$baseUrl/v1/discovery")
        val dto = gson.fromJson(json, DiscoveryResponseDto::class.java)
        return dto.toDomain(baseUrl)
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
        latitude = latitude,
        longitude = longitude,
        phoneNumber = phoneNumber,
        subServices = subServices?.map { it.toDomain() } ?: emptyList(),
        // Service type fields (Phase 2)
        acceptsHomeVisits = acceptsHomeVisits,
        acceptsAtLocation = acceptsAtLocation,
        businessAddress = businessAddress
    )
}

private fun ProviderSubServiceDto.toDomain(): ProviderSubService {
    return ProviderSubService(
        name = name,
        price = price,
        duration = duration,
        availableFrom = availableFrom,
        availableTo = availableTo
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
