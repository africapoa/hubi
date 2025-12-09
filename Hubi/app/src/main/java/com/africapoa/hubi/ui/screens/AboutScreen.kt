package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.R
import com.africapoa.hubi.ui.components.HubiScaffold

@Composable
fun AboutScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    HubiScaffold(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(24.dp))
                Text("Kuhusu")
            }
        },
        onBack = onBack,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))

            // App Logo
            Card(
                modifier = Modifier.size(120.dp),
                shape = RoundedCornerShape(60.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.hubi),
                        contentDescription = "Logo ya Hubi",
                        modifier = Modifier.size(100.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // App Name
            Text(
                text = "Hubi",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2196F3)
            )

            Spacer(Modifier.height(8.dp))

            // Version
            Text(
                text = "Toleo 1.0.0",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )

            Spacer(Modifier.height(32.dp))

            // App Description
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Kwa Huduma na Bidhaa bora",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2196F3)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Hubi ni jukwaa linalounganisha watoa huduma na watumiaji. " +
                                "Pata huduma za haraka na za ubora kutoka kwa wataalamu wa karibu nawe.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF424242),
                        textAlign = TextAlign.Justify
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Contact Information
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Mawasiliano",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2196F3)
                    )
                    Spacer(Modifier.height(12.dp))

                    InfoRow(label = "Barua pepe", value = "info@hubi.co.tz")
                    Spacer(Modifier.height(8.dp))
                    InfoRow(label = "Simu", value = "+255 123 456 789")
                    Spacer(Modifier.height(8.dp))
                    InfoRow(label = "Tovuti", value = "www.hubi.co.tz")
                }
            }

            Spacer(Modifier.height(16.dp))

            // Legal
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Masharti na Sera",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2196F3)
                    )
                    Spacer(Modifier.height(12.dp))

                    TextButton(
                        onClick = { /* TODO: Open terms */ },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Masharti ya Matumizi",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Start
                        )
                    }

                    TextButton(
                        onClick = { /* TODO: Open privacy */ },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Sera ya Faragha",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            // Copyright
            Text(
                text = "© 2025 Hubi. Haki zote zimehifadhiwa.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF424242),
            fontWeight = FontWeight.Medium
        )
    }
}
