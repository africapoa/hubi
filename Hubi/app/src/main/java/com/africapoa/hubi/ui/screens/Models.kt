package com.africapoa.hubi.ui.screens

data class Area(
    val id: Int,
    val name: String,
    val subtitle: String,
    val imageUrl: String? = null
)

data class ServiceProvider(
    val id: Int,
    val name: String,
    val category: String,
    val since: String,
    val distanceKm: Double,
    val travelTimeMinutes: Int,
    val priceLabel: String,
    val isOpenNow: Boolean,
    val rating: Double,
    val areaId: Int? = null,
    val areaName: String? = null,
    val imageUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)
