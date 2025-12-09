package com.africapoa.hubi.data.repository

import android.content.Context
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.data.dto.AcceptRejectRequestDto
import com.africapoa.hubi.data.dto.AcceptRejectResponseDto
import com.africapoa.hubi.data.dto.BookingRequestDto
import com.africapoa.hubi.data.dto.ProviderJobDto
import com.africapoa.hubi.data.dto.ProviderStatsDto
import com.africapoa.hubi.data.dto.UpdateJobStatusRequestDto
import com.africapoa.hubi.data.dto.UpdateJobStatusResponseDto
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.get
import com.africapoa.hubi.utils.patch
import com.africapoa.hubi.utils.post
import com.africapoa.hubi.utils.hubiHeaders
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.first

class ProviderDashboardRepository(private val context: Context) {
    private val gson = Gson()
    private val userPreferences = UserPreferences(context)
    /**
     * Get provider statistics (earnings, ratings, jobs)
     */
    suspend fun getProviderStats(): Result<ProviderStatsDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = get(
                "${BuildConfig.API_URL}/v1/provider/stats",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val stats = gson.fromJson(response, ProviderStatsDto::class.java)
            Result.success(stats)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Get pending booking requests
     */
    suspend fun getBookingRequests(): Result<List<BookingRequestDto>> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = get(
                "${BuildConfig.API_URL}/v1/provider/booking-requests",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val type = object : TypeToken<List<BookingRequestDto>>() {}.type
            val requests = gson.fromJson<List<BookingRequestDto>>(response, type)
            Result.success(requests)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Accept a booking request
     */
    suspend fun acceptBookingRequest(jobId: Int): Result<AcceptRejectResponseDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = post(
                "${BuildConfig.API_URL}/v1/provider/booking-requests/$jobId/accept",
                "",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val result = gson.fromJson(response, AcceptRejectResponseDto::class.java)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Reject a booking request
     */
    suspend fun rejectBookingRequest(jobId: Int, reason: String? = null): Result<AcceptRejectResponseDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val requestBody = AcceptRejectRequestDto(reason = reason)
            val jsonBody = gson.toJson(requestBody)

            val response = post(
                "${BuildConfig.API_URL}/v1/provider/booking-requests/$jobId/reject",
                jsonBody,
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val result = gson.fromJson(response, AcceptRejectResponseDto::class.java)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Get provider's jobs (accepted, in_progress, completed)
     * @param status Filter by status: "active", "accepted", "in_progress", "completed", "all"
     */
    suspend fun getProviderJobs(status: String = "active"): Result<List<ProviderJobDto>> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = get(
                "${BuildConfig.API_URL}/v1/provider/jobs?status=$status",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val type = object : TypeToken<List<ProviderJobDto>>() {}.type
            val jobs = gson.fromJson<List<ProviderJobDto>>(response, type)
            Result.success(jobs ?: emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Update job status (accepted -> in_progress -> completed)
     */
    suspend fun updateJobStatus(jobId: Int, newStatus: String): Result<UpdateJobStatusResponseDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val requestBody = UpdateJobStatusRequestDto(status = newStatus)
            val jsonBody = gson.toJson(requestBody)

            val response = patch(
                "${BuildConfig.API_URL}/v1/provider/jobs/$jobId/status",
                jsonBody,
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val result = gson.fromJson(response, UpdateJobStatusResponseDto::class.java)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Confirm payment received from customer (for completed jobs)
     */
    suspend fun confirmPaymentReceived(jobId: Int): Result<ConfirmPaymentResponseDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = post(
                "${BuildConfig.API_URL}/v1/provider/jobs/$jobId/confirm-payment",
                "",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val result = gson.fromJson(response, ConfirmPaymentResponseDto::class.java)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Submit a review for the customer
     */
    suspend fun submitReview(jobId: Int, rating: Int, comment: String? = null): Result<SubmitReviewResponseDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val requestBody = SubmitReviewRequestDto(rating = rating, comment = comment)
            val jsonBody = gson.toJson(requestBody)

            val response = post(
                "${BuildConfig.API_URL}/v1/provider/jobs/$jobId/review",
                jsonBody,
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val result = gson.fromJson(response, SubmitReviewResponseDto::class.java)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Mark job as en route - provider has started traveling to customer
     * @param jobId The job ID
     * @param lat Optional current latitude for distance calculation
     * @param lng Optional current longitude for distance calculation
     */
    suspend fun markJobEnRoute(jobId: Int, lat: Double? = null, lng: Double? = null): Result<EnRouteResponseDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val requestBody = if (lat != null && lng != null) {
                EnRouteRequestDto(lat = lat, lng = lng)
            } else {
                EnRouteRequestDto()
            }
            val jsonBody = gson.toJson(requestBody)

            val response = post(
                "${BuildConfig.API_URL}/v1/provider/jobs/$jobId/en-route",
                jsonBody,
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val result = gson.fromJson(response, EnRouteResponseDto::class.java)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Mark job as arrived - provider has arrived at service location
     */
    suspend fun markJobArrived(jobId: Int): Result<ArrivedResponseDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = post(
                "${BuildConfig.API_URL}/v1/provider/jobs/$jobId/arrived",
                "{}",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val result = gson.fromJson(response, ArrivedResponseDto::class.java)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Update a job item's status (subservice tracking)
     * @param jobId The job ID
     * @param itemId The item ID
     * @param newStatus "pending", "in_progress", or "completed"
     */
    suspend fun updateJobItemStatus(jobId: Int, itemId: Int, newStatus: String): Result<UpdateJobItemStatusResponseDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val requestBody = UpdateJobItemStatusRequestDto(status = newStatus)
            val jsonBody = gson.toJson(requestBody)

            val response = patch(
                "${BuildConfig.API_URL}/v1/provider/jobs/$jobId/items/$itemId/status",
                jsonBody,
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )
            val result = gson.fromJson(response, UpdateJobItemStatusResponseDto::class.java)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// DTOs for new endpoints
data class ConfirmPaymentResponseDto(
    val success: Boolean,
    val message: String,
    val job_id: Int,
    val platform_fee_status: String
)

data class SubmitReviewRequestDto(
    val rating: Int,
    val comment: String? = null
)

data class SubmitReviewResponseDto(
    val success: Boolean,
    val message: String,
    val review_id: Int
)

// En route tracking DTOs
data class EnRouteRequestDto(
    val lat: Double? = null,
    val lng: Double? = null
)

data class EnRouteResponseDto(
    val success: Boolean,
    val message: String,
    val job_id: Int,
    val new_status: String,
    val distance_km: Double? = null
)

data class ArrivedResponseDto(
    val success: Boolean,
    val message: String,
    val job_id: Int,
    val new_status: String
)

// Job item status update DTOs
data class UpdateJobItemStatusRequestDto(
    val status: String  // "pending", "in_progress", "completed"
)

data class UpdateJobItemStatusResponseDto(
    val success: Boolean,
    val message: String,
    val item_id: Int,
    val new_status: String
)
