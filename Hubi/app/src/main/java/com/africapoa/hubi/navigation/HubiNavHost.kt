package com.africapoa.hubi.navigation

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.africapoa.hubi.data.DiscoveryResult
import com.africapoa.hubi.data.ServiceOfferingCreateResponse
import com.africapoa.hubi.data.booking.BookingConfirmation
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.preferences.UserProfile
import com.africapoa.hubi.ui.screens.*

/**
 * Main navigation host for the Hubi app.
 *
 * This composable contains the navigation graph and handles routing
 * between all screens in the app.
 */
@Composable
fun HubiNavHost(
    navController: NavHostController,
    startDestination: String,
    // User state
    userProfile: UserProfile,
    userPreferences: UserPreferences,
    currentLanguage: String,
    // Discovery state
    discoveryState: LoadingState<DiscoveryResult>,
    onRetryDiscovery: () -> Unit,
    // Auth state & handlers
    authPhoneNumber: String,
    authLoading: Boolean,
    authError: String?,
    onRequestOTP: (String) -> Unit,
    onVerifyOTP: (String) -> Unit,
    onLogout: () -> Unit,
    // Provider registration
    selectedServiceImages: Map<Pair<Int, Int>, Uri>,
    onPickServiceImage: (Int, Int) -> Unit,
    onRoleUpdated: (String) -> Unit,
    // Profile photo
    onPickProfilePhoto: () -> Unit,
    // Cover photo
    onPickCoverPhoto: () -> Unit,
    // Service portfolio photo (takes service offering ID)
    onPickServicePortfolioPhoto: (Int) -> Unit = {},
    // Service image upload state
    serviceImageUploadingCount: Int = 0,
    serviceImageUploadTrigger: Long = 0L,
    // Profile save
    onSaveProfile: (String, String) -> Unit
) {
    val context = LocalContext.current

    // State for editing service offering (shared between MyServices and EditService screens)
    var editingServiceOffering by remember { mutableStateOf<ServiceOfferingCreateResponse?>(null) }

    // Helper for bottom navigation
    val handleBottomNavigation: (Int) -> Unit = { tabIndex ->
        val route = bottomNavIndexToRoute(tabIndex)
        navController.navigate(route) {
            popUpTo(HubiRoutes.DISCOVER) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // ==================== Auth Flow ====================

        composable(HubiRoutes.LOGIN) {
            LoginScreen(
                onRequestOTP = { phoneNumber ->
                    onRequestOTP(phoneNumber)
                    // Navigation to OTP screen is handled by MainActivity after success
                },
                isLoading = authLoading,
                errorMessage = authError
            )
        }

        composable(
            route = HubiRoutes.OTP_VERIFICATION,
            arguments = HubiRoutes.otpVerificationArgs
        ) { backStackEntry ->
            val phoneNumber = backStackEntry.arguments?.getString("phoneNumber") ?: authPhoneNumber
            OTPVerificationScreen(
                phoneNumber = phoneNumber,
                onVerifyOTP = onVerifyOTP,
                onResendOTP = { onRequestOTP(phoneNumber) },
                onBack = { navController.popBackStack() },
                isLoading = authLoading,
                errorMessage = authError
            )
        }

        // ==================== Main Flow ====================

        composable(HubiRoutes.DISCOVER) {
            DiscoverScreen(
                discoveryState = discoveryState,
                onRetry = onRetryDiscovery,
                onSelectArea = { /* future action */ },
                onSelectProvider = { provider ->
                    navController.navigate(HubiRoutes.providerProfile(provider.id))
                },
                onOpenNow = { provider ->
                    navController.navigate(HubiRoutes.map(providerId = provider.id, areaName = provider.areaName))
                },
                onAreaOpenNow = { area ->
                    navController.navigate(HubiRoutes.map(areaName = area.name))
                },
                onSearch = {},
                currentLanguage = currentLanguage,
                onBottomNavigation = handleBottomNavigation
            )
        }

        composable(
            route = HubiRoutes.MAP,
            arguments = HubiRoutes.mapArgs
        ) { backStackEntry ->
            val providerId = backStackEntry.arguments?.getString("providerId")?.toIntOrNull()
            val areaName = backStackEntry.arguments?.getString("areaName")

            MapScreen(
                providers = discoveryState.dataOrNull()?.providers ?: emptyList(),
                onBack = { navController.popBackStack() },
                onProviderSelected = { provider ->
                    navController.navigate(HubiRoutes.providerProfile(provider.id))
                },
                onBookProvider = { provider ->
                    navController.navigate(HubiRoutes.book(provider.id))
                },
                initialSelectedProviderId = providerId,
                areaName = areaName,
                onBottomNavigation = handleBottomNavigation
            )
        }

        composable(
            route = HubiRoutes.PROVIDER_PROFILE,
            arguments = HubiRoutes.providerProfileArgs,
            deepLinks = HubiRoutes.providerProfileDeepLinks
        ) { backStackEntry ->
            val providerId = backStackEntry.arguments?.getInt("providerId") ?: return@composable

            // Find provider from discovery data
            val provider = discoveryState.dataOrNull()?.providers?.find { it.id == providerId }

            if (provider == null) {
                // TODO: Fetch provider from API if not in discovery cache
                Log.w("HubiNavHost", "Provider $providerId not found in cache")
                navController.popBackStack()
                return@composable
            }

            ProviderProfileScreen(
                provider = provider,
                onBackClick = { navController.popBackStack() },
                onBookClick = { navController.navigate(HubiRoutes.book(providerId)) },
                onCallClick = {
                    provider.phoneNumber?.let { phone ->
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        context.startActivity(intent)
                    }
                }
            )
        }

        composable(
            route = HubiRoutes.BOOK,
            arguments = HubiRoutes.bookArgs
        ) { backStackEntry ->
            val providerId = backStackEntry.arguments?.getInt("providerId") ?: return@composable
            val provider = discoveryState.dataOrNull()?.providers?.find { it.id == providerId }

            if (provider == null) {
                navController.popBackStack()
                return@composable
            }

            // Track booking confirmation for navigation to job status
            var pendingConfirmation by remember { mutableStateOf<BookingConfirmation?>(null) }

            BookProviderScreen(
                provider = provider,
                onBack = { navController.popBackStack() },
                onBookingComplete = { _, confirmation ->
                    // Navigate to job status with the job ID
                    navController.navigate(HubiRoutes.jobStatus(confirmation.jobId)) {
                        popUpTo(HubiRoutes.DISCOVER)
                    }
                },
                onViewMap = { selectedProvider ->
                    navController.navigate(HubiRoutes.map(providerId = selectedProvider.id, areaName = selectedProvider.areaName))
                },
                userName = userProfile.name,
                userPhone = userProfile.phone
            )
        }

        composable(
            route = HubiRoutes.JOB_STATUS,
            arguments = HubiRoutes.jobStatusArgs
        ) { backStackEntry ->
            val jobId = backStackEntry.arguments?.getString("jobId") ?: return@composable

            // TODO: Fetch job details from API using jobId
            // For now, we need to pass the data differently or fetch it
            // This is a limitation - we may need to store active job in a ViewModel

            // Temporary: Navigate back if we don't have job data
            // In a real implementation, JobStatusScreen would fetch by jobId
            Log.w("HubiNavHost", "JobStatus screen needs refactoring to fetch by jobId: $jobId")
            navController.popBackStack()
        }

        // ==================== Profile Section ====================

        composable(HubiRoutes.PROFILE) {
            ProfileScreen(
                userName = userProfile.name.ifBlank { "Mtumiaji wa Hubi" },
                userEmail = userProfile.email.ifBlank { userProfile.phone },
                userPhotoUrl = userProfile.photoUrl,
                userCoverPhotoUrl = userProfile.coverPhotoUrl,
                userRole = userProfile.role,
                userPreferences = userPreferences,
                currentLanguage = currentLanguage,
                onProviderDashboard = {
                    navController.navigate(HubiRoutes.PROVIDER_DASHBOARD)
                },
                onChangeProfilePhoto = onPickProfilePhoto,
                onChangeCoverPhoto = onPickCoverPhoto,
                onNavigate = { destination ->
                    when (destination) {
                        ProfileDestination.MyBookings -> navController.navigate(HubiRoutes.MY_BOOKINGS)
                        ProfileDestination.BecomeProvider -> navController.navigate(HubiRoutes.PROVIDER_REGISTRATION)
                        ProfileDestination.EditProfile -> navController.navigate(HubiRoutes.EDIT_PROFILE)
                        ProfileDestination.Camera -> onPickProfilePhoto()
                        ProfileDestination.Notifications -> navController.navigate(HubiRoutes.NOTIFICATIONS)
                        ProfileDestination.Favorites -> navController.navigate(HubiRoutes.FAVORITES)
                        ProfileDestination.Payments -> navController.navigate(HubiRoutes.PAYMENTS)
                        ProfileDestination.Reviews -> navController.navigate(HubiRoutes.REVIEWS)
                        ProfileDestination.Help -> navController.navigate(HubiRoutes.HELP)
                        ProfileDestination.About -> navController.navigate(HubiRoutes.ABOUT)
                        ProfileDestination.Logout -> onLogout()
                    }
                },
                onBottomNavigation = handleBottomNavigation
            )
        }

        composable(HubiRoutes.EDIT_PROFILE) {
            EditProfileScreen(
                userName = userProfile.name,
                userEmail = userProfile.email,
                userPhone = userProfile.phone,
                onBack = { navController.popBackStack() },
                onSave = { name, email ->
                    onSaveProfile(name, email)
                    navController.popBackStack()
                }
            )
        }

        composable(HubiRoutes.MY_BOOKINGS) {
            // TODO: Fetch real bookings from BookingRepository
            // For now, show empty state until backend endpoint is implemented
            MyBookingsScreen(
                bookings = emptyList(),
                onBookingClick = { booking ->
                    navController.navigate(HubiRoutes.jobStatus(booking.jobId))
                },
                onContactProvider = { booking ->
                    booking.providerPhone?.let { phone ->
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        context.startActivity(intent)
                    }
                },
                onBottomNavigation = handleBottomNavigation
            )
        }

        composable(HubiRoutes.NOTIFICATIONS) {
            NotificationsScreen(onBack = { navController.popBackStack() })
        }

        composable(HubiRoutes.FAVORITES) {
            FavoritesScreen(
                onBack = { navController.popBackStack() },
                onProviderClick = { providerId ->
                    providerId.toIntOrNull()?.let { id ->
                        navController.navigate(HubiRoutes.providerProfile(id))
                    }
                }
            )
        }

        composable(HubiRoutes.PAYMENTS) {
            PaymentsScreen(onBack = { navController.popBackStack() })
        }

        composable(HubiRoutes.REVIEWS) {
            ReviewsScreen(onBack = { navController.popBackStack() })
        }

        composable(HubiRoutes.HELP) {
            HelpScreen(onBack = { navController.popBackStack() })
        }

        composable(HubiRoutes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        // ==================== Provider Section ====================

        composable(HubiRoutes.PROVIDER_DASHBOARD) {
            ProviderDashboardScreen(
                onNavigateToBookings = { navController.navigate(HubiRoutes.MY_BOOKINGS) },
                onNavigateToEarnings = {
                    // TODO: Navigate to earnings screen
                    Log.d("HubiNavHost", "Navigate to earnings")
                },
                onNavigateToServices = { navController.navigate(HubiRoutes.MY_SERVICES) },
                onNavigateToProfile = { navController.navigate(HubiRoutes.PROFILE) }
            )
        }

        composable(HubiRoutes.PROVIDER_REGISTRATION) {
            ProviderRegistrationScreen(
                authToken = userProfile.authToken ?: "",
                currentRole = userProfile.role,
                onBack = { navController.popBackStack() },
                onRegistrationComplete = { updatedRole ->
                    onRoleUpdated(updatedRole)
                    navController.popBackStack()
                },
                onPickServiceImage = onPickServiceImage,
                selectedServiceImages = selectedServiceImages
            )
        }

        composable(HubiRoutes.MY_SERVICES) {
            MyServicesScreen(
                onBack = { navController.popBackStack() },
                onAddService = { navController.navigate(HubiRoutes.PROVIDER_REGISTRATION) },
                onEditService = { service ->
                    editingServiceOffering = service
                    navController.navigate(HubiRoutes.editService(service.id))
                }
            )
        }

        composable(
            route = HubiRoutes.EDIT_SERVICE,
            arguments = HubiRoutes.editServiceArgs,
            deepLinks = HubiRoutes.editServiceDeepLinks
        ) { backStackEntry ->
            val serviceId = backStackEntry.arguments?.getInt("serviceId") ?: return@composable

            // Use the stored service offering if available
            val offering = editingServiceOffering
            if (offering == null || offering.id != serviceId) {
                // Only navigate back if we're still on this route
                LaunchedEffect(Unit) {
                    Log.w("HubiNavHost", "Service offering $serviceId not in state, navigating back")
                    navController.popBackStack()
                }
                return@composable
            }

            EditServiceScreen(
                offering = offering,
                onBack = {
                    navController.popBackStack()
                    editingServiceOffering = null
                },
                onSaveSuccess = { updatedOffering ->
                    navController.popBackStack()
                    editingServiceOffering = null
                },
                onAddImage = { offeringId ->
                    onPickServicePortfolioPhoto(offeringId)
                },
                uploadingCount = serviceImageUploadingCount,
                imageUploadTrigger = serviceImageUploadTrigger
            )
        }
    }
}
