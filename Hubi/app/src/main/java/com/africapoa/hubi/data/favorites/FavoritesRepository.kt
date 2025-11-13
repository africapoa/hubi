package com.africapoa.hubi.data.favorites

import android.content.Context
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.getJson
import com.africapoa.hubi.utils.postJson
import com.africapoa.hubi.utils.deleteJson
import com.google.gson.Gson
import kotlinx.coroutines.flow.first

class FavoritesRepository(private val context: Context) {
    private val gson = Gson()
    private val userPreferences = UserPreferences(context)

    suspend fun getFavorites(): Result<List<FavoriteProviderDto>> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = getJson(
                "${BuildConfig.API_URL}/v1/favorites",
                mapOf("Authorization" to "Bearer $token")
            )

            val favoritesResponse = gson.fromJson(response, FavoritesResponse::class.java)
            Result.success(favoritesResponse.favorites)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addFavorite(providerId: String): Result<Boolean> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = postJson(
                "${BuildConfig.API_URL}/v1/favorites/$providerId",
                "",
                mapOf("Authorization" to "Bearer $token")
            )

            val addResponse = gson.fromJson(response, AddFavoriteResponse::class.java)
            Result.success(addResponse.success)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeFavorite(providerId: String): Result<Boolean> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = deleteJson(
                "${BuildConfig.API_URL}/v1/favorites/$providerId",
                mapOf("Authorization" to "Bearer $token")
            )

            val removeResponse = gson.fromJson(response, RemoveFavoriteResponse::class.java)
            Result.success(removeResponse.success)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
