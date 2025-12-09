package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.favorites.FavoriteProviderDto
import com.africapoa.hubi.data.favorites.FavoritesRepository
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.ui.components.RefreshableStateContainer
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onBack: () -> Unit = {},
    onProviderClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { FavoritesRepository(context) }
    val scope = rememberCoroutineScope()

    var favorites by remember { mutableStateOf<List<FavoriteProviderDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val loadFavorites: suspend () -> Unit = {
        errorMessage = null
        repository.getFavorites()
            .onSuccess { favorites = it }
            .onFailure { errorMessage = it.message ?: "Kosa limetokea" }
        isLoading = false
        isRefreshing = false
    }

    LaunchedEffect(Unit) {
        loadFavorites()
    }

    HubiScaffold(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(24.dp))
                Text("Vipenzi Vyangu")
            }
        },
        onBack = onBack,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { paddingValues ->
        RefreshableStateContainer(
            isLoading = isLoading,
            isRefreshing = isRefreshing,
            error = errorMessage,
            items = favorites,
            onRefresh = { scope.launch { isRefreshing = true; loadFavorites() } },
            onRetry = { scope.launch { isLoading = true; loadFavorites() } },
            loadingMessage = "Inapakia vipenzi...",
            emptyIcon = Icons.Default.FavoriteBorder,
            emptyTitle = "Hakuna Vipenzi",
            emptyMessage = "Watoa huduma utakaowaokolewa wataonekana hapa",
            modifier = Modifier.padding(paddingValues)
        ) { favList ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favList, key = { it.providerId }) { provider ->
                    FavoriteProviderCard(
                        provider = provider,
                        onClick = { onProviderClick(provider.providerId) },
                        onFavoriteToggle = { isNowFavorite ->
                            scope.launch {
                                if (!isNowFavorite) {
                                    repository.removeFavorite(provider.providerId)
                                        .onSuccess {
                                            favorites = favorites.filter {
                                                it.providerId != provider.providerId
                                            }
                                        }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteProviderCard(
    provider: FavoriteProviderDto,
    onClick: () -> Unit,
    onFavoriteToggle: (Boolean) -> Unit
) {
    var isFavorite by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = provider.category,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF2196F3)
                    )
                }

                IconButton(
                    onClick = {
                        isFavorite = !isFavorite
                        onFavoriteToggle(isFavorite)
                    }
                ) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) Color(0xFFE91E63) else Color.Gray
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Rating, distance, and jobs completed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = String.format("%.1f", provider.rating),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                provider.distanceKm?.let { distance ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = String.format("%.1f km", distance),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${provider.jobsCompleted} kazi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            HorizontalDivider()

            Spacer(Modifier.height(12.dp))

            // Price and availability
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                provider.hourlyRate?.let { rate ->
                    Text(
                        text = "TSh ${String.format("%,.0f", rate)}/saa",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF2196F3)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (provider.isOpenNow)
                        Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (provider.isOpenNow)
                                        Color(0xFF4CAF50) else Color(0xFFE53935),
                                    shape = RoundedCornerShape(4.dp)
                                )
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (provider.isOpenNow) "Anapatikana" else "Hapatikani",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (provider.isOpenNow)
                                Color(0xFF2E7D32) else Color(0xFFC62828),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
