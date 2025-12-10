package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.utils.Lang
import com.africapoa.hubi.ui.theme.profileGradient
import com.africapoa.hubi.ui.design.CardStyle
import com.africapoa.hubi.ui.design.HubiCard
import com.africapoa.hubi.ui.design.HubiSpacing

// Wave shape with smooth bezier curve - matching LoginScreen
private val WaveShape = GenericShape { size, _ ->
    val width = size.width
    val height = size.height
    moveTo(0f, 0f)
    lineTo(width, 0f)
    lineTo(width, height)
    cubicTo(width * 0.75f, height - 60f, width * 0.25f, height + 60f, 0f, height)
    close()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userName: String = "John Doe",
    userEmail: String = "johndoe@example.com",
    userPhotoUrl: String? = null,
    userCoverPhotoUrl: String? = null,
    userRole: String = "customer",
    userPreferences: UserPreferences? = null,
    currentLanguage: String = "swahili",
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
                ProfileHeader(
                    userName = userName,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl,
                    userCoverPhotoUrl = userCoverPhotoUrl,
                    isDarkTheme = isDarkTheme,
                    isUploadingProfilePhoto = isUploadingProfilePhoto,
                    isUploadingCoverPhoto = isUploadingCoverPhoto,
                    onChangeProfilePhoto = onChangeProfilePhoto,
                    onChangeCoverPhoto = onChangeCoverPhoto
                )
            }

            item { Spacer(Modifier.height(20.dp)) }

            // Provider Dashboard card (only for providers)
            if (userRole == "provider") {
                item {
                    val badgeCounts by NotificationHelper.badgeCounts.collectAsState()
                    ProviderDashboardCard(
                        badgeCount = badgeCounts.dashboard,
                        onClick = onProviderDashboard
                    )
                }
                item { Spacer(Modifier.height(HubiSpacing.lg)) }
            }

            // Become a Provider card (only for customers)
            if (userRole == "customer") {
                item {
                    BecomeProviderCard(onClick = { onNavigate(ProfileDestination.BecomeProvider) })
                }
                item { Spacer(Modifier.height(20.dp)) }
            }

            // Account Settings Section
            item {
                ProfileMenuSection(
                    title = Lang.str("profile.sections.accountInfo"),
                    items = listOf(
                        MenuItem(Icons.Default.Person, Lang.str("profile.menu.profile.label"), Lang.str("profile.menu.profile.description")) { onNavigate(ProfileDestination.EditProfile) },
                        MenuItem(Icons.Default.CameraAlt, Lang.str("profile.menu.camera.label"), Lang.str("profile.menu.camera.description")) { onNavigate(ProfileDestination.Camera) },
                        MenuItem(Icons.Default.Notifications, Lang.str("profile.menu.notifications.label"), Lang.str("profile.menu.notifications.description")) { onNavigate(ProfileDestination.Notifications) },
                        MenuItem(Icons.Default.Language, "Lugha / Language", if (currentLanguage == "swahili") Lang.str("profile.languageDialog.swahili.name") else Lang.str("profile.languageDialog.english.name")) { showLanguageDialog = true }
                    )
                )
            }

            item { Spacer(Modifier.height(HubiSpacing.xl)) }

            // History Section
            item {
                ProfileMenuSection(
                    title = Lang.str("profile.sections.history"),
                    items = listOf(
                        MenuItem(Icons.AutoMirrored.Filled.Assignment, Lang.str("profile.menu.bookings.label"), Lang.str("profile.menu.bookings.description")) { onNavigate(ProfileDestination.MyBookings) },
                        MenuItem(Icons.Default.Favorite, Lang.str("profile.menu.favorites.label"), Lang.str("profile.menu.favorites.description")) { onNavigate(ProfileDestination.Favorites) },
                        MenuItem(Icons.Default.Payment, Lang.str("profile.menu.payments.label"), Lang.str("profile.menu.payments.description")) { onNavigate(ProfileDestination.Payments) },
                        MenuItem(Icons.Default.Star, Lang.str("profile.menu.reviews.label"), Lang.str("profile.menu.reviews.description")) { onNavigate(ProfileDestination.Reviews) }
                    )
                )
            }

            item { Spacer(Modifier.height(HubiSpacing.xl)) }

            // Support Section
            item {
                ProfileMenuSection(
                    title = Lang.str("profile.sections.support"),
                    items = listOf(
                        MenuItem(Icons.AutoMirrored.Filled.Help, Lang.str("profile.menu.help.label"), Lang.str("profile.menu.help.description")) { onNavigate(ProfileDestination.Help) },
                        MenuItem(Icons.Default.Info, Lang.str("profile.menu.about.label"), Lang.str("profile.menu.about.description")) { onNavigate(ProfileDestination.About) },
                        MenuItem(Icons.AutoMirrored.Filled.ExitToApp, Lang.str("profile.menu.logout.label"), Lang.str("profile.menu.logout.description"), iconTint = MaterialTheme.colorScheme.error) { onNavigate(ProfileDestination.Logout) }
                    )
                )
            }

            item { Spacer(Modifier.height(HubiSpacing.xxl)) }

            // App version
            item {
                Text(
                    Lang.str("profile.version"),
                    modifier = Modifier.fillMaxWidth().padding(bottom = HubiSpacing.lg),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

// Data class for menu items
private data class MenuItem(
    val icon: ImageVector,
    val label: String,
    val description: String,
    val iconTint: Color? = null,
    val onClick: () -> Unit
)

@Composable
private fun ProfileHeader(
    userName: String,
    userEmail: String,
    userPhotoUrl: String?,
    userCoverPhotoUrl: String?,
    isDarkTheme: Boolean,
    isUploadingProfilePhoto: Boolean,
    isUploadingCoverPhoto: Boolean,
    onChangeProfilePhoto: () -> Unit,
    onChangeCoverPhoto: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.42f)
            .padding(bottom = 20.dp)
            .graphicsLayer { shadowElevation = 8.dp.toPx(); shape = WaveShape; clip = true }
            .clip(WaveShape)
    ) {
        // Background
        if (!userCoverPhotoUrl.isNullOrBlank()) {
            AsyncImage(
                model = userCoverPhotoUrl,
                contentDescription = "Cover photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
        } else {
            Box(modifier = Modifier.fillMaxSize().background(profileGradient(isDarkTheme)))
        }

        // Camera button for cover
        IconButton(
            onClick = onChangeCoverPhoto,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
            enabled = !isUploadingCoverPhoto
        ) {
            if (isUploadingCoverPhoto) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.CameraAlt, contentDescription = "Change cover photo", tint = Color.White.copy(alpha = 0.8f))
            }
        }

        // Profile content
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(bottom = 40.dp)
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Profile photo
            ProfileAvatar(
                photoUrl = userPhotoUrl,
                name = userName,
                isUploading = isUploadingProfilePhoto,
                onClick = onChangeProfilePhoto
            )

            Spacer(modifier = Modifier.height(HubiSpacing.lg))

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

@Composable
private fun ProfileAvatar(
    photoUrl: String?,
    name: String,
    isUploading: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(Color(0xFF4A4A4A))
            .border(3.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.isNullOrBlank()) {
            Icon(Icons.Default.Person, contentDescription = name, modifier = Modifier.size(56.dp), tint = Color.White)
        } else {
            SubcomposeAsyncImage(
                model = photoUrl,
                contentDescription = name,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            ) {
                when (painter.state) {
                    is AsyncImagePainter.State.Loading -> CircularProgressIndicator(Modifier.size(32.dp), Color.White, 2.dp)
                    is AsyncImagePainter.State.Error -> Icon(Icons.Default.Person, name, Modifier.size(56.dp), Color.White)
                    else -> SubcomposeAsyncImageContent()
                }
            }
        }
        // Camera overlay
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(36.dp)
                .graphicsLayer { shadowElevation = 8f; shape = CircleShape }
                .clip(CircleShape)
                .background(Color(0xFF2196F3))
                .border(3.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isUploading) {
                CircularProgressIndicator(Modifier.size(20.dp), Color.White, 2.dp)
            } else {
                Icon(Icons.Default.CameraAlt, "Change photo", Modifier.size(20.dp), Color.White)
            }
        }
    }
}

