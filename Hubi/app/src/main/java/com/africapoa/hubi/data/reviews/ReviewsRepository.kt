package com.africapoa.hubi.data.reviews

import android.content.Context
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.get
import com.africapoa.hubi.utils.hubiHeaders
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

            val response = get(
                "${BuildConfig.API_URL}/v1/reviews/my-reviews",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )

            val reviewsResponse = gson.fromJson(response, UserReviewsResponse::class.java)
            Result.success(reviewsResponse.reviews)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
