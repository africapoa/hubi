@file:Suppress("unused")
package com.africapoa.hubi.ui.screens

/**
 * This file re-exports components from their new locations for backwards compatibility.
 * New code should import directly from:
 * - com.africapoa.hubi.ui.components.Navigation (BottomNavigationBar)
 * - com.africapoa.hubi.ui.components.ProviderCards (ProviderCard, ServiceOnMapCard, ProviderAvatar)
 * - com.africapoa.hubi.ui.components.StateComponents (ErrorStateCard, EmptyStateCard)
 * - com.africapoa.hubi.ui.components.DiscoveryCards (SectionHeader, RecentAreaCard)
 */

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.africapoa.hubi.ui.components.BottomNavigationBar as BottomNavigationBarImpl
import com.africapoa.hubi.ui.components.EmptyStateCard as EmptyStateCardImpl
import com.africapoa.hubi.ui.components.ErrorStateCard as ErrorStateCardImpl
import com.africapoa.hubi.ui.components.ProviderAvatar as ProviderAvatarImpl
import com.africapoa.hubi.ui.components.ProviderCard as ProviderCardImpl
import com.africapoa.hubi.ui.components.RecentAreaCard as RecentAreaCardImpl
import com.africapoa.hubi.ui.components.SectionHeader as SectionHeaderImpl
import com.africapoa.hubi.ui.components.ServiceOnMapCard as ServiceOnMapCardImpl

// Re-export from Navigation.kt
@Composable
fun BottomNavigationBar(
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {}
) = BottomNavigationBarImpl(selectedTab, onTabSelected)

// Re-export from DiscoveryCards.kt
@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) = SectionHeaderImpl(title, actionLabel, onActionClick)

@Composable
fun RecentAreaCard(
    area: Area,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) = RecentAreaCardImpl(area, onClick, modifier)

// Re-export from ProviderCards.kt
@Composable
fun ProviderCard(
    provider: ServiceProvider,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenNow: () -> Unit = {}
) = ProviderCardImpl(provider, onClick, modifier, onOpenNow)

@Composable
fun ServiceOnMapCard(
    provider: ServiceProvider,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) = ServiceOnMapCardImpl(provider, selected, onClick, modifier)

@Composable
fun ProviderAvatar(imageUrl: String?) = ProviderAvatarImpl(imageUrl)

// Re-export from StateComponents.kt
@Composable
fun ErrorStateCard(
    errorMessage: String,
    errorType: LoadingState.ErrorType = LoadingState.ErrorType.UNKNOWN,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) = ErrorStateCardImpl(errorMessage, errorType, onRetry, modifier)

@Composable
fun EmptyStateCard(
    title: String = "Hakuna matokeo",
    message: String = "Hakuna watoa huduma waliopatikana",
    icon: ImageVector = Icons.Default.SearchOff,
    modifier: Modifier = Modifier
) = EmptyStateCardImpl(title, message, icon, modifier)
