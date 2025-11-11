package com.africapoa.hubi

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.preferences.UserProfile
import androidx.compose.runtime.collectAsState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HubiTheme {
                val userPreferences = remember { UserPreferences(applicationContext) }
                val userProfile by userPreferences.profile.collectAsState(
                    initial = UserProfile(
                        name = "Mtumiaji wa Hubi",
                        email = "user@hubi.co.tz",
                        phone = ""
                    )
                )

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

                // Handle Android back button
                BackHandler(enabled = currentScreen != Screen.Discover) {
                    when (currentScreen) {
                        Screen.Book -> {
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
                        Screen.Discover -> {
                            // Let the system handle it (exit app)
                        }
                    }
                }

                val shouldShowLoader = isLoading && discoveryData.areas.isEmpty()
                if (shouldShowLoader) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    when (currentScreen) {
                        Screen.Discover -> DiscoverScreen(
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
                                BookProviderScreen(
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
                            userEmail = userProfile.email.ifBlank { "user@hubi.co.tz" },
                            userPhotoUrl = userProfile.photoUrl,
                            onNavigate = { destination ->
                                when (destination) {
                                    ProfileDestination.MyBookings -> {
                                        currentScreen = Screen.MyBookings
                                    }
                                    ProfileDestination.EditProfile -> {
                                        Log.d("MainActivity", "Edit profile - Not yet implemented")
                                        // TODO: Navigate to edit profile screen
                                    }
                                    ProfileDestination.Camera -> {
                                        Log.d("MainActivity", "Camera - Not yet implemented")
                                        // TODO: Launch camera/gallery picker
                                    }
                                    ProfileDestination.Notifications -> {
                                        Log.d("MainActivity", "Notifications - Not yet implemented")
                                        // TODO: Navigate to notifications settings
                                    }
                                    ProfileDestination.Favorites -> {
                                        Log.d("MainActivity", "Favorites - Not yet implemented")
                                        // TODO: Navigate to favorites list
                                    }
                                    ProfileDestination.Payments -> {
                                        Log.d("MainActivity", "Payments - Not yet implemented")
                                        // TODO: Navigate to payment history
                                    }
                                    ProfileDestination.Reviews -> {
                                        Log.d("MainActivity", "Reviews - Not yet implemented")
                                        // TODO: Navigate to user reviews
                                    }
                                    ProfileDestination.Help -> {
                                        Log.d("MainActivity", "Help - Not yet implemented")
                                        // TODO: Navigate to help/FAQ
                                    }
                                    ProfileDestination.About -> {
                                        Log.d("MainActivity", "About - Not yet implemented")
                                        // TODO: Navigate to about screen
                                    }
                                    ProfileDestination.Logout -> {
                                        Log.d("MainActivity", "Logout requested")
                                        // TODO: Implement logout flow
                                        // For now, just go back to Discover
                                        currentScreen = Screen.Discover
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
