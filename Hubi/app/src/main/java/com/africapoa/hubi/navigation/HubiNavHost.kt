package com.africapoa.hubi.navigation

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.africapoa.hubi.data.DiscoveryRepository
import com.africapoa.hubi.data.DiscoveryResult
import com.africapoa.hubi.data.ServiceOfferingCreateResponse
import com.africapoa.hubi.data.booking.BookingConfirmation
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.preferences.UserProfile
import com.africapoa.hubi.ui.screens.*
import com.africapoa.hubi.utils.Lang
import com.africapoa.hubi.viewmodel.MainViewModel
import com.africapoa.hubi.services.WebSocketService
import com.africapoa.hubi.services.WebSocketEventType
import com.africapoa.hubi.data.booking.JobStatus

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
    isUploadingProfilePhoto: Boolean = false,
    // Cover photo
    onPickCoverPhoto: () -> Unit,
    isUploadingCoverPhoto: Boolean = false,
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
            val providerId = backStackEntry.arguments?.getString("providerId")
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
            val providerId = backStackEntry.arguments?.getString("providerId") ?: return@composable

            // Find provider from discovery data first
            val cachedProvider = discoveryState.dataOrNull()?.providers?.find { it.id == providerId }

            // State for fetched provider
            var fetchedProvider by remember(providerId) { mutableStateOf<ServiceProvider?>(null) }
            var isLoading by remember(providerId) { mutableStateOf(cachedProvider == null) }
            var hasError by remember(providerId) { mutableStateOf(false) }

            // Fetch provider if not in cache
            LaunchedEffect(providerId, cachedProvider) {
                if (cachedProvider == null && fetchedProvider == null && !hasError) {
                    isLoading = true
                    Log.d("HubiNavHost", "Fetching provider $providerId from API...")
                    val result = DiscoveryRepository.fetchProviderById(providerId)
                    if (result != null) {
                        fetchedProvider = result
                        Log.d("HubiNavHost", "Provider $providerId fetched successfully")
                    } else {
                        hasError = true
                        Log.w("HubiNavHost", "Provider $providerId not found")
                    }
                    isLoading = false
                }
            }

            val provider = cachedProvider ?: fetchedProvider

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                provider != null -> {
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
                else -> {
                    // Provider not found - navigate back
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                }
            }
        }

        composable(
            route = HubiRoutes.BOOK,
            arguments = HubiRoutes.bookArgs
        ) { backStackEntry ->
            val providerId = backStackEntry.arguments?.getString("providerId") ?: return@composable

            // Find provider from discovery data first
            val cachedProvider = discoveryState.dataOrNull()?.providers?.find { it.id == providerId }

            // State for fetched provider
            var fetchedProvider by remember(providerId) { mutableStateOf<ServiceProvider?>(null) }
            var isLoading by remember(providerId) { mutableStateOf(cachedProvider == null) }
            var hasError by remember(providerId) { mutableStateOf(false) }

            // Fetch provider if not in cache
            LaunchedEffect(providerId, cachedProvider) {
                if (cachedProvider == null && fetchedProvider == null && !hasError) {
                    isLoading = true
                    val result = DiscoveryRepository.fetchProviderById(providerId)
                    if (result != null) {
                        fetchedProvider = result
                    } else {
                        hasError = true
                    }
                    isLoading = false
                }
            }

            val provider = cachedProvider ?: fetchedProvider

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                provider != null -> {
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
                else -> {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                }
            }
        }

        composable(
            route = HubiRoutes.JOB_STATUS,
            arguments = HubiRoutes.jobStatusArgs,
            deepLinks = HubiRoutes.jobStatusDeepLinks
        ) { backStackEntry ->
            val jobId = backStackEntry.arguments?.getString("jobId") ?: return@composable

            var jobDetail by remember(jobId) { mutableStateOf<com.africapoa.hubi.data.booking.JobDetail?>(null) }
            var isLoading by remember(jobId) { mutableStateOf(true) }
            var hasError by remember(jobId) { mutableStateOf(false) }

            LaunchedEffect(jobId) {
                isLoading = true
                val detail = com.africapoa.hubi.data.booking.BookingRepository.fetchJobById(jobId)
                if (detail != null) {
                    jobDetail = detail
                } else {
                    hasError = true
                    Log.w("HubiNavHost", "Job $jobId not found")
                }
                isLoading = false
            }

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                jobDetail != null -> {
                    val detail = jobDetail!!
                    // Convert JobDetail to ServiceProvider for JobStatusScreen
                    val provider = ServiceProvider(
                        id = detail.providerId,
                        name = detail.providerName,
                        category = detail.category,
                        since = "",
                        distanceKm = 0.0,
                        travelTimeMinutes = 0,
                        isOpenNow = true,
                        rating = 0.0,
                        imageUrl = detail.providerPhotoUrl,
                        phoneNumber = detail.providerPhone
                    )
                    val confirmation = com.africapoa.hubi.data.booking.BookingConfirmation(
                        jobId = detail.jobId,
                        status = detail.status,
                        providerName = detail.providerName,
                        scheduledAt = detail.scheduledAt,
                        message = null
                    )
                    JobStatusScreen(
                        provider = provider,
                        initialConfirmation = confirmation,
                        onBack = { navController.popBackStack() },
                        onViewOnMap = {
                            navController.navigate(HubiRoutes.map(providerId = detail.providerId))
                        },
                        onConfirmJob = { jobId ->
                            // Navigate to MyBookings which has the confirmation dialog
                            navController.navigate(HubiRoutes.MY_BOOKINGS)
                        }
                    )
                }
                else -> {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                }
            }
        }

        // ==================== Profile Section ====================

        composable(HubiRoutes.PROFILE) {
            ProfileScreen(
                userName = userProfile.name.ifBlank { "Mtumiaji wa Hubi" },
                userEmail = userProfile.email.ifBlank { userProfile.phone },
                userPhotoUrl = MainViewModel.toFullUrl(userProfile.photoUrl),
                userCoverPhotoUrl = MainViewModel.toFullUrl(userProfile.coverPhotoUrl),
                userRole = userProfile.role,
                userPreferences = userPreferences,
                currentLanguage = currentLanguage,
                isUploadingProfilePhoto = isUploadingProfilePhoto,
                isUploadingCoverPhoto = isUploadingCoverPhoto,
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
            var bookings by remember { mutableStateOf<List<BookingItem>>(emptyList()) }
            var isLoading by remember { mutableStateOf(true) }

            // Initial fetch
            LaunchedEffect(Unit) {
                isLoading = true
                val items = com.africapoa.hubi.data.booking.BookingRepository.fetchBookings()
                bookings = items.map { item ->
                    BookingItem(
                        id = item.id,
                        jobId = item.jobId,
                        providerName = item.providerName,
                        providerPhotoUrl = item.providerPhotoUrl,
                        providerPublicId = item.providerPublicId,
                        category = item.category,
                        scheduledDate = item.scheduledAt ?: "",
                        price = "Bei inaulizika",
                        status = item.status,
                        providerPhone = item.providerPhone,
                        publicId = item.jobId  // jobId is already the public_id from API
                    )
                }
                isLoading = false
            }

            // Listen for WebSocket status updates
            LaunchedEffect(Unit) {
                WebSocketService.events.collect { event ->
                    if (event.type == WebSocketEventType.JOB_STATUS_CHANGED) {
                        val newStatus = event.data["status"]?.toString()?.let { JobStatus.from(it) }
                        if (newStatus != null) {
                            // Backend sends multiple ID formats - check all of them
                            val eventPublicId = event.data["public_id"]?.toString()
                            val eventFormattedId = event.data["formatted_job_id"]?.toString()
                            val eventNumericId = event.data["job_id"]?.toString()
                            val eventJobId = event.jobId

                            Log.d("MyBookings", "WebSocket event: public_id=$eventPublicId, formatted=$eventFormattedId, numeric=$eventNumericId, topLevel=$eventJobId, status=$newStatus")

                            // Update the booking status in the list
                            bookings = bookings.map { booking ->
                                val isMatch = booking.jobId == eventPublicId ||
                                              booking.jobId == eventFormattedId ||
                                              booking.jobId == eventNumericId ||
                                              booking.jobId == eventJobId ||
                                              booking.publicId == eventPublicId ||
                                              booking.publicId == eventFormattedId ||
                                              booking.publicId == eventNumericId ||
                                              booking.publicId == eventJobId
                                if (isMatch) {
                                    Log.d("MyBookings", "Matched booking ${booking.jobId} -> $newStatus")
                                    booking.copy(status = newStatus)
                                } else {
                                    booking
                                }
                            }
                        }
                    }
                }
            }

            val scope = rememberCoroutineScope()

            MyBookingsScreen(
                bookings = bookings,
                onBookingClick = { booking ->
                    navController.navigate(HubiRoutes.jobStatus(booking.jobId))
                },
                onContactProvider = { booking ->
                    booking.providerPhone?.let { phone ->
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        context.startActivity(intent)
                    }
                },
                onBookAgain = { booking ->
                    // Navigate directly to booking screen with provider ID
                    navController.navigate(HubiRoutes.book(booking.providerPublicId ?: ""))
                },
                onDelete = { booking ->
                    // Remove from local list (optimistic UI)
                    bookings = bookings.filter { it.id != booking.id }
                    android.widget.Toast.makeText(context, Lang.str("myBookings.deleteSuccess"), android.widget.Toast.LENGTH_SHORT).show()
                },
                onConfirmJob = { booking, rating, review ->
                    // Optimistic update - immediately update UI
                    val previousBookings = bookings
                    bookings = bookings.map {
                        if (it.id == booking.id) it.copy(status = com.africapoa.hubi.data.booking.JobStatus.CLIENT_CONFIRMED, rating = rating)
                        else it
                    }

                    // API call in background
                    scope.launch {
                        val jobId = booking.publicId ?: booking.jobId
                        val result = com.africapoa.hubi.data.booking.BookingRepository.clientConfirmJob(
                            jobId = jobId,
                            rating = rating,
                            review = review
                        )
                        if (!result.success) {
                            // Revert on failure
                            bookings = previousBookings
                            android.widget.Toast.makeText(context, result.message, android.widget.Toast.LENGTH_SHORT).show()
                        }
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
                    navController.navigate(HubiRoutes.providerProfile(providerId))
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
                onNavigateToProfile = { navController.navigate(HubiRoutes.PROFILE) },
                onNavigateToJobs = { navController.navigate(HubiRoutes.PROVIDER_JOBS) }
            )
        }

        composable(HubiRoutes.PROVIDER_JOBS) {
            ProviderJobsScreen(
                onBack = { navController.popBackStack() },
                onJobClick = { jobId ->
                    navController.navigate(HubiRoutes.providerJobDetail(jobId))
                }
            )
        }

        composable(
            route = HubiRoutes.PROVIDER_JOB_DETAIL,
            arguments = HubiRoutes.providerJobDetailArgs
        ) { backStackEntry ->
            val jobId = backStackEntry.arguments?.getString("jobId") ?: return@composable

            ProviderJobDetailScreen(
                jobId = jobId,
                onBack = { navController.popBackStack() }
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
