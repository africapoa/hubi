package com.africapoa.hubi

import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.compose.rememberNavController
import com.africapoa.hubi.data.DiscoveryRepository
import com.africapoa.hubi.data.DiscoveryResult
import com.africapoa.hubi.data.auth.AuthRepository
import com.africapoa.hubi.navigation.HubiNavHost
import com.africapoa.hubi.navigation.HubiRoutes
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.preferences.UserProfile
import com.africapoa.hubi.ui.screens.LoadingState
import com.africapoa.hubi.ui.theme.HubiTheme
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import androidx.core.graphics.toColorInt

class MainActivity : ComponentActivity() {

    // ==================== Image Picker State ====================
    // Track which service item is being edited (offeringIndex, itemIndex)
    private val _pendingImageTarget = mutableStateOf<Pair<Int, Int>?>(null)
    private val _selectedServiceImages = mutableStateOf<Map<Pair<Int, Int>, Uri>>(emptyMap())

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            val userPreferences = UserPreferences(applicationContext)
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                userPreferences.setPhotoUrl(it.toString())
            }
            Log.d("MainActivity", "Photo selected: $it")
        }
    }

    private val serviceImagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        Log.d("MainActivity", "Photo picker callback triggered. URI: $uri")
        uri?.let {
            _pendingImageTarget.value?.let { target ->
                _selectedServiceImages.value = _selectedServiceImages.value + (target to it)
                Log.d("MainActivity", "Service image selected for item ${target.first}:${target.second}: $it")
                _pendingImageTarget.value = null
            }
        } ?: Log.d("MainActivity", "No image selected (URI was null)")
    }

    // ==================== Lifecycle ====================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize MapLibre before any MapView is created
        MapLibre.getInstance(applicationContext)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                scrim = "#2196F3".toColorInt()
            )
        )

        setContent {
            HubiTheme {
                val navController = rememberNavController()
                val userPreferences = remember { UserPreferences(applicationContext) }
                val scope = rememberCoroutineScope()

                // ==================== User State ====================
                val currentLanguage by userPreferences.language.collectAsState(initial = "swahili")
                androidx.compose.runtime.SideEffect {
                    Lang.init(applicationContext, currentLanguage)
                }

                val userProfile by userPreferences.profile.collectAsState(
                    initial = UserProfile(
                        name = "Mtumiaji wa Hubi",
                        email = "user@hubi.co.tz",
                        phone = "",
                        isLoggedIn = false
                    )
                )

                // ==================== Auth State ====================
                var authPhoneNumber by remember { mutableStateOf("") }
                var authLoading by remember { mutableStateOf(false) }
                var authError by remember { mutableStateOf<String?>(null) }

                // ==================== Discovery State ====================
                var discoveryState by remember {
                    mutableStateOf<LoadingState<DiscoveryResult>>(LoadingState.Loading)
                }

                val fetchDiscoveryData: suspend () -> Unit = {
                    discoveryState = LoadingState.Loading
                    runCatching { DiscoveryRepository.fetchDiscovery() }
                        .onSuccess { data ->
                            discoveryState = LoadingState.Success(data)
                            Log.d("MainActivity", "Discovery data loaded: ${data.providers.size} providers")
                        }
                        .onFailure { error ->
                            Log.e("MainActivity", "Failed to fetch discovery data", error)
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

                // ==================== Side Effects ====================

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
                                userPreferences.setAuthToken(response.accessToken)
                                userPreferences.setRefreshToken(response.refreshToken)
                                Log.d("MainActivity", "Token refreshed successfully")
                            }
                            .onFailure { error ->
                                Log.e("MainActivity", "Token refresh failed", error)
                            }
                    }
                }

                // Initialize location database on login
                LaunchedEffect(userProfile.isLoggedIn) {
                    if (userProfile.isLoggedIn) {
                        try {
                            Log.d("MainActivity", "Initializing location database...")
                            val success = com.africapoa.hubi.data.location.LocationDatabase.initialize(applicationContext)
                            Log.d("MainActivity", if (success) "Location database ready" else "Location database init failed")
                        } catch (e: Exception) {
                            Log.e("MainActivity", "Error initializing location database", e)
                        }
                    }
                }

                // Auto-navigate based on login state
                LaunchedEffect(userProfile.isLoggedIn) {
                    val currentRoute = navController.currentDestination?.route
                    if (userProfile.isLoggedIn && currentRoute in listOf(HubiRoutes.LOGIN, HubiRoutes.OTP_VERIFICATION)) {
                        navController.navigate(HubiRoutes.DISCOVER) {
                            popUpTo(HubiRoutes.LOGIN) { inclusive = true }
                        }
                    } else if (!userProfile.isLoggedIn && currentRoute !in listOf(HubiRoutes.LOGIN, HubiRoutes.OTP_VERIFICATION, null)) {
                        navController.navigate(HubiRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }

                // ==================== Service Image State ====================
                val selectedServiceImages by _selectedServiceImages

                // ==================== Auth Handlers ====================

                val handleRequestOTP: (String) -> Unit = { phoneNumber ->
                    authPhoneNumber = phoneNumber
                    authLoading = true
                    authError = null
                    scope.launch {
                        AuthRepository.requestOTP(phoneNumber)
                            .onSuccess { response ->
                                authLoading = false
                                if (response.success) {
                                    navController.navigate(HubiRoutes.otpVerification(phoneNumber))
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
                                    // Navigation handled by LaunchedEffect on isLoggedIn change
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
                        authPhoneNumber = ""
                        authError = null
                        navController.navigate(HubiRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }

                // ==================== Navigation Host ====================

                val startDestination = if (userProfile.isLoggedIn) HubiRoutes.DISCOVER else HubiRoutes.LOGIN

                HubiNavHost(
                    navController = navController,
                    startDestination = startDestination,
                    // User state
                    userProfile = userProfile,
                    userPreferences = userPreferences,
                    currentLanguage = currentLanguage,
                    // Discovery state
                    discoveryState = discoveryState,
                    onRetryDiscovery = { scope.launch { fetchDiscoveryData() } },
                    // Auth state & handlers
                    authPhoneNumber = authPhoneNumber,
                    authLoading = authLoading,
                    authError = authError,
                    onRequestOTP = handleRequestOTP,
                    onVerifyOTP = handleVerifyOTP,
                    onLogout = handleLogout,
                    // Provider registration
                    selectedServiceImages = selectedServiceImages,
                    onPickServiceImage = { offeringIndex, itemIndex ->
                        Log.d("MainActivity", "onPickServiceImage called for item $offeringIndex:$itemIndex")
                        _pendingImageTarget.value = Pair(offeringIndex, itemIndex)
                        serviceImagePickerLauncher.launch("image/*")
                    },
                    onRoleUpdated = { role ->
                        scope.launch { userPreferences.setRole(role) }
                    },
                    // Profile photo
                    onPickProfilePhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    // Profile save
                    onSaveProfile = { name, email ->
                        scope.launch {
                            userPreferences.setName(name)
                            userPreferences.setEmail(email)
                        }
                    }
                )
            }
        }
    }
}
