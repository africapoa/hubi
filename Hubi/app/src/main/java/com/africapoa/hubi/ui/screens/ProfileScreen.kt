package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.africapoa.hubi.services.NotificationHelper
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.compose.AsyncImagePainter
import com.africapoa.hubi.R
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.Lang
import com.africapoa.hubi.ui.theme.HubiTheme
import com.africapoa.hubi.ui.theme.profileGradient

// Wave shape with smooth bezier curve - matching LoginScreen
private val WaveShape = GenericShape { size, _ ->
    val width = size.width
    val height = size.height

    moveTo(0f, 0f)
    lineTo(width, 0f)
    lineTo(width, height)

    // Create smooth bezier curve wave
    cubicTo(
        width * 0.75f, height - 60f,  // Control point 1
        width * 0.25f, height + 60f,  // Control point 2
        0f, height                     // End point
    )

    close()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userName: String = "John Doe",
    userEmail: String = "johndoe@example.com",
    userPhotoUrl: String? = null,
    userCoverPhotoUrl: String? = null,
    userRole: String = "customer",  // customer, provider, admin
    userPreferences: UserPreferences? = null,
    currentLanguage: String = "swahili",  // Triggers recomposition when language changes
    isUploadingProfilePhoto: Boolean = false,
    isUploadingCoverPhoto: Boolean = false,
    onNavigate: (ProfileDestination) -> Unit = {},
    onProviderDashboard: () -> Unit = {},
    onChangeProfilePhoto: () -> Unit = {},
    onChangeCoverPhoto: () -> Unit = {},
    onBottomNavigation: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDarkTheme = isSystemInDarkTheme()
    var showLanguageDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Language Picker Dialog
    if (showLanguageDialog && userPreferences != null) {
        LanguagePickerDialog(
            currentLanguage = currentLanguage,
            onLanguageSelected = { language ->
                scope.launch {
                    userPreferences.setLanguage(language)
                    showLanguageDialog = false
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    Scaffold(
        modifier = modifier,
        bottomBar = { BottomNavigationBar(selectedTab = 3, onTabSelected = onBottomNavigation) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            // Wave header with cover photo or gradient
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.42f)
                        .padding(bottom = 20.dp)
                        .graphicsLayer {
                            shadowElevation = 8.dp.toPx()
                            shape = WaveShape
                            clip = true
                        }
                        .clip(WaveShape)
                ) {
                    // Background: Cover photo or gradient
                    if (!userCoverPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userCoverPhotoUrl,
                            contentDescription = "Cover photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        // Dark overlay for text readability
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.3f))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(profileGradient(isDarkTheme))
                        )
                    }

                    // Camera button to change cover photo
                    IconButton(
                        onClick = onChangeCoverPhoto,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(8.dp),
                        enabled = !isUploadingCoverPhoto
                    ) {
                        if (isUploadingCoverPhoto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = "Change cover photo",
                                tint = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    // Content overlay
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(bottom = 40.dp)
                    ) {
                        Spacer(modifier = Modifier.weight(1f))

                        // Profile photo with themed default avatar (tappable to change)
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4A4A4A)) // Solid gray background
                                .border(3.dp, Color.White, CircleShape)
                                .clickable { onChangeProfilePhoto() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (userPhotoUrl.isNullOrBlank()) {
                                // Default person icon when no photo
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = userName,
                                    modifier = Modifier.size(56.dp),
                                    tint = Color.White
                                )
                            } else {
                                SubcomposeAsyncImage(
                                    model = userPhotoUrl,
                                    contentDescription = userName,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                ) {
                                    when (painter.state) {
                                        is AsyncImagePainter.State.Loading -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(32.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                        }
                                        is AsyncImagePainter.State.Error -> {
                                            Icon(
                                                Icons.Default.Person,
                                                contentDescription = userName,
                                                modifier = Modifier.size(56.dp),
                                                tint = Color.White
                                            )
                                        }
                                        else -> {
                                            SubcomposeAsyncImageContent()
                                        }
                                    }
                                }
                            }
                            // Camera icon overlay - positioned outside circle for better visibility
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 0.dp, y = 0.dp)
                                    .size(36.dp)
                                    .graphicsLayer {
                                        shadowElevation = 8f
                                        shape = CircleShape
                                        clip = false
                                    }
                                    .clip(CircleShape)
                                    .background(Color(0xFF2196F3))
                                    .border(3.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isUploadingProfilePhoto) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.CameraAlt,
                                        contentDescription = "Change photo",
                                        modifier = Modifier.size(20.dp),
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Text shadow for better contrast on light backgrounds
                        val textShadow = androidx.compose.ui.graphics.Shadow(
                            color = Color.Black.copy(alpha = 0.7f),
                            offset = androidx.compose.ui.geometry.Offset(1f, 1f),
                            blurRadius = 4f
                        )

                        Text(
                            userName,
                            style = MaterialTheme.typography.headlineMedium.copy(shadow = textShadow),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            userEmail,
                            style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
                            color = Color.White.copy(alpha = 0.9f)
                        )

                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                Spacer(Modifier.height(20.dp))
            }

            // Provider Dashboard card (only show for providers)
            if (userRole == "provider") {
                item {
                    val badgeCounts by NotificationHelper.badgeCounts.collectAsState()

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        onClick = onProviderDashboard,
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1976D2))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BadgedBox(
                                    badge = {
                                        if (badgeCounts.dashboard > 0) {
                                            Badge(
                                                containerColor = Color.Red,
                                                contentColor = Color.White
                                            ) {
                                                Text(badgeCounts.dashboard.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Dashboard,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(Modifier.width(16.dp))
                                Column {
                                    Text(
                                        Lang.str("profile.providerDashboard.title"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        Lang.str("profile.providerDashboard.subtitle"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(16.dp))
                }
            }

            // Become a Provider card (only show for customers)
            if (userRole == "customer") {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onNavigate(ProfileDestination.BecomeProvider) },
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF2196F3)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.WorkOutline,
                                contentDescription = "Become Provider",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    Lang.str("profile.becomeProvider.title"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    Lang.str("profile.becomeProvider.subtitle"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(20.dp))
                }
            }

            // Maleneo aa Akaunti (Account Settings)
            item {
                SectionHeader(
                    title = Lang.str("profile.sections.accountInfo"),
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
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        InfoListItem(
                            leadingIcon = Icons.Default.Person,
                            label = Lang.str("profile.menu.profile.label"),
                            value = Lang.str("profile.menu.profile.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.EditProfile) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        InfoListItem(
                            leadingIcon = Icons.Default.CameraAlt,
                            label = Lang.str("profile.menu.camera.label"),
                            value = Lang.str("profile.menu.camera.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.Camera) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        InfoListItem(
                            leadingIcon = Icons.Default.Notifications,
                            label = Lang.str("profile.menu.notifications.label"),
                            value = Lang.str("profile.menu.notifications.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.Notifications) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        InfoListItem(
                            leadingIcon = Icons.Default.Language,
                            label = "Lugha / Language",
                            value = if (currentLanguage == "swahili") Lang.str("profile.languageDialog.swahili.name") else Lang.str("profile.languageDialog.english.name"),
                            showTrailingArrow = true,
                            onClick = { showLanguageDialog = true },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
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
                    title = Lang.str("profile.sections.history"),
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
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        InfoListItem(
                            leadingIcon = Icons.AutoMirrored.Filled.Assignment,
                            label = Lang.str("profile.menu.bookings.label"),
                            value = Lang.str("profile.menu.bookings.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.MyBookings) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        InfoListItem(
                            leadingIcon = Icons.Default.Favorite,
                            label = Lang.str("profile.menu.favorites.label"),
                            value = Lang.str("profile.menu.favorites.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.Favorites) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        InfoListItem(
                            leadingIcon = Icons.Default.Payment,
                            label = Lang.str("profile.menu.payments.label"),
                            value = Lang.str("profile.menu.payments.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.Payments) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        InfoListItem(
                            leadingIcon = Icons.Default.Star,
                            label = Lang.str("profile.menu.reviews.label"),
                            value = Lang.str("profile.menu.reviews.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.Reviews) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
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
                    title = Lang.str("profile.sections.support"),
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
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        InfoListItem(
                            leadingIcon = Icons.AutoMirrored.Filled.Help,
                            label = Lang.str("profile.menu.help.label"),
                            value = Lang.str("profile.menu.help.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.Help) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        InfoListItem(
                            leadingIcon = Icons.Default.Info,
                            label = Lang.str("profile.menu.about.label"),
                            value = Lang.str("profile.menu.about.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.About) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        InfoListItem(
                            leadingIcon = Icons.AutoMirrored.Filled.ExitToApp,
                            leadingIconTint = MaterialTheme.colorScheme.error,
                            label = Lang.str("profile.menu.logout.label"),
                            value = Lang.str("profile.menu.logout.description"),
                            showTrailingArrow = true,
                            onClick = { onNavigate(ProfileDestination.Logout) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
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
                    Lang.str("profile.version"),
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
private fun LanguagePickerDialog(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = Lang.str("profile.languageDialog.title"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(16.dp))

                // Swahili Option
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLanguageSelected("swahili") },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (currentLanguage == "swahili")
                            MaterialTheme.colorScheme.primaryContainer
                        else Color(0xFFF5F5F5)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Lang.str("profile.languageDialog.swahili.name"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (currentLanguage == "swahili")
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = Lang.str("profile.languageDialog.swahili.description"),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (currentLanguage == "swahili")
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (currentLanguage == "swahili") {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // English Option
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLanguageSelected("english") },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (currentLanguage == "english")
                            MaterialTheme.colorScheme.primaryContainer
                        else Color(0xFFF5F5F5)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Lang.str("profile.languageDialog.english.name"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (currentLanguage == "english")
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = Lang.str("profile.languageDialog.english.description"),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (currentLanguage == "english")
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (currentLanguage == "english") {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(Lang.str("profile.languageDialog.closeButton"))
                }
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
    object BecomeProvider : ProfileDestination()
    object Help : ProfileDestination()
    object About : ProfileDestination()
    object Logout : ProfileDestination()
}
