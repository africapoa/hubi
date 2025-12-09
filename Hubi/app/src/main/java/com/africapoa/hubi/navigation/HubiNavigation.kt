package com.africapoa.hubi.navigation

import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink

/**
 * Navigation routes for the Hubi app.
 *
 * Each route defines:
 * - route: The navigation path (with optional arguments)
 * - deepLinks: External URIs that open this screen (for shareable screens)
 */
object HubiRoutes {
    // Base deep link URIs
    private const val HTTPS_BASE = "https://hubi.africapoa.com"
    private const val APP_BASE = "hubi://"

    // ==================== Auth Flow ====================
    const val LOGIN = "login"

    const val OTP_VERIFICATION = "otp/{phoneNumber}"
    fun otpVerification(phoneNumber: String) = "otp/$phoneNumber"
    val otpVerificationArgs = listOf(
        navArgument("phoneNumber") { type = NavType.StringType }
    )

    // ==================== Main Flow ====================
    const val DISCOVER = "discover"

    const val MAP = "map?providerId={providerId}&areaName={areaName}"
    fun map(providerId: String? = null, areaName: String? = null): String {
        val params = mutableListOf<String>()
        providerId?.let { params.add("providerId=$it") }
        areaName?.let { params.add("areaName=$it") }
        return if (params.isEmpty()) "map" else "map?${params.joinToString("&")}"
    }
    val mapArgs = listOf(
        navArgument("providerId") {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        },
        navArgument("areaName") {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        }
    )

    // Deep-linkable: Provider Profile
    const val PROVIDER_PROFILE = "provider/{providerId}"
    fun providerProfile(providerId: String) = "provider/$providerId"
    val providerProfileArgs = listOf(
        navArgument("providerId") { type = NavType.StringType }
    )
    val providerProfileDeepLinks = listOf(
        navDeepLink { uriPattern = "$HTTPS_BASE/provider/{providerId}" },
        navDeepLink { uriPattern = "$HTTPS_BASE/p/{providerId}" },
        navDeepLink { uriPattern = "${APP_BASE}provider/{providerId}" }
    )

    // Book Provider (requires providerId)
    const val BOOK = "book/{providerId}"
    fun book(providerId: String) = "book/$providerId"
    val bookArgs = listOf(
        navArgument("providerId") { type = NavType.StringType }
    )

    // Job Status (requires jobId) - Deep-linkable
    const val JOB_STATUS = "job/{jobId}"
    fun jobStatus(jobId: String) = "job/$jobId"
    val jobStatusArgs = listOf(
        navArgument("jobId") { type = NavType.StringType }
    )
    val jobStatusDeepLinks = listOf(
        navDeepLink { uriPattern = "$HTTPS_BASE/j/{jobId}" },
        navDeepLink { uriPattern = "${APP_BASE}job/{jobId}" }
    )

    // ==================== Profile Section ====================
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "profile/edit"
    const val MY_BOOKINGS = "bookings"
    const val NOTIFICATIONS = "notifications"
    const val FAVORITES = "favorites"
    const val PAYMENTS = "payments"
    const val REVIEWS = "reviews"
    const val HELP = "help"
    const val ABOUT = "about"

    // ==================== Provider Section ====================
    const val PROVIDER_DASHBOARD = "provider-dashboard"
    const val PROVIDER_REGISTRATION = "provider/register"
    const val MY_SERVICES = "provider/services"
    const val PROVIDER_JOBS = "provider/jobs"

    // Provider Job Detail (similar to client's JobStatus but for providers)
    const val PROVIDER_JOB_DETAIL = "provider/job/{jobId}"
    fun providerJobDetail(jobId: String) = "provider/job/$jobId"
    val providerJobDetailArgs = listOf(
        navArgument("jobId") { type = NavType.StringType }
    )

    // Deep-linkable: Edit Service
    const val EDIT_SERVICE = "provider/service/{serviceId}"
    fun editService(serviceId: Int) = "provider/service/$serviceId"
    val editServiceArgs = listOf(
        navArgument("serviceId") { type = NavType.IntType }
    )
    val editServiceDeepLinks = listOf(
        navDeepLink { uriPattern = "$HTTPS_BASE/service/{serviceId}" },
        navDeepLink { uriPattern = "${APP_BASE}service/{serviceId}" }
    )
}

/**
 * Destinations that should show the bottom navigation bar.
 */
val bottomNavDestinations = setOf(
    HubiRoutes.DISCOVER,
    HubiRoutes.MAP,
    HubiRoutes.MY_BOOKINGS,
    HubiRoutes.PROFILE
)

/**
 * Maps bottom navigation tab index to route.
 */
fun bottomNavIndexToRoute(index: Int): String = when (index) {
    0 -> HubiRoutes.DISCOVER
    1 -> HubiRoutes.MAP
    2 -> HubiRoutes.MY_BOOKINGS
    3 -> HubiRoutes.PROFILE
    else -> HubiRoutes.DISCOVER
}

/**
 * Maps route to bottom navigation tab index.
 */
fun routeToBottomNavIndex(route: String?): Int = when {
    route == null -> 0
    route.startsWith("discover") -> 0
    route.startsWith("map") -> 1
    route.startsWith("bookings") -> 2
    route.startsWith("profile") -> 3
    else -> -1 // Not a bottom nav destination
}
