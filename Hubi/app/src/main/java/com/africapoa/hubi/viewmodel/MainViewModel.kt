package com.africapoa.hubi.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.data.DiscoveryRepository
import com.africapoa.hubi.data.DiscoveryResult
import com.africapoa.hubi.data.auth.AuthRepository
import com.africapoa.hubi.data.location.LocationDatabase
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.ui.screens.LoadingState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Main ViewModel for the Hubi app.
 * Manages auth state, discovery data, and related business logic.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val userPreferences = UserPreferences(application)

    // ==================== Auth State ====================

    private val _authPhoneNumber = MutableStateFlow("")
    val authPhoneNumber: StateFlow<String> = _authPhoneNumber.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // Navigation event for OTP screen (consumed once)
    private val _navigateToOtp = MutableStateFlow<String?>(null)
    val navigateToOtp: StateFlow<String?> = _navigateToOtp.asStateFlow()

    // ==================== Discovery State ====================

    private val _discoveryState = MutableStateFlow<LoadingState<DiscoveryResult>>(LoadingState.Loading)
    val discoveryState: StateFlow<LoadingState<DiscoveryResult>> = _discoveryState.asStateFlow()

    // ==================== Initialization ====================

    init {
        fetchDiscovery()
    }

    // ==================== Auth Methods ====================

    /**
     * Request OTP for the given phone number.
     */
    fun requestOTP(phoneNumber: String) {
        _authPhoneNumber.value = phoneNumber
        _authLoading.value = true
        _authError.value = null

        viewModelScope.launch {
            AuthRepository.requestOTP(phoneNumber)
                .onSuccess { response ->
                    _authLoading.value = false
                    if (response.success) {
                        _navigateToOtp.value = phoneNumber
                    } else {
                        _authError.value = response.message ?: "Imeshindwa kutuma OTP"
                    }
                }
                .onFailure { error ->
                    _authLoading.value = false
                    _authError.value = error.message ?: "Hitilafu imetokea. Jaribu tena."
                    Log.e(TAG, "OTP request failed", error)
                }
        }
    }

    /**
     * Clear the navigation event after it's been consumed.
     */
    fun onOtpNavigationHandled() {
        _navigateToOtp.value = null
    }

    /**
     * Verify OTP code.
     */
    fun verifyOTP(otpCode: String) {
        _authLoading.value = true
        _authError.value = null

        viewModelScope.launch {
            AuthRepository.verifyOTP(_authPhoneNumber.value, otpCode)
                .onSuccess { response ->
                    _authLoading.value = false
                    if (response.success && response.token != null && response.user != null) {
                        userPreferences.setAuthData(
                            token = response.token,
                            refreshToken = response.refreshToken,
                            userId = response.user.id,
                            phoneNumber = response.user.phoneNumber,
                            name = response.user.name,
                            email = response.user.email,
                            photoUrl = toFullUrl(response.user.photoUrl),
                            coverPhotoUrl = toFullUrl(response.user.coverPhotoUrl),
                            role = response.user.role
                        )
                        // Navigation handled by observing isLoggedIn in UI
                    } else {
                        _authError.value = response.message ?: "OTP si sahihi"
                    }
                }
                .onFailure { error ->
                    _authLoading.value = false
                    _authError.value = error.message ?: "Hitilafu imetokea. Jaribu tena."
                    Log.e(TAG, "OTP verification failed", error)
                }
        }
    }

    /**
     * Refresh access token silently.
     */
    fun refreshToken(refreshToken: String) {
        viewModelScope.launch {
            Log.d(TAG, "Attempting silent token refresh...")
            AuthRepository.refreshAccessToken(refreshToken)
                .onSuccess { response ->
                    userPreferences.setAuthToken(response.accessToken)
                    userPreferences.setRefreshToken(response.refreshToken)
                    Log.d(TAG, "Token refreshed successfully")
                }
                .onFailure { error ->
                    Log.e(TAG, "Token refresh failed", error)
                }
        }
    }

    /**
     * Logout the current user.
     */
    fun logout() {
        viewModelScope.launch {
            userPreferences.logout()
            _authPhoneNumber.value = ""
            _authError.value = null
        }
    }

    /**
     * Clear auth error.
     */
    fun clearAuthError() {
        _authError.value = null
    }

    // ==================== Discovery Methods ====================

    /**
     * Fetch discovery data (providers and areas).
     */
    fun fetchDiscovery() {
        _discoveryState.value = LoadingState.Loading

        viewModelScope.launch {
            runCatching { DiscoveryRepository.fetchDiscovery() }
                .onSuccess { data ->
                    _discoveryState.value = LoadingState.Success(data)
                    Log.d(TAG, "Discovery data loaded: ${data.providers.size} providers")
                }
                .onFailure { error ->
                    Log.e(TAG, "Failed to fetch discovery data", error)
                    val errorType = when (error) {
                        is UnknownHostException -> LoadingState.ErrorType.NETWORK
                        is SocketTimeoutException -> LoadingState.ErrorType.TIMEOUT
                        else -> when {
                            error.message?.contains("500") == true -> LoadingState.ErrorType.SERVER
                            error.message?.contains("404") == true -> LoadingState.ErrorType.NOT_FOUND
                            else -> LoadingState.ErrorType.UNKNOWN
                        }
                    }
                    val errorMessage = when (errorType) {
                        LoadingState.ErrorType.NETWORK -> "Hakuna muunganisho wa mtandao"
                        LoadingState.ErrorType.SERVER -> "Seva haipo kwa sasa"
                        LoadingState.ErrorType.TIMEOUT -> "Muda umekwisha, jaribu tena"
                        else -> "Kuna tatizo, jaribu tena"
                    }
                    _discoveryState.value = LoadingState.Error(errorMessage, errorType)
                }
        }
    }

    // ==================== Location Database ====================

    /**
     * Initialize the location database.
     */
    fun initializeLocationDatabase() {
        viewModelScope.launch {
            try {
                Log.d(TAG, "Initializing location database...")
                val success = LocationDatabase.initialize(getApplication())
                Log.d(TAG, if (success) "Location database ready" else "Location database init failed")
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing location database", e)
            }
        }
    }

    companion object {
        private const val TAG = "MainViewModel"

        /**
         * Convert a relative URL to a full URL using the API base URL.
         * If the URL is already absolute (starts with http), return as-is.
         * If null or blank, return null.
         */
        fun toFullUrl(relativeUrl: String?): String? {
            if (relativeUrl.isNullOrBlank()) return null
            if (relativeUrl.startsWith("http://") || relativeUrl.startsWith("https://")) {
                return relativeUrl
            }
            val baseUrl = BuildConfig.API_URL.trimEnd('/')
            val path = if (relativeUrl.startsWith("/")) relativeUrl else "/$relativeUrl"
            return "$baseUrl$path"
        }
    }
}
