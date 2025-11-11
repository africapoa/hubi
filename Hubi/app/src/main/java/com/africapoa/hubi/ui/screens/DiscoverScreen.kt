package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    recentAreas: List<Area>,
    topProviders: List<ServiceProvider>,
    onSelectArea: (Area) -> Unit,
    onSelectProvider: (ServiceProvider) -> Unit,
    onOpenNow: (ServiceProvider) -> Unit,
    onAreaOpenNow: (Area) -> Unit,
    onSearch: (String) -> Unit,
    onBottomNavigation: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategories by rememberSaveable { mutableStateOf(setOf<String>()) }
    var showSearchSuggestions by remember { mutableStateOf(false) }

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
            // Content with gradient header
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                // Gradient Header
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .background(DiscoverGradient)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            // Top bar with icons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Gundua huduma",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(onClick = { /* TODO notifications */ }) {
                                        Icon(
                                            Icons.Default.NotificationsNone,
                                            contentDescription = "Arifa",
                                            tint = Color.White
                                        )
                                    }
                                    IconButton(onClick = { /* TODO settings */ }) {
                                        Icon(
                                            Icons.Default.Tune,
                                            contentDescription = "Vichujio",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Elevated Search Card (overlapping header)
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column {
                            Spacer(Modifier.height(0.dp)) // Adjust overlap
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        showSearchSuggestions = it.isNotBlank()
                                        onSearch(it)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    placeholder = { Text("Tafuta huduma au eneo...") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Search, contentDescription = null)
                                    },
                                    trailingIcon = if (searchQuery.isNotBlank()) {
                                        {
                                            IconButton(onClick = {
                                                searchQuery = ""
                                                showSearchSuggestions = false
                                                onSearch("")
                                            }) {
                                                Icon(Icons.Default.Close, contentDescription = "Futa")
                                            }
                                        }
                                    } else null,
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedBorderColor = Color.Transparent
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                )
                            }

                            // Search Suggestions Dropdown
                            if (showSearchSuggestions && searchSuggestions.isNotEmpty()) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp)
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
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.Search,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Text(
                                                    suggestion,
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }

                // "Karibu nami" chip
                item {
                    AssistChip(
                        onClick = { /* TODO: Near me filter */ },
                        label = { Text("Karibu nami") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            labelColor = MaterialTheme.colorScheme.primary,
                            leadingIconContentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // Category Filter Chips
                if (categories.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(16.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategories.isEmpty(),
                                    onClick = { selectedCategories = setOf() },
                                    label = { Text("Zote") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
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
                                    label = { Text(category) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                // Recent Areas Section
                if (recentAreas.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(24.dp))
                        SectionHeader(
                            title = "Maeneo ya Dar",
                            actionLabel = "Tazama yote",
                            onActionClick = { /* TODO */ },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                        title = "Watoa huduma bora",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                }

                // Provider cards (filtered by selected categories)
                items(filteredProviders, key = { it.id }) { provider ->
                    ProviderCard(
                        provider = provider,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        onClick = { onSelectProvider(provider) },
                        onOpenNow = { onOpenNow(provider) }
                    )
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
            recentAreas = emptyList(),
            topProviders = emptyList(),
            onSelectArea = {},
            onSelectProvider = {},
            onOpenNow = { _ -> },
            onAreaOpenNow = { _ -> },
            onSearch = {}
        )
    }
}
