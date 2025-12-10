package com.africapoa.hubi.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.MainActivity
import com.africapoa.hubi.R
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.postJson
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HubiFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "HubiFCM"
        const val CHANNEL_ID = "hubi_notifications"
        const val CHANNEL_NAME = "Hubi Notifications"

        // Static holder for the new token (to be sent to server after login)
        var pendingToken: String? = null
            private set

        fun clearPendingToken() {
            pendingToken = null
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: ${token.take(20)}...")

        // Store token to be sent to server when user is logged in
        pendingToken = token

        // Try to send to server immediately if we have auth token
        CoroutineScope(Dispatchers.IO).launch {
            FcmTokenManager.sendTokenToServer(applicationContext, token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "Message received from: ${message.from}")

        // Extract notification_id for acknowledgment
        val notificationId = message.data["notification_id"]
        Log.d(TAG, "Notification ID: $notificationId")

        // Get job ID and type for consistent notification tracking
        val jobId = message.data["job_id"]
        val type = message.data["type"]

        // Handle notification payload (shown automatically when app is in background)
        message.notification?.let { notification ->
            Log.d(TAG, "Notification: ${notification.title} - ${notification.body}")
            showNotification(notification.title ?: "Hubi", notification.body ?: "", jobId, type)
        }

        // Handle data payload (always delivered to app)
        if (message.data.isNotEmpty()) {
            Log.d(TAG, "Data payload: ${message.data}")
            handleDataMessage(message.data)
        }

        // Send acknowledgment to server
        notificationId?.let { id ->
            CoroutineScope(Dispatchers.IO).launch {
                acknowledgeNotification(applicationContext, id)
            }
        }
    }

    private fun handleDataMessage(data: Map<String, String>) {
        val type = data["type"]
        val jobId = data["job_id"]
        val status = data["status"]

        Log.d(TAG, "Data message - type: $type, jobId: $jobId, status: $status")

        // Always update badge counts from FCM
        // WebSocket may not be connected reliably, so FCM is the source of truth
        when (type) {
            "job_status_change" -> {
                Log.d(TAG, "Job $jobId status changed to $status")
                NotificationHelper.incrementBookingsBadge()
            }
            "new_booking_request" -> {
                Log.d(TAG, "New booking request: job $jobId")
                NotificationHelper.incrementDashboardBadge()
            }
        }
    }

    private fun showNotification(title: String, body: String, jobId: String? = null, type: String? = null) {
        // Don't show notification if app is in foreground (WebSocket handles it)
        if (NotificationHelper.isAppInForeground.value) {
            Log.d(TAG, "App in foreground, skipping notification display")
            return
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create notification channel for Android O+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Arifa za Hubi"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Create intent to open app when notification is tapped
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            // Add job ID and type for deep linking
            jobId?.let {
                putExtra("jobId", it)
                putExtra("isProvider", type == "new_booking_request")  // Provider notification types
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        // Use consistent notification ID for job-related notifications
        val notificationId = if (jobId != null) {
            NotificationHelper.getNotificationIdForJob(jobId)
        } else {
            System.currentTimeMillis().toInt()
        }
        notificationManager.notify(notificationId, notification)
    }

    /**
     * Send acknowledgment to the server that the notification was received.
     * This helps track delivery and triggers SMS fallback for undelivered critical notifications.
     */
    private suspend fun acknowledgeNotification(context: Context, notificationId: String) {
        try {
            val userPreferences = UserPreferences(context)
            val profile = userPreferences.profile.first()
            val authToken = profile.authToken

            if (authToken.isNullOrBlank()) {
                Log.d(TAG, "No auth token, cannot acknowledge notification")
                return
            }

            val url = "${BuildConfig.API_URL}/v1/notifications/ack"
            val body = """{"notification_id": $notificationId}"""

            Log.d(TAG, "Acknowledging notification $notificationId...")
            val response = postJson(
                url,
                body,
                mapOf("Authorization" to "Bearer $authToken")
            )

            if (response.contains("success")) {
                Log.d(TAG, "Notification $notificationId acknowledged successfully")
            } else {
                Log.w(TAG, "Notification ACK response: $response")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to acknowledge notification $notificationId", e)
        }
    }
}
