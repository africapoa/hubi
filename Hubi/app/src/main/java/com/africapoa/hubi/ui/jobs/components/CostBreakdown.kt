package com.africapoa.hubi.ui.jobs.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.jobs.JobRole
import com.africapoa.hubi.ui.jobs.PricingInfo
import com.africapoa.hubi.ui.jobs.TimelineColors

/**
 * Displays cost breakdown with service items, platform fee, and payment status.
 */
@Composable
fun CostBreakdown(
    pricing: PricingInfo,
    role: JobRole,
    showPaymentBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Muhtasari wa malipo",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Service total
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Huduma",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "TSh ${"%,d".format(pricing.serviceTotal)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Platform fee
            if (pricing.platformFee > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ada ya jukwaa",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TSh ${"%,d".format(pricing.platformFee)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                        if (showPaymentBadge) {
                            Surface(
                                color = if (pricing.isPaid) TimelineColors.green.copy(alpha = 0.1f)
                                else TimelineColors.orange.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (pricing.isPaid) "Imelipwa" else "Inasubiri",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pricing.isPaid) TimelineColors.green else TimelineColors.orange,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Total
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Jumla",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "TSh ${"%,d".format(pricing.grandTotal)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Provider-specific note about platform fee
            if (role is JobRole.Provider && !pricing.isPaid) {
                Text(
                    text = "* Ada ya jukwaa italipwa baada ya kazi kukamilika",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
    }
}
