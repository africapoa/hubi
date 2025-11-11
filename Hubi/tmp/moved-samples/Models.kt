package com.africapoa.hubi.ui.screens

import androidx.annotation.DrawableRes
import com.africapoa.hubi.R

/**
 * UI models shared across the Hubi discovery screens.
 */
data class Area(
    val id: Int,
    val name: String,
    val subtitle: String,
    @DrawableRes val imageRes: Int? = null
)

data class ProviderSubService(
    val name: String,
    val price: String,
    val duration: String? = null,
    val availableFrom: String? = null,
    val availableTo: String? = null
)

data class ServiceProvider(
    val id: Int,
    val name: String,
    val category: String,
    val since: String,
    val distanceKm: Double,
    val travelTimeMinutes: Int,
    val isOpenNow: Boolean,
    val rating: Double,
    val areaId: Int? = null,
    val areaName: String? = null,
    @DrawableRes val imageRes: Int? = null,
    val subServices: List<ProviderSubService> = emptyList()
)

/**
 * Simple preview/sample data. Hook these into @Preview composables as needed.
 */
val sampleAreas = listOf(
    Area(1, "Bonde la Mpiji", "3 services nearby", R.drawable.discover_area_market),
    Area(2, "Mabibo", "5 services nearby", R.drawable.discover_area_health),
    Area(3, "Kinondoni", "2 services nearby", R.drawable.discover_area_city),
    Area(4, "Mbagala", "4 services nearby", R.drawable.discover_area_market)
)

val sampleProviders = listOf(
    ServiceProvider(
        id = 1,
        name = "Bonder Shop",
        category = "General services",
        since = "1998",
        distanceKm = 0.8,
        travelTimeMinutes = 10,
        isOpenNow = true,
        rating = 4.7,
        areaId = 1,
        areaName = "Bonde la Mpiji",
        imageRes = R.drawable.discover_area_market,
        subServices = listOf(
            ProviderSubService("Ufagiaji wa ndani", "TSh 5,000", "30 min", "08:00", "18:00"),
            ProviderSubService("Kupaka dawa", "TSh 8,000", "45 min", "08:00", "18:00")
        )
    ),
    ServiceProvider(
        id = 2,
        name = "Mzibuzi Mjapisi",
        category = "Health clinic",
        since = "2005",
        distanceKm = 1.5,
        travelTimeMinutes = 15,
        isOpenNow = true,
        rating = 4.9,
        areaId = 2,
        areaName = "Mabibo",
        imageRes = R.drawable.discover_area_health,
        subServices = listOf(
            ProviderSubService("Ushauri", "Free", "20 min", "09:00", "17:00")
        )
    ),
    ServiceProvider(
        id = 3,
        name = "Magembe Mletsheni",
        category = "Community support",
        since = "2012",
        distanceKm = 2.3,
        travelTimeMinutes = 22,
        isOpenNow = false,
        rating = 4.3,
        areaId = 3,
        areaName = "Kinondoni",
        imageRes = R.drawable.discover_area_city,
        subServices = listOf(
            ProviderSubService("Huduma ya jamii", "TSh 2,000", "30 min", "09:00", "15:00")
        )
    )
)
