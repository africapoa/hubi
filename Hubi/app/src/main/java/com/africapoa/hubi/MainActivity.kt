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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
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

    // ==================== Image Picker State ====================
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

        MapLibre.getInstance(applicationContext)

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

                val userProfile by userPreferences.profile.collectAsState(
                    initial = UserProfile(
                        name = "Mtumiaji wa Hubi",
                        email = "user@hubi.co.tz",
                        phone = "",
                        isLoggedIn = false
                    )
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
                LaunchedEffect(userProfile.isLoggedIn, userProfile.refreshToken) {
                    if (userProfile.isLoggedIn && userProfile.refreshToken != null) {
                        viewModel.refreshToken(userProfile.refreshToken!!)
                    }
                }

                // Initialize location database on login
                LaunchedEffect(userProfile.isLoggedIn) {
                    if (userProfile.isLoggedIn) {
                        viewModel.initializeLocationDatabase()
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

                // ==================== Logout Handler (needs NavController) ====================
                val handleLogout: () -> Unit = {
                    viewModel.logout()
                    navController.navigate(HubiRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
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
