package com.africapoa.hubi

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.util.Log
import com.africapoa.hubi.data.DiscoveryRepository
import com.africapoa.hubi.data.DiscoveryResult
import com.africapoa.hubi.ui.screens.*
import com.africapoa.hubi.ui.theme.HubiTheme
import com.africapoa.hubi.data.booking.BookingConfirmation
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.preferences.UserProfile
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import com.africapoa.hubi.data.auth.AuthRepository
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer

class MainActivity : ComponentActivity() {
    // Track which service item is being edited (offeringIndex, itemIndex)
    private val _pendingImageTarget = mutableStateOf<Pair<Int, Int>?>(null)
    private val _selectedServiceImages = mutableStateOf<Map<Pair<Int, Int>, Uri>>(emptyMap())

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            // Save the photo URI to preferences
            val userPreferences = UserPreferences(applicationContext)
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                userPreferences.setPhotoUrl(it.toString())
            }
            Log.d("MainActivity", "Photo selected: $it")
        }
    }

    // Use GetContent instead of PickVisualMedia for better compatibility
    private val serviceImagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        Log.d("MainActivity", "Photo picker callback triggered. URI: $uri")
        uri?.let {
            _pendingImageTarget.value?.let { target ->
                // Associate image with specific service item
                _selectedServiceImages.value = _selectedServiceImages.value + (target to it)
                Log.d("MainActivity", "Service image selected for item ${target.first}:${target.second}: $it")
                _pendingImageTarget.value = null
            }
        } ?: Log.d("MainActivity", "No image selected (URI was null)")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize MapLibre before any MapView is created
        // Don't specify WellKnownTileServer to avoid enforcing API key requirements
        MapLibre.getInstance(applicationContext)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                scrim = android.graphics.Color.parseColor("#2196F3")
            )
        )
        setContent {
            HubiTheme {
                val userPreferences = remember { UserPreferences(applicationContext) }

                // Observe language preference and initialize/switch Lang
                val currentLanguage by userPreferences.language.collectAsState(initial = "swahili")
                androidx.compose.runtime.SideEffect {
                    Lang.init(applicationContext, currentLanguage)
                    Log.d("MainActivity", "Language set to: $currentLanguage")
                }
                val userProfile by userPreferences.profile.collectAsState(
                    initial = UserProfile(
                        name = "Mtumiaji wa Hubi",
                        email = "user@hubi.co.tz",
                        phone = "",
                        isLoggedIn = false
                    )
                )
                val scope = rememberCoroutineScope()

                // Auth state
                var authPhoneNumber by rememberSaveable { mutableStateOf("") }
                var authLoading by remember { mutableStateOf(false) }
                var authError by remember { mutableStateOf<String?>(null) }

                // Service image picker state - directly observe the class-level MutableState
                val selectedServiceImages by _selectedServiceImages

                // Discovery data state management
                var discoveryState by remember {
                    mutableStateOf<LoadingState<DiscoveryResult>>(LoadingState.Loading)
                }

                // Function to fetch discovery data (can be called for retry)
                val fetchDiscoveryData: suspend () -> Unit = {
                    discoveryState = LoadingState.Loading
                    runCatching { DiscoveryRepository.fetchDiscovery() }
                        .onSuccess { data ->
                            discoveryState = LoadingState.Success(data)
                            Log.d("MainActivity", "Discovery data loaded: ${data.providers.size} providers, ${data.areas.size} areas")
                        }
                        .onFailure { error ->
                            Log.e("MainActivity", "Failed to fetch discovery data", error)
                            Log.e("MainActivity", "API URL: ${BuildConfig.API_URL}")
                            Log.e("MainActivity", "Error message: ${error.message}")

                            // Determine error type based on exception
                            val errorType = when {
                                error is java.net.UnknownHostException -> LoadingState.ErrorType.NETWORK
                                error is java.net.SocketTimeoutException -> LoadingState.ErrorType.TIMEOUT
                                error.message?.contains("500") == true -> LoadingState.ErrorType.SERVER
                                error.message?.contains("404") == true -> LoadingState.ErrorType.NOT_FOUND
                                else -> LoadingState.ErrorType.UNKNOWN
                            }

                            val errorMessage = when (errorType) {
                                LoadingState.ErrorType.NETWORK -> "Hakuna muunganisho wa mtandao"
                                LoadingState.ErrorType.SERVER -> "Seva haipo kwa sasa"
                                LoadingState.ErrorType.TIMEOUT -> "Muda umekwisha, jaribu tena"
                                else -> "Kuna tatizo, jaribu tena"
                            }

                            discoveryState = LoadingState.Error(errorMessage, errorType)
                        }
                }

                // Initial data fetch
                LaunchedEffect(Unit) {
                    fetchDiscoveryData()
                }

                // Silent token refresh on app startup (sliding sessions)
                LaunchedEffect(Unit) {
                    val currentRefreshToken = userProfile.refreshToken
                    if (userProfile.isLoggedIn && currentRefreshToken != null) {
                        Log.d("MainActivity", "Attempting silent token refresh...")
                        AuthRepository.refreshAccessToken(currentRefreshToken)
                            .onSuccess { response ->
                                // Save new tokens
                                userPreferences.setAuthToken(response.accessToken)
                                userPreferences.setRefreshToken(response.refreshToken)
                                Log.d("MainActivity", "Token refreshed successfully - session extended")
                            }
                            .onFailure { error ->
                                Log.e("MainActivity", "Token refresh failed", error)
                                // If refresh token is expired (after 1 year), user will need to re-login
                                // The app will naturally show login screen since token is invalid
                            }
                    }
                }

                // Initialize location database on login
                LaunchedEffect(userProfile.isLoggedIn) {
                    if (userProfile.isLoggedIn) {
                        try {
                            Log.d("MainActivity", "Initializing location database...")
                            val success = com.africapoa.hubi.data.location.LocationDatabase.initialize(applicationContext)
                            if (success) {
                                Log.d("MainActivity", "Location database ready")
                            } else {
                                Log.w("MainActivity", "Location database initialization failed - will retry on demand")
                            }
                        } catch (e: Exception) {
                            Log.e("MainActivity", "Error initializing location database", e)
                        }
                    }
                }

                // Determine initial screen based on login status
                val initialScreen = if (userProfile.isLoggedIn) Screen.Discover else Screen.Login
                var currentScreen by rememberSaveable { mutableStateOf(initialScreen) }

                // Auto-navigate to main app when user logs in
                LaunchedEffect(userProfile.isLoggedIn) {
                    if (userProfile.isLoggedIn && currentScreen in listOf(Screen.Login, Screen.OTPVerification)) {
                        currentScreen = Screen.Discover
                    } else if (!userProfile.isLoggedIn && currentScreen !in listOf(Screen.Login, Screen.OTPVerification)) {
                        currentScreen = Screen.Login
                    }
                }
                var previousScreen by rememberSaveable { mutableStateOf(Screen.Discover) }
                var screenBeforeProfile by rememberSaveable { mutableStateOf(Screen.Discover) }
                var initialSelectedProviderId by rememberSaveable { mutableStateOf<Int?>(null) }
                var currentAreaName by rememberSaveable { mutableStateOf<String?>(null) }
                var bookingProvider by remember { mutableStateOf<ServiceProvider?>(null) }
                var profileProvider by remember { mutableStateOf<ServiceProvider?>(null) }
                var activeJob by remember { mutableStateOf<ActiveJobState?>(null) }
                var editingService by remember { mutableStateOf<com.africapoa.hubi.data.ServiceOfferingCreateResponse?>(null) }

                val openMap: () -> Unit = {
                    currentScreen = Screen.Map
                }

                val openBooking: (ServiceProvider) -> Unit = { provider ->
                    bookingProvider = provider
                    previousScreen = currentScreen
                    currentScreen = Screen.Book
                }

                val handleBottomNavigation: (Int) -> Unit = { tabIndex ->
                    currentScreen = when (tabIndex) {
                        0 -> Screen.Discover
                        1 -> Screen.Map
                        2 -> Screen.MyBookings
                        3 -> Screen.Profile
                        else -> Screen.Discover
                    }
                }

                // Auth handlers
                val handleRequestOTP: (String) -> Unit = { phoneNumber ->
                    authPhoneNumber = phoneNumber
                    authLoading = true
                    authError = null
                    scope.launch {
                        AuthRepository.requestOTP(phoneNumber)
                            .onSuccess { response ->
                                authLoading = false
                                if (response.success) {
                                    currentScreen = Screen.OTPVerification
                                } else {
                                    authError = response.message ?: "Imeshindwa kutuma OTP"
                                }
                            }
                            .onFailure { error ->
                                authLoading = false
                                authError = error.message ?: "Hitilafu imetokea. Jaribu tena."
                                Log.e("MainActivity", "OTP request failed", error)
                            }
                    }
                }

                val handleVerifyOTP: (String) -> Unit = { otpCode ->
                    authLoading = true
                    authError = null
                    scope.launch {
                        AuthRepository.verifyOTP(authPhoneNumber, otpCode)
                            .onSuccess { response ->
                                authLoading = false
                                if (response.success && response.token != null && response.user != null) {
                                    // Save auth data
                                    userPreferences.setAuthData(
                                        token = response.token,
                                        refreshToken = response.refreshToken,
                                        userId = response.user.id,
                                        phoneNumber = response.user.phoneNumber,
                                        name = response.user.name,
                                        email = response.user.email,
                                        photoUrl = response.user.photoUrl,
                                        role = response.user.role
                                    )
                                    // Navigation will be handled by LaunchedEffect
                                } else {
                                    authError = response.message ?: "OTP si sahihi"
                                }
                            }
                            .onFailure { error ->
                                authLoading = false
                                authError = error.message ?: "Hitilafu imetokea. Jaribu tena."
                                Log.e("MainActivity", "OTP verification failed", error)
                            }
                    }
                }

                val handleLogout: () -> Unit = {
                    scope.launch {
                        userPreferences.logout()
                        currentScreen = Screen.Login
                        authPhoneNumber = ""
                        authError = null
                    }
                }

                // Handle Android back button
                BackHandler(enabled = currentScreen !in listOf(Screen.Discover, Screen.Login)) {
                    when (currentScreen) {
                        Screen.OTPVerification -> {
                            authError = null
                            currentScreen = Screen.Login
                        }
                        Screen.Book -> {
                            // Restore profileProvider so ProviderProfile screen can display
                            profileProvider = bookingProvider
                            bookingProvider = null
                            currentScreen = previousScreen
                        }
                        Screen.JobStatus -> {
                            activeJob = null
                            currentScreen = Screen.Discover
                        }
                        Screen.Map -> {
                            currentScreen = Screen.Discover
                        }
                        Screen.MyBookings, Screen.Profile -> {
                            currentScreen = Screen.Discover
                        }
                        Screen.ProviderRegistration, Screen.About, Screen.EditProfile,
                        Screen.Notifications, Screen.Favorites, Screen.Payments,
                        Screen.Reviews, Screen.Help, Screen.ProviderDashboard -> {
                            currentScreen = Screen.Profile
                        }
                        Screen.MyServices -> {
                            currentScreen = Screen.ProviderDashboard
                        }
                        Screen.EditService -> {
                            editingService = null
                            currentScreen = Screen.MyServices
                        }
                        Screen.ProviderProfile -> {
                            profileProvider = null
                            currentScreen = screenBeforeProfile
                        }
                        Screen.Login, Screen.Discover -> {
                            // Let the system handle it (exit app)
                        }
                    }
                }

                when (currentScreen) {
                    Screen.Login -> LoginScreen(
                        onRequestOTP = handleRequestOTP,
                        isLoading = authLoading,
                        errorMessage = authError
                    )

                    Screen.OTPVerification -> OTPVerificationScreen(
                        phoneNumber = authPhoneNumber,
                        onVerifyOTP = handleVerifyOTP,
                        onResendOTP = { handleRequestOTP(authPhoneNumber) },
                        onBack = {
                            authError = null
                            currentScreen = Screen.Login
                        },
                        isLoading = authLoading,
                        errorMessage = authError
                    )

                    Screen.Discover -> DiscoverScreen(
                        discoveryState = discoveryState,
                        onRetry = { scope.launch { fetchDiscoveryData() } },
                        onSelectArea = { /* future action */ },
                        onSelectProvider = { provider ->
                            profileProvider = provider
                            screenBeforeProfile = Screen.Discover
                            previousScreen = Screen.Discover
                            currentScreen = Screen.ProviderProfile
                        },
                        onOpenNow = { provider ->
                            initialSelectedProviderId = provider.id
                            currentAreaName = provider.areaName
                            openMap()
                        },
                        onAreaOpenNow = { area ->
                            initialSelectedProviderId = null
                            currentAreaName = area.name
                            openMap()
                        },
                        onSearch = {},
                        currentLanguage = currentLanguage,
                        onBottomNavigation = handleBottomNavigation
                    )

                    Screen.Map -> MapScreen(
                        providers = discoveryState.dataOrNull()?.providers ?: emptyList(),
                            onBack = { currentScreen = Screen.Discover },
                            onProviderSelected = { provider ->
                                profileProvider = provider
                                screenBeforeProfile = Screen.Map
                                previousScreen = Screen.Map
                                currentScreen = Screen.ProviderProfile
                            },
                            onBookProvider = { provider -> openBooking(provider) },
                            initialSelectedProviderId = initialSelectedProviderId,
                            areaName = currentAreaName,
                            onBottomNavigation = handleBottomNavigation
                        )

                        Screen.Book -> {
                            val provider = bookingProvider
                            if (provider == null) {
                                currentScreen = Screen.Discover
                            } else {
                                BookProviderScreen(
                                    provider = provider,
                                    onBack = {
                                        bookingProvider = null
                                        // Restore profileProvider so ProviderProfile screen can display
                                        profileProvider = provider
                                        currentScreen = previousScreen
                                    },
                                    onBookingComplete = { bookedProvider, confirmation ->
                                        bookingProvider = null
                                        activeJob = ActiveJobState(
                                            provider = bookedProvider,
                                            confirmation = confirmation
                                        )
                                        currentScreen = Screen.JobStatus
                                    },
                                    onViewMap = { selectedProvider ->
                                        initialSelectedProviderId = selectedProvider.id
                                        currentAreaName = selectedProvider.areaName
                                        currentScreen = Screen.Map
                                    },
                                    userName = userProfile.name,
                                    userPhone = userProfile.phone
                                )
                            }
                        }

                        Screen.JobStatus -> {
                            val jobState = activeJob
                            if (jobState == null) {
                                currentScreen = Screen.Discover
                            } else {
                                JobStatusScreen(
                                    provider = jobState.provider,
                                    initialConfirmation = jobState.confirmation,
                                    onBack = {
                                        activeJob = null
                                        currentScreen = Screen.Discover
                                    },
                                    onViewOnMap = {
                                        initialSelectedProviderId = jobState.provider.id
                                        currentAreaName = jobState.provider.areaName
                                        currentScreen = Screen.Map
                                    }
                                )
                            }
                        }

                        Screen.Profile -> ProfileScreen(
                            userName = userProfile.name.ifBlank { "Mtumiaji wa Hubi" },
                            userEmail = userProfile.email.ifBlank { userProfile.phone },
                            userPhotoUrl = userProfile.photoUrl,
                            userRole = userProfile.role,
                            userPreferences = userPreferences,
                            currentLanguage = currentLanguage,
                            onProviderDashboard = {
                                currentScreen = Screen.ProviderDashboard
                            },
                            onNavigate = { destination ->
                                when (destination) {
                                    ProfileDestination.MyBookings -> {
                                        currentScreen = Screen.MyBookings
                                    }
                                    ProfileDestination.BecomeProvider -> {
                                        Log.d("MainActivity", "Navigating to provider registration")
                                        currentScreen = Screen.ProviderRegistration
                                    }
                                    ProfileDestination.EditProfile -> {
                                        Log.d("MainActivity", "Navigating to edit profile")
                                        currentScreen = Screen.EditProfile
                                    }
                                    ProfileDestination.Camera -> {
                                        Log.d("MainActivity", "Launching photo picker")
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    ProfileDestination.Notifications -> {
                                        Log.d("MainActivity", "Navigating to notifications")
                                        currentScreen = Screen.Notifications
                                    }
                                    ProfileDestination.Favorites -> {
                                        Log.d("MainActivity", "Navigating to favorites")
                                        currentScreen = Screen.Favorites
                                    }
                                    ProfileDestination.Payments -> {
                                        Log.d("MainActivity", "Navigating to payments")
                                        currentScreen = Screen.Payments
                                    }
                                    ProfileDestination.Reviews -> {
                                        Log.d("MainActivity", "Navigating to reviews")
                                        currentScreen = Screen.Reviews
                                    }
                                    ProfileDestination.Help -> {
                                        Log.d("MainActivity", "Navigating to help")
                                        currentScreen = Screen.Help
                                    }
                                    ProfileDestination.About -> {
                                        Log.d("MainActivity", "Navigating to about screen")
                                        currentScreen = Screen.About
                                    }
                                    ProfileDestination.Logout -> {
                                        Log.d("MainActivity", "Logout requested")
                                        handleLogout()
                                    }
                                }
                            },
                            onBottomNavigation = handleBottomNavigation
                        )

                        Screen.MyBookings -> MyBookingsScreen(
                            bookings = getSampleBookings(), // TODO: Get real bookings
                            onBookingClick = { booking ->
                                // TODO: Navigate to job status for this booking
                                Log.d("MainActivity", "Booking clicked: ${booking.jobId}")
                                currentScreen = Screen.JobStatus
                            },
                            onContactProvider = { booking ->
                                booking.providerPhone?.let { phone ->
                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.parse("tel:$phone")
                                    }
                                    startActivity(intent)
                                } ?: run {
                                    Log.w("MainActivity", "No phone number for provider: ${booking.providerName}")
                                }
                            },
                            onBottomNavigation = handleBottomNavigation
                        )

                        Screen.ProviderRegistration -> ProviderRegistrationScreen(
                            authToken = userProfile.authToken ?: "",
                            currentRole = userProfile.role,
                            onBack = {
                                currentScreen = Screen.Profile
                            },
                            onRegistrationComplete = { updatedRole ->
                                // Update user role in preferences
                                scope.launch {
                                    userPreferences.setRole(updatedRole)
                                }
                                // Navigate back to profile
                                currentScreen = Screen.Profile
                            },
                            onPickServiceImage = { offeringIndex, itemIndex ->
                                Log.d("MainActivity", "onPickServiceImage called for item $offeringIndex:$itemIndex")
                                _pendingImageTarget.value = Pair(offeringIndex, itemIndex)
                                // Launch with image/* MIME type for GetContent
                                serviceImagePickerLauncher.launch("image/*")
                                Log.d("MainActivity", "Picker launch() method returned")
                            },
                            selectedServiceImages = selectedServiceImages
                        )

                        Screen.About -> AboutScreen(
                            onBack = {
                                currentScreen = Screen.Profile
                            }
                        )

                        Screen.EditProfile -> EditProfileScreen(
                            userName = userProfile.name,
                            userEmail = userProfile.email,
                            userPhone = userProfile.phone,
                            onBack = {
                                currentScreen = Screen.Profile
                            },
                            onSave = { name, email ->
                                scope.launch {
                                    userPreferences.setName(name)
                                    userPreferences.setEmail(email)
                                }
                                currentScreen = Screen.Profile
                            }
                        )

                        Screen.Notifications -> NotificationsScreen(
                            onBack = {
                                currentScreen = Screen.Profile
                            }
                        )

                        Screen.Favorites -> FavoritesScreen(
                            onBack = {
                                currentScreen = Screen.Profile
                            },
                            onProviderClick = { providerId ->
                                Log.d("MainActivity", "Provider clicked: $providerId")
                                // TODO: Navigate to provider detail or booking
                            }
                        )

                        Screen.Payments -> PaymentsScreen(
                            onBack = {
                                currentScreen = Screen.Profile
                            }
                        )

                        Screen.Reviews -> ReviewsScreen(
                            onBack = {
                                currentScreen = Screen.Profile
                            }
                        )

                        Screen.Help -> HelpScreen(
                            onBack = {
                                currentScreen = Screen.Profile
                            }
                        )

                        Screen.ProviderDashboard -> ProviderDashboardScreen(
                            onNavigateToBookings = {
                                currentScreen = Screen.MyBookings
                            },
                            onNavigateToEarnings = {
                                // TODO: Navigate to earnings screen
                                Log.d("MainActivity", "Navigate to earnings")
                            },
                            onNavigateToServices = {
                                currentScreen = Screen.MyServices
                            },
                            onNavigateToProfile = {
                                currentScreen = Screen.Profile
                            }
                        )

                        Screen.MyServices -> MyServicesScreen(
                            onBack = {
                                currentScreen = Screen.ProviderDashboard
                            },
                            onAddService = {
                                currentScreen = Screen.ProviderRegistration
                            },
                            onEditService = { service ->
                                editingService = service
                                currentScreen = Screen.EditService
                            }
                        )

                        Screen.EditService -> {
                            val service = editingService
                            if (service == null) {
                                currentScreen = Screen.MyServices
                            } else {
                                EditServiceScreen(
                                    offering = service,
                                    onBack = {
                                        editingService = null
                                        currentScreen = Screen.MyServices
                                    },
                                    onSaveSuccess = { updated ->
                                        editingService = null
                                        currentScreen = Screen.MyServices
                                    }
                                )
                            }
                        }

                        Screen.ProviderProfile -> {
                            val provider = profileProvider
                            if (provider == null) {
                                currentScreen = previousScreen
                            } else {
                                ProviderProfileScreen(
                                    provider = provider,
                                    onBackClick = {
                                        profileProvider = null
                                        currentScreen = screenBeforeProfile
                                    },
                                    onBookClick = {
                                        // Navigate to booking screen with this provider
                                        bookingProvider = provider
                                        previousScreen = Screen.ProviderProfile
                                        currentScreen = Screen.Book
                                    },
                                    onCallClick = {
                                        // Handle phone call
                                        provider.phoneNumber?.let { phone ->
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                            startActivity(intent)
                                        }
                                    }
                                )
                            }
                        }
                    }
            }
        }
    }
}

