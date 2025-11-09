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
import com.africapoa.hubi.data.DiscoveryRepository
import com.africapoa.hubi.data.DiscoveryResult
import com.africapoa.hubi.ui.screens.DiscoverScreen
import com.africapoa.hubi.ui.screens.MapScreen
import com.africapoa.hubi.ui.theme.HubiTheme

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
                        .onSuccess { discoveryData = it }
                        .onFailure { /* keep empty state */ }
                    isLoading = false
                }

                var currentScreen by rememberSaveable { mutableStateOf(Screen.Discover) }
                var initialSelectedProviderId by rememberSaveable { mutableStateOf<Int?>(null) }
                var currentAreaName by rememberSaveable { mutableStateOf<String?>(null) }

                val openMap: () -> Unit = {
                    currentScreen = Screen.Map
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
                            onSelectProvider = {},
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
                            onSearch = {}
                        )

                        Screen.Map -> MapScreen(
                            providers = discoveryData.providers,
                            onBack = { currentScreen = Screen.Discover },
                            onProviderSelected = {},
                            initialSelectedProviderId = initialSelectedProviderId,
                            areaName = currentAreaName
                        )
                    }
                }
            }
        }
    }
}

private enum class Screen {
    Discover,
    Map
}
