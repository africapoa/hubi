package com.africapoa.hubi.data.payments

import android.content.Context
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.get
import com.africapoa.hubi.utils.hubiHeaders
import com.google.gson.Gson
import kotlinx.coroutines.flow.first

class PaymentsRepository(private val context: Context) {
    private val gson = Gson()
    private val userPreferences = UserPreferences(context)

    suspend fun getPaymentHistory(): Result<List<PaymentHistoryDto>> {
        return try {
            val token = userPreferences.profile.first().authToken
            if (token.isNullOrBlank()) {
                return Result.failure(Exception("Not authenticated"))
            }

            val response = get(
                "${BuildConfig.API_URL}/v1/payments/history",
                hubiHeaders(mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Authorization" to "Bearer $token"
                ))
            )

            val historyResponse = gson.fromJson(response, PaymentHistoryResponse::class.java)
            Result.success(historyResponse.payments)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
