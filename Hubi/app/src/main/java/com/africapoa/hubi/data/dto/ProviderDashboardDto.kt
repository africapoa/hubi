package com.africapoa.hubi.data.dto

import com.google.gson.annotations.SerializedName

data class ProviderStatsDto(
    @SerializedName("earnings_today") val earningsToday: Double,
    @SerializedName("earnings_month") val earningsMonth: Double,
    @SerializedName("active_jobs") val activeJobs: Int,
    @SerializedName("completed_jobs") val completedJobs: Int,
    @SerializedName("rating") val rating: Double,
    @SerializedName("total_reviews") val totalReviews: Int,
    @SerializedName("pending_requests") val pendingRequests: Int
)

data class BookingRequestDto(
    @SerializedName("job_id") val jobId: Int,
    @SerializedName("customer_id") val customerId: Int,
    @SerializedName("customer_name") val customerName: String,
    @SerializedName("service") val service: String,
    @SerializedName("description") val description: String?,
    @SerializedName("subservices") val subservices: List<String>?,
    @SerializedName("scheduled_date") val scheduledDate: String?,
    @SerializedName("scheduled_time") val scheduledTime: String?,
    @SerializedName("location_lat") val locationLat: Double?,
    @SerializedName("location_lng") val locationLng: Double?,
    @SerializedName("price") val price: Double,
    @SerializedName("distance_km") val distanceKm: Double,
    @SerializedName("created_at") val createdAt: String
)

data class AcceptRejectRequestDto(
    @SerializedName("reason") val reason: String? = null
)

data class AcceptRejectResponseDto(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("job_id") val jobId: Int,
    @SerializedName("new_status") val newStatus: String
)

data class ProviderJobDto(
    @SerializedName("job_id") val jobId: Int,
    @SerializedName("customer_id") val customerId: Int,
    @SerializedName("customer_name") val customerName: String,
    @SerializedName("customer_phone") val customerPhone: String?,
    @SerializedName("service") val service: String,
    @SerializedName("description") val description: String?,
    @SerializedName("scheduled_date") val scheduledDate: String?,
    @SerializedName("scheduled_time") val scheduledTime: String?,
    @SerializedName("location_lat") val locationLat: Double?,
    @SerializedName("location_lng") val locationLng: Double?,
    @SerializedName("price") val price: Double,
    @SerializedName("status") val status: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String?,
    @SerializedName("platform_fee") val platformFee: Int? = null,
    @SerializedName("platform_fee_status") val platformFeeStatus: String? = null,
    @SerializedName("has_reviewed") val hasReviewed: Boolean = false
)

data class UpdateJobStatusRequestDto(
    @SerializedName("status") val status: String
)

data class UpdateJobStatusResponseDto(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("job_id") val jobId: Int,
    @SerializedName("new_status") val newStatus: String
)
