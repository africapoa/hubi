package com.africapoa.hubi.services

import android.app.NotificationManager
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

/**
 * Centralized notification management for Hubi.
 *
 * Handles:
 * - Consistent notification IDs for job-related notifications
 * - Dismissing notifications when viewed in-app
 * - Tracking foreground state to suppress notifications
 * - Badge counts for bottom navigation
 */
object NotificationHelper {
    private const val TAG = "NotificationHelper"

    // ==================== Foreground State ====================

    private val _isAppInForeground = MutableStateFlow(false)
    val isAppInForeground: StateFlow<Boolean> = _isAppInForeground.asStateFlow()

    fun setAppForeground(isForeground: Boolean) {
        _isAppInForeground.value = isForeground
        Log.d(TAG, "App foreground state: $isForeground")
    }

    // ==================== Badge Counts ====================

    data class BadgeCounts(
        val bookings: Int = 0,      // New job status updates (for customers)
        val dashboard: Int = 0,     // New booking requests (for providers)
        val profile: Int = 0        // Sum of bookings + dashboard
    )

    private val _badgeCounts = MutableStateFlow(BadgeCounts())
    val badgeCounts: StateFlow<BadgeCounts> = _badgeCounts.asStateFlow()

    /**
     * Increment badge for new booking request (provider side).
     */
    fun incrementDashboardBadge() {
        _badgeCounts.update { current ->
            current.copy(
                dashboard = current.dashboard + 1,
                profile = current.bookings + current.dashboard + 1
            )
        }
        Log.d(TAG, "Dashboard badge incremented: ${_badgeCounts.value}")
    }

    /**
     * Increment badge for job status update (customer side).
     */
    fun incrementBookingsBadge() {
        _badgeCounts.update { current ->
            current.copy(
                bookings = current.bookings + 1,
                profile = current.bookings + 1 + current.dashboard
            )
        }
        Log.d(TAG, "Bookings badge incremented: ${_badgeCounts.value}")
    }

    /**
     * Set dashboard badge to exact count (sync with server).
     * Call this when fetching provider stats to ensure badge matches reality.
     */
    fun setDashboardBadge(count: Int) {
        _badgeCounts.update { current ->
            current.copy(
                dashboard = count,
                profile = current.bookings + count
            )
        }
        Log.d(TAG, "Dashboard badge set to: $count")
    }

    /**
     * Set bookings badge to exact count (sync with server).
     * Call this when fetching customer bookings to ensure badge matches reality.
     */
    fun setBookingsBadge(count: Int) {
        _badgeCounts.update { current ->
            current.copy(
                bookings = count,
                profile = count + current.dashboard
            )
        }
        Log.d(TAG, "Bookings badge set to: $count")
    }

    /**
     * Clear dashboard badge (when provider views dashboard).
     */
    fun clearDashboardBadge() {
        _badgeCounts.update { current ->
            current.copy(
                dashboard = 0,
                profile = current.bookings
            )
        }
        Log.d(TAG, "Dashboard badge cleared")
    }

    /**
     * Clear bookings badge (when user views My Bookings).
     */
    fun clearBookingsBadge() {
        _badgeCounts.update { current ->
            current.copy(
                bookings = 0,
                profile = current.dashboard
            )
        }
        Log.d(TAG, "Bookings badge cleared")
    }

    /**
     * Clear all badges.
     */
    fun clearAllBadges() {
        _badgeCounts.value = BadgeCounts()
        Log.d(TAG, "All badges cleared")
    }

    // ==================== Notification IDs ====================

    /**
     * Generate a consistent notification ID from job ID.
     * This allows us to cancel specific job notifications.
     */
    fun getNotificationIdForJob(jobId: String): Int {
        return abs(jobId.hashCode())
    }

    /**
     * Dismiss any notification for a specific job.
     * Call this when the job status is viewed in-app.
     */
    fun dismissJobNotification(context: Context, jobId: String) {
        val notificationId = getNotificationIdForJob(jobId)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(notificationId)
        Log.d(TAG, "Dismissed notification for job: $jobId (id: $notificationId)")
    }

    /**
     * Dismiss all Hubi notifications.
     */
    fun dismissAllNotifications(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancelAll()
        Log.d(TAG, "Dismissed all notifications")
    }
}
