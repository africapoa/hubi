package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pushNotifications by remember { mutableStateOf(true) }
    var emailNotifications by remember { mutableStateOf(false) }
    var smsNotifications by remember { mutableStateOf(false) }
    var bookingUpdates by remember { mutableStateOf(true) }
    var promotions by remember { mutableStateOf(true) }
    var newMessages by remember { mutableStateOf(true) }
    var providerNearby by remember { mutableStateOf(false) }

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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2196F3),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // Notification Channels
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Njia za Kupokea Arifa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2196F3)
                    )
                    Spacer(Modifier.height(16.dp))

                    NotificationToggle(
                        title = "Arifa za Programu",
                        description = "Pokea arifa kwenye simu yako",
                        checked = pushNotifications,
                        onCheckedChange = { pushNotifications = it }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    NotificationToggle(
                        title = "Barua Pepe",
                        description = "Pokea arifa kupitia barua pepe",
                        checked = emailNotifications,
                        onCheckedChange = { emailNotifications = it }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    NotificationToggle(
                        title = "SMS",
                        description = "Pokea arifa kupitia ujumbe mfupi",
                        checked = smsNotifications,
                        onCheckedChange = { smsNotifications = it }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Notification Types
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Aina za Arifa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2196F3)
                    )
                    Spacer(Modifier.height(16.dp))

                    NotificationToggle(
                        title = "Masasisho ya Miadi",
                        description = "Arifa kuhusu hali ya miadi yako",
                        checked = bookingUpdates,
                        onCheckedChange = { bookingUpdates = it }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    NotificationToggle(
                        title = "Ujumbe Mpya",
                        description = "Arifa za ujumbe kutoka kwa watoa huduma",
                        checked = newMessages,
                        onCheckedChange = { newMessages = it }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    NotificationToggle(
                        title = "Matangazo na Ofa",
                        description = "Punguzo na matangazo maalum",
                        checked = promotions,
                        onCheckedChange = { promotions = it }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    NotificationToggle(
                        title = "Watoa Huduma Karibu",
                        description = "Arifa wakati watoa huduma wako karibu",
                        checked = providerNearby,
                        onCheckedChange = { providerNearby = it }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFE3F2FD)
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "ℹ️",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Text(
                        text = "Unaweza kubadilisha mipangilio yako ya arifa wakati wowote. " +
                                "Arifa muhimu kama masasisho ya miadi zitakuwa zinawashwa kila wakati.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF1976D2)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun NotificationToggle(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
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
