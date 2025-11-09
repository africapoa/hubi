package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.theme.HubiTheme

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
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Discover services") },
                actions = {
                    IconButton(onClick = { /* TODO notifications */ }) {
                        Icon(Icons.Default.NotificationsNone, contentDescription = "Notifications")
                    }
                    IconButton(onClick = { /* TODO filters */ }) {
                        Icon(Icons.Default.Tune, contentDescription = "Filters")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                SectionHeader(
                    title = "Recent shared areas",
                    actionLabel = "View all",
                    onActionClick = { /* TODO */ }
                )

                Spacer(Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearch(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        AssistChip(
                            onClick = { /* TODO: Near me filter */ },
                            label = { Text("Near me") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null
                                )
                            }
                        )
                    },
                    shape = RoundedCornerShape(32.dp),
                    placeholder = { Text("Search by place or service…") }
                )
            }

            item {
                SectionHeader(title = "Top service providers")
            }

            items(topProviders, key = { it.id }) { provider ->
                ProviderCard(
                    provider = provider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    onClick = { onSelectProvider(provider) },
                    onOpenNow = { onOpenNow(provider) }
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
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
