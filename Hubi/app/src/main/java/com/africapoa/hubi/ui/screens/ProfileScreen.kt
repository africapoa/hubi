package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.africapoa.hubi.R
import com.africapoa.hubi.ui.theme.HubiTheme
import com.africapoa.hubi.ui.theme.ProfileGradient

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userName: String = "John Doe",
    userEmail: String = "johndoe@example.com",
    userPhotoUrl: String? = null,
    onNavigate: (ProfileDestination) -> Unit = {},
    onBottomNavigation: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        bottomBar = { BottomNavigationBar(selectedTab = 3, onTabSelected = onBottomNavigation) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Gradient Header with Profile
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ProfileGradient)
                        .statusBarsPadding()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Large profile photo
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = userName,
                            modifier = Modifier
                                .size(120.dp)
                                .clip(CircleShape)
                                .border(4.dp, Color.White, CircleShape),
                            contentScale = ContentScale.Crop,
                            error = painterResource(R.drawable.hubi),
                            placeholder = painterResource(R.drawable.hubi)
                        )

                        Text(
                            userName,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            userEmail,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(20.dp))
            }

            // Maleneo aa Akaunti (Account Settings)
            item {
                SectionHeader(
                    title = "Maelezo ya Akaunti",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column {
                        ProfileMenuItem(
                            icon = Icons.Default.Person,
                            title = "Profili",
                            subtitle = "Hariri maelezo yako",
                            onClick = { onNavigate(ProfileDestination.EditProfile) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            icon = Icons.Default.CameraAlt,
                            title = "Picha",
                            subtitle = "Badilisha picha yako",
                            onClick = { onNavigate(ProfileDestination.Camera) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            icon = Icons.Default.Notifications,
                            title = "Arifa",
                            subtitle = "Dhibiti arifa",
                            onClick = { onNavigate(ProfileDestination.Notifications) }
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }

            // Historia (History)
            item {
                SectionHeader(
                    title = "Historia",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column {
                        ProfileMenuItem(
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            title = "Maudhui yangu",
                            subtitle = "Tazama maudhui yako",
                            badge = "3",
                            onClick = { onNavigate(ProfileDestination.MyBookings) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            icon = Icons.Default.Favorite,
                            title = "Vipenzi",
                            subtitle = "Watoa huduma unaopenda",
                            badge = "5",
                            onClick = { onNavigate(ProfileDestination.Favorites) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            icon = Icons.Default.Payment,
                            title = "Malipo",
                            subtitle = "Historia ya malipo",
                            onClick = { onNavigate(ProfileDestination.Payments) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            icon = Icons.Default.Star,
                            title = "Tathmini",
                            subtitle = "Tathmini zako",
                            onClick = { onNavigate(ProfileDestination.Reviews) }
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }

            // Usaidizi (Support)
            item {
                SectionHeader(
                    title = "Usaidizi",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column {
                        ProfileMenuItem(
                            icon = Icons.AutoMirrored.Filled.Help,
                            title = "Msaada",
                            subtitle = "Maswali yanayoulizwa sana",
                            onClick = { onNavigate(ProfileDestination.Help) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            icon = Icons.Default.Info,
                            title = "Kuhusu",
                            subtitle = "Maelezo ya programu",
                            onClick = { onNavigate(ProfileDestination.About) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            title = "Toka",
                            subtitle = "Ondoka kwenye akaunti",
                            iconTint = MaterialTheme.colorScheme.error,
                            onClick = { onNavigate(ProfileDestination.Logout) }
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(32.dp))
            }

            // App version
            item {
                Text(
                    "Toleo 1.0.0",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        modifier = modifier,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Medium
    )
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Icon
            Icon(
                icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )

            // Title and subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Badge or arrow
            if (badge != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

sealed class ProfileDestination {
    object EditProfile : ProfileDestination()
    object Camera : ProfileDestination()
    object Notifications : ProfileDestination()
    object MyBookings : ProfileDestination()
    object Favorites : ProfileDestination()
    object Payments : ProfileDestination()
    object Reviews : ProfileDestination()
    object Help : ProfileDestination()
    object About : ProfileDestination()
    object Logout : ProfileDestination()
}
