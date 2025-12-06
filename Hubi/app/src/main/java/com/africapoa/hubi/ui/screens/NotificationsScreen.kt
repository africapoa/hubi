package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.notifications.NotificationSettingsDto
import com.africapoa.hubi.data.notifications.NotificationsRepository
import com.africapoa.hubi.data.notifications.UpdateNotificationSettingsRequest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { NotificationsRepository(context) }
    val scope = rememberCoroutineScope()

    var settings by remember { mutableStateOf<NotificationSettingsDto?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        repository.getSettings()
            .onSuccess { settings = it }
            .onFailure { errorMessage = it.message ?: "Kosa limetokea" }
        isLoading = false
    }

    fun updateSetting(update: UpdateNotificationSettingsRequest) {
        scope.launch {
            isSaving = true
            repository.updateSettings(update)
                .onSuccess { settings = it }
                .onFailure { errorMessage = it.message }
            isSaving = false
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Mipangilio ya Arifa") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Rudi")
                    }
                },
                actions = {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .padding(end = 16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2196F3),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF2196F3))
                }
            }

            errorMessage != null && settings == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            errorMessage ?: "Kosa limetokea",
                            textAlign = TextAlign.Center,
                            color = Color.Gray
                        )
                    }
                }
            }

            settings != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Spacer(Modifier.height(8.dp))

                    // Notification Channels Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Njia za Arifa",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(16.dp))

                            NotificationToggle(
                                title = "Arifa za Simu",
                                subtitle = "Pokea arifa kwenye simu",
                                checked = settings!!.pushEnabled,
                                onCheckedChange = {
                                    updateSetting(UpdateNotificationSettingsRequest(pushEnabled = it))
                                }
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            NotificationToggle(
                                title = "Barua Pepe",
                                subtitle = "Pokea arifa kwa email",
                                checked = settings!!.emailEnabled,
                                onCheckedChange = {
                                    updateSetting(UpdateNotificationSettingsRequest(emailEnabled = it))
                                }
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            NotificationToggle(
                                title = "SMS",
                                subtitle = "Pokea ujumbe mfupi",
                                checked = settings!!.smsEnabled,
                                onCheckedChange = {
                                    updateSetting(UpdateNotificationSettingsRequest(smsEnabled = it))
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Notification Types Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Aina za Arifa",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(16.dp))

                            NotificationToggle(
                                title = "Masasisho ya Miadi",
                                subtitle = "Arifa kuhusu miadi yako",
                                checked = settings!!.bookingUpdates,
                                onCheckedChange = {
                                    updateSetting(UpdateNotificationSettingsRequest(bookingUpdates = it))
                                }
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            NotificationToggle(
                                title = "Ujumbe Mpya",
                                subtitle = "Arifa za ujumbe kutoka kwa watoa huduma",
                                checked = settings!!.messages,
                                onCheckedChange = {
                                    updateSetting(UpdateNotificationSettingsRequest(messages = it))
                                }
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            NotificationToggle(
                                title = "Matangazo na Ofa",
                                subtitle = "Punguzo na ofa maalum",
                                checked = settings!!.promotions,
                                onCheckedChange = {
                                    updateSetting(UpdateNotificationSettingsRequest(promotions = it))
                                }
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            NotificationToggle(
                                title = "Watoa Huduma Karibu",
                                subtitle = "Watoa huduma wapya katika eneo lako",
                                checked = settings!!.nearbyProviders,
                                onCheckedChange = {
                                    updateSetting(UpdateNotificationSettingsRequest(nearbyProviders = it))
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Info Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Info,
                                null,
                                tint = Color(0xFF2196F3),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "Mipangilio yako inabadilishwa moja kwa moja. Unaweza kubadilisha wakati wowote.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF1976D2)
                            )
                        }
                    }

                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun NotificationToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF2196F3),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color.Gray
            )
        )
    }
}
