package com.africapoa.hubi

import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.africapoa.hubi.media.MediaManager
import com.africapoa.hubi.navigation.HubiNavHost
import com.africapoa.hubi.navigation.HubiRoutes
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.preferences.UserProfile
import com.africapoa.hubi.ui.theme.HubiTheme
import com.africapoa.hubi.utils.Lang
import com.africapoa.hubi.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import androidx.core.graphics.toColorInt

class MainActivity : ComponentActivity() {

    // ==================== Media Manager ====================
    private lateinit var mediaManager: MediaManager

    // Track service image uploads - counts pending uploads
    private val _serviceImageUploadingCount = mutableStateOf(0)
    // Trigger to refresh images after upload completes
    private val _serviceImageUploadTrigger = mutableStateOf(0L)

    // ==================== Service Image State (legacy, to be migrated) ====================
    private val _pendingImageTarget = mutableStateOf<Pair<Int, Int>?>(null)
    private val _selectedServiceImages = mutableStateOf<Map<Pair<Int, Int>, Uri>>(emptyMap())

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

        MapLibre.getInstance(applicationContext)

        // Initialize MediaManager (must be before setContent for activity result registration)
        val userPreferencesForMedia = UserPreferences(applicationContext)
        mediaManager = MediaManager(this, userPreferencesForMedia)

        // Set up callback to trigger image refresh after service image upload
        mediaManager.setCallback(object : MediaManager.MediaCallback {
            override fun onUploadStarted(type: MediaManager.ImageType) {
                if (type == MediaManager.ImageType.SERVICE) {
                    // Immediately show placeholder when upload starts
                    _serviceImageUploadingCount.value++
                }
            }
            override fun onUploadSuccess(type: MediaManager.ImageType, imageUrl: String) {
                if (type == MediaManager.ImageType.SERVICE) {
                    _serviceImageUploadingCount.value = maxOf(0, _serviceImageUploadingCount.value - 1)
                    _serviceImageUploadTrigger.value = System.currentTimeMillis()
                }
            }
            override fun onUploadFailure(type: MediaManager.ImageType, error: String) {
                if (type == MediaManager.ImageType.SERVICE) {
                    _serviceImageUploadingCount.value = maxOf(0, _serviceImageUploadingCount.value - 1)
                    _serviceImageUploadTrigger.value = System.currentTimeMillis()
                }
            }
            override fun onCropCancelled(type: MediaManager.ImageType) {
                if (type == MediaManager.ImageType.SERVICE) {
                    // User cancelled, no upload started
                    _serviceImageUploadTrigger.value = System.currentTimeMillis()
                }
            }
        })

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                scrim = "#2196F3".toColorInt()
            )
        )

        setContent {
            HubiTheme {
                val navController = rememberNavController()
                val viewModel: MainViewModel = viewModel()
                val userPreferences = remember { UserPreferences(applicationContext) }
                val scope = rememberCoroutineScope()

                // ==================== ViewModel State ====================
                val authPhoneNumber by viewModel.authPhoneNumber.collectAsState()
                val authLoading by viewModel.authLoading.collectAsState()
                val authError by viewModel.authError.collectAsState()
                val discoveryState by viewModel.discoveryState.collectAsState()
                val navigateToOtp by viewModel.navigateToOtp.collectAsState()

                // ==================== User State ====================
                val currentLanguage by userPreferences.language.collectAsState(initial = "swahili")
                androidx.compose.runtime.SideEffect {
                    Lang.init(applicationContext, currentLanguage)
                }

                // Use null initial to detect "still loading" state
                val userProfile by userPreferences.profile.collectAsState(initial = null)

                // Default profile for when still loading
                val safeUserProfile = userProfile ?: UserProfile(
                    name = "Mtumiaji wa Hubi",
                    email = "user@hubi.co.tz",
                    phone = "",
                    isLoggedIn = false
                )

                // ==================== Navigation Events ====================

                // Handle OTP navigation event from ViewModel
                LaunchedEffect(navigateToOtp) {
                    navigateToOtp?.let { phoneNumber ->
                        navController.navigate(HubiRoutes.otpVerification(phoneNumber))
                        viewModel.onOtpNavigationHandled()
                    }
                }

                // Silent token refresh on app startup
                LaunchedEffect(safeUserProfile.isLoggedIn, safeUserProfile.refreshToken) {
                    if (safeUserProfile.isLoggedIn && safeUserProfile.refreshToken != null) {
                        viewModel.refreshToken(safeUserProfile.refreshToken!!)
                    }
                }

                // Initialize location database on login
                LaunchedEffect(safeUserProfile.isLoggedIn) {
                    if (safeUserProfile.isLoggedIn) {
                        viewModel.initializeLocationDatabase()
                    }
                }

                // Auto-navigate based on login state (only after profile loaded)
                LaunchedEffect(userProfile?.isLoggedIn) {
                    val profile = userProfile ?: return@LaunchedEffect // Still loading
                    val currentRoute = navController.currentDestination?.route
                    if (profile.isLoggedIn && currentRoute in listOf(HubiRoutes.LOGIN, HubiRoutes.OTP_VERIFICATION)) {
                        navController.navigate(HubiRoutes.DISCOVER) {
                            popUpTo(HubiRoutes.LOGIN) { inclusive = true }
                        }
                    } else if (!profile.isLoggedIn && currentRoute !in listOf(HubiRoutes.LOGIN, HubiRoutes.OTP_VERIFICATION, null)) {
                        navController.navigate(HubiRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }

                // ==================== Service Image State ====================
                val selectedServiceImages by _selectedServiceImages
                val serviceImageUploadingCount by _serviceImageUploadingCount
                val serviceImageUploadTrigger by _serviceImageUploadTrigger

                // ==================== Logout Handler (needs NavController) ====================
                val handleLogout: () -> Unit = {
                    viewModel.logout()
                    navController.navigate(HubiRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }

                // ==================== Navigation Host ====================

                // Show splash screen while loading user profile
                if (userProfile == null) {
                    SplashScreen()
                    return@HubiTheme
                }

                val startDestination = if (safeUserProfile.isLoggedIn) HubiRoutes.DISCOVER else HubiRoutes.LOGIN

                HubiNavHost(
                    navController = navController,
                    startDestination = startDestination,
                    // User state
                    userProfile = safeUserProfile,
                    userPreferences = userPreferences,
                    currentLanguage = currentLanguage,
                    // Discovery state
                    discoveryState = discoveryState,
                    onRetryDiscovery = { viewModel.fetchDiscovery() },
                    // Auth state & handlers
                    authPhoneNumber = authPhoneNumber,
                    authLoading = authLoading,
                    authError = authError,
                    onRequestOTP = { viewModel.requestOTP(it) },
                    onVerifyOTP = { viewModel.verifyOTP(it) },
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
                    // Profile photo with cropping (via MediaManager)
                    onPickProfilePhoto = { mediaManager.pickProfilePhoto() },
                    // Cover photo with cropping (via MediaManager)
                    onPickCoverPhoto = { mediaManager.pickCoverPhoto() },
                    // Service portfolio photo (via MediaManager)
                    onPickServicePortfolioPhoto = { serviceOfferingId ->
                        mediaManager.pickServicePhoto(serviceOfferingId)
                    },
                    // Service image upload state
                    serviceImageUploadingCount = serviceImageUploadingCount,
                    serviceImageUploadTrigger = serviceImageUploadTrigger,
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

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.hubi),
                contentDescription = "Hubi Logo",
                modifier = Modifier.size(100.dp)
            )
        }
    }
}
