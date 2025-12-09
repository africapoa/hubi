package com.africapoa.hubi.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.services.NotificationHelper
import com.africapoa.hubi.utils.Lang

@Composable
fun BottomNavigationBar(
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {}
) {
    val badgeCounts by NotificationHelper.badgeCounts.collectAsState()

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = Lang.str("bottomNav.discover")) },
            label = { Text(Lang.str("bottomNav.discover")) },
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Map, contentDescription = Lang.str("bottomNav.map")) },
            label = { Text(Lang.str("bottomNav.map")) },
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) }
        )
        // Bookings tab with badge
        NavigationBarItem(
            icon = {
                BadgedBox(
                    badge = {
                        if (badgeCounts.bookings > 0) {
                            Badge { Text(badgeCounts.bookings.toString()) }
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = Lang.str("bottomNav.bookings"))
                }
            },
            label = { Text(Lang.str("bottomNav.bookings")) },
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) }
        )
        // Profile tab with badge (shows dashboard updates for providers)
        NavigationBarItem(
            icon = {
                BadgedBox(
                    badge = {
                        if (badgeCounts.dashboard > 0) {
                            Badge { Text(badgeCounts.dashboard.toString()) }
                        }
                    }
                ) {
                    Icon(Icons.Default.Person, contentDescription = Lang.str("bottomNav.profile"))
                }
            },
            label = { Text(Lang.str("bottomNav.profile")) },
            selected = selectedTab == 3,
            onClick = { onTabSelected(3) }
        )
    }
}
