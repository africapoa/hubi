package com.africapoa.hubi.data.favorites

import android.content.Context
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.get
import com.africapoa.hubi.utils.post
import com.africapoa.hubi.utils.delete
import com.africapoa.hubi.utils.hubiHeaders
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

            val response = get(
                "${BuildConfig.API_URL}/v1/favorites",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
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

            val response = post(
                "${BuildConfig.API_URL}/v1/favorites/$providerId",
                "",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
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

            val response = delete(
                "${BuildConfig.API_URL}/v1/favorites/$providerId",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )

            val removeResponse = gson.fromJson(response, RemoveFavoriteResponse::class.java)
            Result.success(removeResponse.success)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
