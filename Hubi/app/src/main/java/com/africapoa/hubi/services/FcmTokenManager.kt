package com.africapoa.hubi.services

import android.content.Context
import android.util.Log
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.postJson
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

/**
 * Manages FCM token registration with the backend.
 */
object FcmTokenManager {
    private const val TAG = "FcmTokenManager"

    /**
     * Get the current FCM token and send it to the server.
     * Should be called after successful login.
     */
    suspend fun registerToken(context: Context) {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            Log.d(TAG, "Got FCM token: ${token.take(20)}...")
            sendTokenToServer(context, token)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get FCM token", e)
        }
    }

    /**
     * Send FCM token to the backend server.
     */
    suspend fun sendTokenToServer(context: Context, fcmToken: String) {
        try {
            val userPreferences = UserPreferences(context)
            val profile = userPreferences.profile.first()
            val authToken = profile.authToken

            if (authToken.isNullOrBlank()) {
                Log.d(TAG, "No auth token, storing FCM token for later")
                HubiFirebaseMessagingService.pendingToken
                return
            }

            val url = "${BuildConfig.API_URL}/v1/auth/fcm-token"
            val body = """{"fcm_token": "$fcmToken"}"""

            Log.d(TAG, "Sending FCM token to server...")
            val response = postJson(
                url,
                body,
                mapOf("Authorization" to "Bearer $authToken")
            )

            if (response.contains("success")) {
                Log.d(TAG, "FCM token registered successfully")
                HubiFirebaseMessagingService.clearPendingToken()
            } else {
                Log.w(TAG, "FCM token registration response: $response")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send FCM token to server", e)
        }
    }

    /**
     * Send any pending token that was received before login.
     */
    suspend fun sendPendingToken(context: Context) {
        HubiFirebaseMessagingService.pendingToken?.let { token ->
            Log.d(TAG, "Sending pending FCM token...")
            sendTokenToServer(context, token)
        }
    }
}
