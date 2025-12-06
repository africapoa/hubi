package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.africapoa.hubi.data.DiscoveryResult
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.theme.*
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    discoveryState: LoadingState<DiscoveryResult>,
    onRetry: () -> Unit,
    onSelectArea: (Area) -> Unit,
    onSelectProvider: (ServiceProvider) -> Unit,
    onOpenNow: (ServiceProvider) -> Unit,
    onAreaOpenNow: (Area) -> Unit,
    onSearch: (String) -> Unit,
    currentLanguage: String = "swahili",  // Triggers recomposition when language changes
    onBottomNavigation: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDarkTheme = isSystemInDarkTheme()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategories by rememberSaveable { mutableStateOf(setOf<String>()) }
    var showSearchSuggestions by remember { mutableStateOf(false) }
    var isManualRefreshing by remember { mutableStateOf(false) }

    // Handle manual refresh with animation
    val handleRefresh: () -> Unit = {
        isManualRefreshing = true
        onRetry()
    }

    // Reset manual refresh state when loading completes
    LaunchedEffect(discoveryState) {
        if (discoveryState is LoadingState.Success || discoveryState is LoadingState.Error) {
            delay(500) // Brief delay to show the animation
            isManualRefreshing = false
        }
    }

    // Extract data from state
    val recentAreas = discoveryState.dataOrNull()?.areas ?: emptyList()
    val topProviders = discoveryState.dataOrNull()?.providers ?: emptyList()

    // Get available categories
    val categories = remember(topProviders) {
        topProviders.map { it.category }.distinct().sorted()
    }

    // Generate search suggestions based on query
    val searchSuggestions = remember(searchQuery, topProviders) {
        if (searchQuery.length < 2) {
            emptyList()
        } else {
            buildList {
                // Add matching provider names
                topProviders.filter {
                    it.name.contains(searchQuery, ignoreCase = true)
                }.take(3).forEach { add(it.name) }

                // Add matching categories
                categories.filter {
                    it.contains(searchQuery, ignoreCase = true)
                }.take(2).forEach { add(it) }

                // Add matching areas
                topProviders.mapNotNull { it.areaName }
                    .distinct()
                    .filter { it.contains(searchQuery, ignoreCase = true) }
                    .take(2)
                    .forEach { add(it) }

                // Add matching sub-services
                topProviders.flatMap { it.subServices }
                    .map { it.name }
                    .distinct()
                    .filter { it.contains(searchQuery, ignoreCase = true) }
                    .take(2)
                    .forEach { add(it) }
            }.distinct().take(5)
        }
    }

    // Filter providers by selected categories and search query
    val filteredProviders = remember(topProviders, selectedCategories, searchQuery) {
        topProviders.filter { provider ->
            // Filter by category
            val matchesCategory = selectedCategories.isEmpty() || selectedCategories.contains(provider.category)

            // Filter by search query
            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                provider.name.contains(searchQuery, ignoreCase = true) ||
                provider.category.contains(searchQuery, ignoreCase = true) ||
                provider.areaName?.contains(searchQuery, ignoreCase = true) == true ||
                provider.subServices.any { it.name.contains(searchQuery, ignoreCase = true) }
            }

            matchesCategory && matchesSearch
        }
    }

    Scaffold(
        modifier = modifier,
        bottomBar = { BottomNavigationBar(selectedTab = 0, onTabSelected = onBottomNavigation) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Content with compact header
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                // Compact Header with Search
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(discoverGradient(isDarkTheme))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        // Title and Icons Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                Lang.str("discover.title"),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                // Refresh button
                                IconButton(
                                    onClick = handleRefresh,
                                    enabled = !isManualRefreshing && discoveryState !is LoadingState.Loading
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Onyesha upya",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(onClick = { /* TODO notifications */ }) {
                                    Icon(
                                        Icons.Default.NotificationsNone,
                                        contentDescription = "Arifa",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(onClick = { /* TODO settings */ }) {
                                    Icon(
                                        Icons.Default.Tune,
                                        contentDescription = "Vichujio",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Integrated Search + Location
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                showSearchSuggestions = it.isNotBlank()
                                onSearch(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(Lang.str("discover.search.placeholder"), style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            trailingIcon = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (searchQuery.isNotBlank()) {
                                        IconButton(onClick = {
                                            searchQuery = ""
                                            showSearchSuggestions = false
                                            onSearch("")
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = "Futa", modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = "Karibu nami",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { /* TODO: Near me filter */ }
                                    )
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                // Search Suggestions Dropdown
                if (showSearchSuggestions && searchSuggestions.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                searchSuggestions.forEach { suggestion ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                searchQuery = suggestion
                                                showSearchSuggestions = false
                                                onSearch(suggestion)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            suggestion,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Subtle Category Filter Chips (single line)
                if (categories.isNotEmpty()) {
                    item {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategories.isEmpty(),
                                    onClick = { selectedCategories = setOf() },
                                    label = { Text("Zote", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                        selectedLabelColor = Color.White,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    border = if (selectedCategories.isEmpty()) null else FilterChipDefaults.filterChipBorder(
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                        enabled = true,
                                        selected = false
                                    )
                                )
                            }
                            items(categories) { category ->
                                FilterChip(
                                    selected = selectedCategories.contains(category),
                                    onClick = {
                                        selectedCategories = if (selectedCategories.contains(category)) {
                                            selectedCategories - category
                                        } else {
                                            selectedCategories + category
                                        }
                                    },
                                    label = { Text(category, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                        selectedLabelColor = Color.White,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    border = if (selectedCategories.contains(category)) null else FilterChipDefaults.filterChipBorder(
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                        enabled = true,
                                        selected = false
                                    )
                                )
                            }
                        }
                    }
                }

                // Recent Areas Section
                if (recentAreas.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(16.dp))
                        SectionHeader(
                            title = "Maeneo",
                            actionLabel = "Zaidi",
                            onActionClick = { /* TODO */ },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            items(recentAreas, key = { it.id }) { area ->
                                RecentAreaCard(
                                    area = area,
                                    onClick = {
                                        onSelectArea(area)
                                        onAreaOpenNow(area)
                                    }
                                )
                            }
                        }
                    }
                }

                // Top Providers Section
                item {
                    Spacer(Modifier.height(24.dp))
                    SectionHeader(
                        title = Lang.str("discover.sections.providers"),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                }

                // State-based content
                when (discoveryState) {
                    is LoadingState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 64.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(40.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        Lang.str("discover.loading"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is LoadingState.Error -> {
                        item {
                            ErrorStateCard(
                                errorMessage = discoveryState.message,
                                errorType = discoveryState.errorType,
                                onRetry = onRetry
                            )
                        }
                    }

                    is LoadingState.Success -> {
                        if (filteredProviders.isEmpty()) {
                            // Show empty state
                            item {
                                EmptyStateCard(
                                    title = if (searchQuery.isNotBlank() || selectedCategories.isNotEmpty()) {
                                        "Hakuna matokeo"
                                    } else {
                                        "Hakuna watoa huduma"
                                    },
                                    message = if (searchQuery.isNotBlank() || selectedCategories.isNotEmpty()) {
                                        "Jaribu kubadilisha vichujio au utafutaji"
                                    } else {
                                        "Hakuna watoa huduma waliopatikana kwa sasa. Tafadhali angalia baadaye."
                                    }
                                )
                            }
                        } else {
                            // Show provider cards
                            items(filteredProviders, key = { it.id }) { provider ->
                                ProviderCard(
                                    provider = provider,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    onClick = { onSelectProvider(provider) },
                                    onOpenNow = { onOpenNow(provider) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    actionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DiscoverScreenPreview() {
    HubiTheme {
        DiscoverScreen(
            discoveryState = LoadingState.Success(DiscoveryResult(emptyList(), emptyList())),
            onRetry = {},
            onSelectArea = {},
            onSelectProvider = {},
            onOpenNow = { _ -> },
            onAreaOpenNow = { _ -> },
            onSearch = {}
        )
    }
}
