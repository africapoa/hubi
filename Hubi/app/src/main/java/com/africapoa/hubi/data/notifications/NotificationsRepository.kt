package com.africapoa.hubi.data.notifications

import android.content.Context
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.getJson
import com.africapoa.hubi.utils.putJson
import com.google.gson.Gson
import kotlinx.coroutines.flow.first

class NotificationsRepository(private val context: Context) {
    private val gson = Gson()
    private val userPreferences = UserPreferences(context)

    suspend fun getSettings(): Result<NotificationSettingsDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = getJson(
                "${BuildConfig.API_URL}/v1/notifications/settings",
                mapOf("Authorization" to "Bearer $token")
            )

            val settings = gson.fromJson(response, NotificationSettingsDto::class.java)
            Result.success(settings)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateSettings(request: UpdateNotificationSettingsRequest): Result<NotificationSettingsDto> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = putJson(
                "${BuildConfig.API_URL}/v1/notifications/settings",
                gson.toJson(request),
                mapOf("Authorization" to "Bearer $token")
            )

            val settings = gson.fromJson(response, NotificationSettingsDto::class.java)
            Result.success(settings)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
