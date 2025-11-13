package com.africapoa.hubi.data.reviews

import android.content.Context
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.getJson
import com.google.gson.Gson
import kotlinx.coroutines.flow.first

class ReviewsRepository(private val context: Context) {
    private val gson = Gson()
    private val userPreferences = UserPreferences(context)

    suspend fun getMyReviews(): Result<List<UserReviewDto>> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = getJson(
                "${BuildConfig.API_URL}/v1/reviews/my-reviews",
                mapOf("Authorization" to "Bearer $token")
            )

            val reviewsResponse = gson.fromJson(response, UserReviewsResponse::class.java)
            Result.success(reviewsResponse.reviews)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
