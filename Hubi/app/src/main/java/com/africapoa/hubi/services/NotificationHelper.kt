package com.africapoa.hubi.services

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

/**
 * Data class for pending job navigation from notifications.
 */
data class PendingJobNavigation(
    val jobId: String,
    val isProvider: Boolean  // true = provider job detail, false = customer job status
)

/**
 * Centralized notification management for Hubi.
 *
 * Handles:
 * - Consistent notification IDs for job-related notifications
 * - Dismissing notifications when viewed in-app
 * - Tracking foreground state to suppress notifications
 * - Badge counts for bottom navigation
 * - Pending job navigation from notification clicks
 */
object NotificationHelper {
    private const val TAG = "NotificationHelper"

    // ==================== Pending Navigation ====================

    private val _pendingJobNavigation = MutableStateFlow<PendingJobNavigation?>(null)
    val pendingJobNavigation: StateFlow<PendingJobNavigation?> = _pendingJobNavigation.asStateFlow()

    /**
     * Set pending job navigation (called when notification is clicked).
     */
    fun setPendingJobNavigation(jobId: String, isProvider: Boolean) {
        _pendingJobNavigation.value = PendingJobNavigation(jobId, isProvider)
        Log.d(TAG, "Pending navigation set: job=$jobId, isProvider=$isProvider")
    }

    /**
     * Clear pending navigation after it's been handled.
     */
    fun clearPendingJobNavigation() {
        _pendingJobNavigation.value = null
        Log.d(TAG, "Pending navigation cleared")
    }

    /**
     * Handle intent from notification click.
     * Call this in Activity.onCreate() and onNewIntent().
     */
    fun handleNotificationIntent(intent: Intent?) {
        val jobId = intent?.getStringExtra("jobId")
        val isProvider = intent?.getBooleanExtra("isProvider", false) ?: false
        if (jobId != null) {
            setPendingJobNavigation(jobId, isProvider)
            // Clear the extras to prevent re-navigation
            intent.removeExtra("jobId")
            intent.removeExtra("isProvider")
        }
    }

    // ==================== Foreground State ====================

    private val _isAppInForeground = MutableStateFlow(false)
    val isAppInForeground: StateFlow<Boolean> = _isAppInForeground.asStateFlow()

    fun setAppForeground(isForeground: Boolean) {
        _isAppInForeground.value = isForeground
        Log.d(TAG, "App foreground state: $isForeground")
    }

    // ==================== Badge Counts ====================

    data class BadgeCounts(
        val bookings: Int = 0,      // New job status updates (for customers) - shown on Miadi tab
        val dashboard: Int = 0      // New booking requests (for providers) - shown on Profile tab
        // Note: Profile badge only shows dashboard count (for providers to check Dashboard)
        // Customers see their badge on Miadi tab only, no duplication
    )

    private val _badgeCounts = MutableStateFlow(BadgeCounts())
    val badgeCounts: StateFlow<BadgeCounts> = _badgeCounts.asStateFlow()

    /**
     * Increment badge for new booking request (provider side).
     * Shows on Profile tab (where Dashboard is accessed).
     */
    fun incrementDashboardBadge() {
        _badgeCounts.update { current ->
            current.copy(dashboard = current.dashboard + 1)
        }
        Log.d(TAG, "Dashboard badge incremented: ${_badgeCounts.value}")
    }

    /**
     * Increment badge for job status update (customer side).
     * Shows on Miadi (bookings) tab only.
     */
    fun incrementBookingsBadge() {
        _badgeCounts.update { current ->
            current.copy(bookings = current.bookings + 1)
        }
        Log.d(TAG, "Bookings badge incremented: ${_badgeCounts.value}")
    }

    /**
     * Set dashboard badge to exact count (sync with server).
     * Call this when fetching provider stats to ensure badge matches reality.
     */
    fun setDashboardBadge(count: Int) {
        _badgeCounts.update { current ->
            current.copy(dashboard = count)
        }
        Log.d(TAG, "Dashboard badge set to: $count")
    }

    /**
     * Set bookings badge to exact count (sync with server).
     * Call this when fetching customer bookings to ensure badge matches reality.
     */
    fun setBookingsBadge(count: Int) {
        _badgeCounts.update { current ->
            current.copy(bookings = count)
        }
        Log.d(TAG, "Bookings badge set to: $count")
    }

    /**
     * Clear dashboard badge (when provider views dashboard).
     */
    fun clearDashboardBadge() {
        _badgeCounts.update { current ->
            current.copy(dashboard = 0)
        }
        Log.d(TAG, "Dashboard badge cleared")
    }

    /**
     * Clear bookings badge (when user views My Bookings).
     */
    fun clearBookingsBadge() {
        _badgeCounts.update { current ->
            current.copy(bookings = 0)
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
