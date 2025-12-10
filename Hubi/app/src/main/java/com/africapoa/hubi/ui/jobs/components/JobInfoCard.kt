package com.africapoa.hubi.ui.jobs.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.components.Avatar
import com.africapoa.hubi.ui.components.AvatarShape
import com.africapoa.hubi.ui.jobs.*

/**
 * Combined job info card showing:
 * - Party info (provider/customer)
 * - Service items with prices
 * - Platform fee
 * - Total with payment status badge
 *
 * Placed at the top of job detail screens.
 */
@Composable
fun JobInfoCard(
    job: UnifiedJobState,
    onCall: (() -> Unit)? = null,
    onPhotoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Party info row
            PartyInfoRow(
                party = job.otherParty,
                role = job.role,
                category = job.category,
                onCall = onCall,
                onPhotoClick = onPhotoClick
            )

            // Service items
            if (job.items.isNotEmpty() || job.pricing.serviceTotal > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ServiceItemsList(
                    items = job.items,
                    serviceTotal = job.pricing.serviceTotal,
                    platformFee = job.pricing.platformFee,
                    isPaid = job.pricing.isPaid
                )
            }
        }
    }
}

@Composable
private fun PartyInfoRow(
    party: PartyInfo,
    role: JobRole,
    category: String?,
    onCall: (() -> Unit)?,
    onPhotoClick: (() -> Unit)?
) {
    val partyLabel = when (role) {
        is JobRole.Customer -> category ?: "Mtoa Huduma"
        is JobRole.Provider -> "Mteja"
    }
    val proximityLabel = when (role) {
        is JobRole.Customer -> "Karibu nawe"
        is JobRole.Provider -> null
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Avatar(
            imageUrl = party.photoUrl,
            size = 56.dp,
            shape = AvatarShape.Circle,
            onClick = onPhotoClick
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = party.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = partyLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (proximityLabel != null) {
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = proximityLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (onCall != null && !party.phone.isNullOrBlank()) {
            FilledIconButton(
                onClick = onCall,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Icon(
                    Icons.Default.Phone,
                    contentDescription = "Piga simu",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun ServiceItemsList(
    items: List<JobItemState>,
    serviceTotal: Int,
    platformFee: Int,
    isPaid: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Individual service items
        if (items.isNotEmpty()) {
            items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "TZS ${"%,d".format(item.price)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Platform fee (Ada ya Hubi)
        if (platformFee > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Ada ya Hubi",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "TZS ${"%,d".format(platformFee)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

        // Total row with payment badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Jumla",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val total = if (items.isNotEmpty()) {
                    items.sumOf { it.price } + platformFee
                } else {
                    serviceTotal + platformFee
                }
                Text(
                    text = "TZS ${"%,d".format(total)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                // Payment status badge
                Surface(
                    color = if (isPaid) TimelineColors.green.copy(alpha = 0.15f)
                    else TimelineColors.orange.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isPaid) "Imelipwa" else "Inasubiri",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isPaid) TimelineColors.green else TimelineColors.orange,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
