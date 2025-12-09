package com.africapoa.hubi.ui.jobs.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.jobs.JobRole
import com.africapoa.hubi.ui.jobs.PartyInfo

/**
 * Card showing the other party's info with call/navigate actions.
 */
@Composable
fun PartyInfoCard(
    party: PartyInfo,
    role: JobRole,
    onCall: (() -> Unit)?,
    onNavigate: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val partyLabel = when (role) {
        is JobRole.Customer -> "Mtoa Huduma"
        is JobRole.Provider -> "Mteja"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Avatar placeholder
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(Color(0xFFE3F2FD), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = Color(0xFF1976D2)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            // Party name
            Text(
                text = party.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            // Party label (Mteja / Mtoa Huduma)
            Text(
                text = partyLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        // Action buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Call button
            if (onCall != null && !party.phone.isNullOrBlank()) {
                FilledTonalIconButton(
                    onClick = onCall,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.Phone,
                        contentDescription = "Piga simu",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Navigate button
            if (onNavigate != null && party.latitude != null && party.longitude != null) {
                FilledTonalIconButton(
                    onClick = onNavigate,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.Navigation,
                        contentDescription = "Elekeza",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
