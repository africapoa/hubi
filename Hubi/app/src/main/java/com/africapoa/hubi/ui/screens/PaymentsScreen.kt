package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.*

data class PaymentTransaction(
    val id: String,
    val providerName: String,
    val serviceName: String,
    val amount: Double,
    val date: String,
    val paymentMethod: String,
    val status: PaymentStatus
)

enum class PaymentStatus {
    COMPLETED,
    PENDING,
    FAILED,
    REFUNDED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(
    onBack: () -> Unit = {},
    onTransactionClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Sample data - replace with real data from repository
    val payments = remember {
        listOf(
            PaymentTransaction(
                id = "TXN001",
                providerName = "Mama Neema",
                serviceName = "Kupika chakula",
                amount = 25000.0,
                date = "2025-11-10",
                paymentMethod = "M-Pesa",
                status = PaymentStatus.COMPLETED
            ),
            PaymentTransaction(
                id = "TXN002",
                providerName = "John Cleaning Services",
                serviceName = "Usafi wa nyumba",
                amount = 15000.0,
                date = "2025-11-08",
                paymentMethod = "M-Pesa",
                status = PaymentStatus.COMPLETED
            ),
            PaymentTransaction(
                id = "TXN003",
                providerName = "Fundi Juma",
                serviceName = "Ukarabati wa dirisha",
                amount = 35000.0,
                date = "2025-11-05",
                paymentMethod = "Tigopesa",
                status = PaymentStatus.PENDING
            ),
            PaymentTransaction(
                id = "TXN004",
                providerName = "Beauty by Grace",
                serviceName = "Kutengeneza nywele",
                amount = 30000.0,
                date = "2025-11-03",
                paymentMethod = "M-Pesa",
                status = PaymentStatus.COMPLETED
            ),
            PaymentTransaction(
                id = "TXN005",
                providerName = "Tech Solutions TZ",
                serviceName = "Kutengeneza kompyuta",
                amount = 50000.0,
                date = "2025-11-01",
                paymentMethod = "Airtel Money",
                status = PaymentStatus.REFUNDED
            )
        )
    }

    val totalSpent = payments.filter { it.status == PaymentStatus.COMPLETED }
        .sumOf { it.amount }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Historia ya Malipo") },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF2196F3)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            text = "Jumla ya Matumizi",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = formatCurrency(totalSpent),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${payments.filter { it.status == PaymentStatus.COMPLETED }.size} malipo yamekamilika",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // Section Header
            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Miamala ya Hivi Karibuni",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
            }

            // Payment List
            items(payments) { payment ->
                PaymentTransactionCard(
                    payment = payment,
                    onClick = { onTransactionClick(payment.id) }
                )
            }
        }
    }
}

@Composable
private fun PaymentTransactionCard(
    payment: PaymentTransaction,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = payment.providerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = payment.serviceName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }

                PaymentStatusBadge(status = payment.status)
            }

            Spacer(Modifier.height(12.dp))

            HorizontalDivider()

            Spacer(Modifier.height(12.dp))

            // Amount and details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = formatCurrency(payment.amount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2196F3)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Payment,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = payment.paymentMethod,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = payment.id,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = payment.date,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentStatusBadge(status: PaymentStatus) {
    val (color, text) = when (status) {
        PaymentStatus.COMPLETED -> Color(0xFF4CAF50) to "Imekamilika"
        PaymentStatus.PENDING -> Color(0xFFFFA726) to "Inasubiri"
        PaymentStatus.FAILED -> Color(0xFFE53935) to "Imeshindwa"
        PaymentStatus.REFUNDED -> Color(0xFF9C27B0) to "Imerudishwa"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatCurrency(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("sw", "TZ"))
    return formatter.format(amount).replace("TSh", "TSh ")
}
