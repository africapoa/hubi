package com.africapoa.hubi.data.repository

import android.content.Context
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.data.dto.AcceptRejectRequestDto
import com.africapoa.hubi.data.dto.AcceptRejectResponseDto
import com.africapoa.hubi.data.dto.BookingRequestDto
import com.africapoa.hubi.data.dto.ProviderStatsDto
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.deleteJson
import com.africapoa.hubi.utils.getJson
import com.africapoa.hubi.utils.postJson
import com.africapoa.hubi.utils.putJson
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

            val response = getJson(
                "${BuildConfig.API_URL}/v1/provider/stats",
                mapOf("Authorization" to "Bearer $token")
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

            val response = getJson(
                "${BuildConfig.API_URL}/v1/provider/booking-requests",
                mapOf("Authorization" to "Bearer $token")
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

            val response = postJson(
                "${BuildConfig.API_URL}/v1/provider/booking-requests/$jobId/accept",
                "",
                mapOf("Authorization" to "Bearer $token")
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

            val response = postJson(
                "${BuildConfig.API_URL}/v1/provider/booking-requests/$jobId/reject",
                jsonBody,
                mapOf("Authorization" to "Bearer $token")
            )
            val result = gson.fromJson(response, AcceptRejectResponseDto::class.java)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