// TODO: Replace with real data from repository
private fun getSampleBookings(): List<BookingItem> {
    return listOf(
        BookingItem(
            id = "1",
            jobId = "JOB-1000",
            providerName = "John's Cleaning",
            providerPhotoUrl = null,
            category = "Usafi",
            scheduledDate = "15 Nov, 10:00 AM",
            price = "TSh 50,000",
            status = JobStatus.IN_PROGRESS,
            providerPhone = "+255712345678"
        ),
        BookingItem(
            id = "2",
            jobId = "JOB-1001",
            providerName = "Mary's Plumbing",
            providerPhotoUrl = null,
            category = "Mabomba",
            scheduledDate = "14 Nov, 2:00 PM",
            price = "TSh 75,000",
            status = JobStatus.COMPLETED,
            providerPhone = "+255723456789"
        )
    )
}

private enum class Screen {
    Login,
    OTPVerification,
    Discover,
    Map,
    Book,
    JobStatus,
    Profile,
    MyBookings,
    ProviderRegistration,
    About,
    EditProfile,
    Notifications,
    Favorites,
    Payments,
    Reviews,
    Help,
    ProviderProfile,
    ProviderDashboard,
    MyServices,
    EditService
}

private data class ActiveJobState(
    val provider: ServiceProvider,
    val confirmation: BookingConfirmation
)