@Composable
private fun ProviderDashboardCard(badgeCount: Int, onClick: () -> Unit) {
    HubiCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = HubiSpacing.lg),
        style = CardStyle.Elevated,
        tintColor = Color(0xFF1976D2),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BadgedBox(badge = {
                    if (badgeCount > 0) Badge(containerColor = Color.Red, contentColor = Color.White) { Text(badgeCount.toString()) }
                }) {
                    Icon(Icons.Default.Dashboard, null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.width(HubiSpacing.lg))
                Column {
                    Text(Lang.str("profile.providerDashboard.title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text(Lang.str("profile.providerDashboard.subtitle"), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                }
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White)
        }
    }
}

@Composable
private fun BecomeProviderCard(onClick: () -> Unit) {
    HubiCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = HubiSpacing.lg),
        style = CardStyle.Elevated,
        tintColor = Color(0xFF2196F3),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.WorkOutline, "Become Provider", tint = Color.White, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(HubiSpacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Text(Lang.str("profile.becomeProvider.title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text(Lang.str("profile.becomeProvider.subtitle"), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White)
        }
    }
}

@Composable
private fun ProfileMenuSection(title: String, items: List<MenuItem>) {
    Column(modifier = Modifier.padding(horizontal = HubiSpacing.lg)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(HubiSpacing.sm))
        HubiCard(modifier = Modifier.fillMaxWidth(), style = CardStyle.Elevated) {
            Column {
                items.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = HubiSpacing.lg))
                    InfoListItem(
                        leadingIcon = item.icon,
                        leadingIconTint = item.iconTint ?: MaterialTheme.colorScheme.primary,
                        label = item.label,
                        value = item.description,
                        showTrailingArrow = true,
                        onClick = item.onClick,
                        contentPadding = PaddingValues(horizontal = HubiSpacing.lg, vertical = HubiSpacing.lg)
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguagePickerDialog(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        HubiCard(modifier = Modifier.fillMaxWidth().padding(HubiSpacing.lg)) {
            Column(modifier = Modifier.padding(HubiSpacing.xl)) {
                Text(
                    text = Lang.str("profile.languageDialog.title"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(HubiSpacing.lg))

                LanguageOption("swahili", currentLanguage, onLanguageSelected)
                Spacer(Modifier.height(HubiSpacing.md))
                LanguageOption("english", currentLanguage, onLanguageSelected)

                Spacer(Modifier.height(HubiSpacing.lg))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(Lang.str("profile.languageDialog.closeButton"))
                }
            }
        }
    }
}

@Composable
private fun LanguageOption(language: String, currentLanguage: String, onSelect: (String) -> Unit) {
    val isSelected = currentLanguage == language
    val nameKey = "profile.languageDialog.$language.name"
    val descKey = "profile.languageDialog.$language.description"

    HubiCard(
        modifier = Modifier.fillMaxWidth(),
        tintColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF5F5F5),
        onClick = { onSelect(language) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(HubiSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = Lang.str(nameKey),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = Lang.str(descKey),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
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
