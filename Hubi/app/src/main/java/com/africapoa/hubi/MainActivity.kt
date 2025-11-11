package com.africapoa.hubi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HubiTheme {
                var discoveryData by remember {
                    mutableStateOf(DiscoveryResult(emptyList(), emptyList()))
                }
                var isLoading by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    runCatching { DiscoveryRepository.fetchDiscovery() }
                        .onSuccess {
                            discoveryData = it
                            Log.d("MainActivity", "Discovery data loaded: ${it.providers.size} providers, ${it.areas.size} areas")
                        }
                        .onFailure { error ->
                            Log.e("MainActivity", "Failed to fetch discovery data", error)
                            Log.e("MainActivity", "API URL: ${BuildConfig.API_URL}")
                            Log.e("MainActivity", "Error message: ${error.message}")
                        }
                    isLoading = false
                }

                var currentScreen by rememberSaveable { mutableStateOf(Screen.Discover) }
                var previousScreen by rememberSaveable { mutableStateOf(Screen.Discover) }
                var initialSelectedProviderId by rememberSaveable { mutableStateOf<Int?>(null) }
                var currentAreaName by rememberSaveable { mutableStateOf<String?>(null) }
                var bookingProvider by remember { mutableStateOf<ServiceProvider?>(null) }
                var activeJob by remember { mutableStateOf<ActiveJobState?>(null) }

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

                val shouldShowLoader = isLoading && discoveryData.areas.isEmpty()
                if (shouldShowLoader) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    when (currentScreen) {
                        Screen.Discover -> DiscoverScreenEnhanced(
                            recentAreas = discoveryData.areas,
                            topProviders = discoveryData.providers,
                            onSelectArea = { /* future action */ },
                            onSelectProvider = { provider -> openBooking(provider) },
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
                            onBottomNavigation = handleBottomNavigation
                        )

                        Screen.Map -> MapScreen(
                            providers = discoveryData.providers,
                            onBack = { currentScreen = Screen.Discover },
                            onProviderSelected = {},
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
                                BookProviderScreenEnhanced(
                                    provider = provider,
                                    onBack = {
                                        bookingProvider = null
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
                                    }
                                )
                            }
                        }

                        Screen.JobStatus -> {
                            val jobState = activeJob
                            if (jobState == null) {
                                currentScreen = Screen.Discover
                            } else {
                                JobStatusScreenEnhanced(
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
                            userName = "User Name", // TODO: Get from user profile
                            userEmail = "user@example.com", // TODO: Get from user profile
                            userPhotoUrl = null,
                            onNavigate = { destination ->
                                when (destination) {
                                    ProfileDestination.MyBookings -> currentScreen = Screen.MyBookings
                                    ProfileDestination.EditProfile -> { /* TODO */ }
                                    ProfileDestination.Camera -> { /* TODO */ }
                                    ProfileDestination.Notifications -> { /* TODO */ }
                                    ProfileDestination.Favorites -> { /* TODO */ }
                                    ProfileDestination.Payments -> { /* TODO */ }
                                    ProfileDestination.Reviews -> { /* TODO */ }
                                    ProfileDestination.Help -> { /* TODO */ }
                                    ProfileDestination.About -> { /* TODO */ }
                                    ProfileDestination.Logout -> { /* TODO */ }
                                }
                            },
                            onBottomNavigation = handleBottomNavigation
                        )

                        Screen.MyBookings -> MyBookingsScreen(
                            bookings = getSampleBookings(), // TODO: Get real bookings
                            onBookingClick = { booking ->
                                // TODO: Navigate to job status for this booking
                                currentScreen = Screen.JobStatus
                            },
                            onContactProvider = { booking ->
                                // TODO: Launch dialer with provider phone number
                            },
                            onBottomNavigation = handleBottomNavigation
                        )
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
            status = JobStatus.IN_PROGRESS
        ),
        BookingItem(
            id = "2",
            jobId = "JOB-1001",
            providerName = "Mary's Plumbing",
            providerPhotoUrl = null,
            category = "Mabomba",
            scheduledDate = "14 Nov, 2:00 PM",
            price = "TSh 75,000",
            status = JobStatus.COMPLETED
        )
    )
}

private enum class Screen {
    Discover,
    Map,
    Book,
    JobStatus,
    Profile,
    MyBookings
}

private data class ActiveJobState(
    val provider: ServiceProvider,
    val confirmation: BookingConfirmation
)
