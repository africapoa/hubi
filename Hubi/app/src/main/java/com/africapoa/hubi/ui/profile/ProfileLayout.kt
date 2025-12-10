package com.africapoa.hubi.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.africapoa.hubi.ui.design.HubiSpacing

/**
 * Main profile layout with edge-to-edge cover photo and floating card.
 *
 * Usage:
 * ```
 * ProfileLayout(
 *     coverUrl = provider.coverPhotoUrl,
 *     avatarUrl = provider.imageUrl,
 *     name = provider.name,
 *     subtitle = "${provider.category} · ${provider.areaName}",
 *     badges = listOf(
 *         ProfileBadge.Rating(provider.rating),
 *         ProfileBadge.Distance(provider.distanceKm),
 *         ProfileBadge.Status(provider.isOpenNow)
 *     ),
 *     onBack = onBackClick,
 *     floatingAction = {
 *         ExtendedFloatingActionButton(onClick = onBookClick) {
 *             Text("Omba huduma")
 *         }
 *     }
 * ) {
 *     ProfileSection(title = "Huduma") {
 *         // Service items
 *     }
 * }
 * ```
 */
@Composable
fun ProfileLayout(
    coverUrl: String?,
    avatarUrl: String?,
    name: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    badges: List<ProfileBadge> = emptyList(),
    coverHeight: Dp = 220.dp,
    cardOffset: Dp = (-70).dp,
    enableImageViewer: Boolean = true,
    floatingAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var showImageViewer by remember { mutableStateOf(false) }
    var viewerImageUrl by remember { mutableStateOf<String?>(null) }

    // Full-screen image viewer
    if (enableImageViewer && showImageViewer && viewerImageUrl != null) {
        ProfileImageViewer(
            imageUrl = viewerImageUrl!!,
            onDismiss = { showImageViewer = false }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
        ) {
            // Cover photo
            ProfileCoverPhoto(
                coverUrl = coverUrl,
                height = coverHeight,
                onClick = if (enableImageViewer && !coverUrl.isNullOrBlank()) {
                    {
                        viewerImageUrl = coverUrl
                        showImageViewer = true
                    }
                } else null
            )

            // Main card overlapping cover
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = cardOffset)
                    .padding(horizontal = HubiSpacing.lg),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Avatar section
                    ProfileAvatarSection(
                        avatarUrl = avatarUrl,
                        name = name,
                        subtitle = subtitle,
                        badges = badges,
                        onAvatarClick = if (enableImageViewer && !avatarUrl.isNullOrBlank()) {
                            {
                                viewerImageUrl = avatarUrl
                                showImageViewer = true
                            }
                        } else null
                    )

                    // Content sections
                    content()
                }
            }

            // Bottom spacing for floating action
            if (floatingAction != null) {
                Spacer(Modifier.height(80.dp))
            }
        }

        // Floating back button
        ProfileBackButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart)
        )

        // Floating action button
        floatingAction?.let {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(HubiSpacing.lg)
                    .navigationBarsPadding()
            ) {
                it()
            }
        }
    }
}

/**
 * Full-screen image viewer dialog.
 */
@Composable
fun ProfileImageViewer(
    imageUrl: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "Full size image",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

/**
 * Simplified profile layout without cover photo (for user's own profile).
 */
@Composable
fun SimpleProfileLayout(
    avatarUrl: String?,
    name: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    badges: List<ProfileBadge> = emptyList(),
    topBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = topBar,
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            ProfileAvatarSection(
                avatarUrl = avatarUrl,
                name = name,
                subtitle = subtitle,
                badges = badges
            )

            content()
        }
    }
}
