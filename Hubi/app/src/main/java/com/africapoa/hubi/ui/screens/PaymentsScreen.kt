package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.payments.PaymentHistoryDto
import com.africapoa.hubi.data.payments.PaymentsRepository
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { PaymentsRepository(context) }
    val scope = rememberCoroutineScope()

    var payments by remember { mutableStateOf<List<PaymentHistoryDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val loadPayments: suspend () -> Unit = {
        errorMessage = null
        repository.getPaymentHistory()
            .onSuccess { payments = it }
            .onFailure { errorMessage = it.message ?: "Kosa limetokea" }
        isLoading = false
        isRefreshing = false
    }

    LaunchedEffect(Unit) {
        loadPayments()
    }

    val totalSpent = payments.filter { it.status == "completed" }.sumOf { it.amount }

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
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    loadPayments()
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF2196F3))
                    }
                }

                errorMessage != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                null,
                                modifier = Modifier.size(80.dp),
                                tint = Color(0xFFE53935)
                            )
                            Spacer(Modifier.height(16.dp))
                            Text("Kosa limetokea", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(errorMessage ?: "", textAlign = TextAlign.Center, color = Color.Gray)
                            Spacer(Modifier.height(24.dp))
                            Button(onClick = { scope.launch { isLoading = true; loadPayments() } }) {
                                Icon(Icons.Default.Refresh, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Jaribu Tena")
                            }
                        }
                    }
                }

                payments.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Receipt,
                                null,
                                modifier = Modifier.size(80.dp),
                                tint = Color.Gray
                            )
                            Spacer(Modifier.height(16.dp))
                            Text("Hakuna Malipo", style = MaterialTheme.typography.titleLarge, color = Color.Gray, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text("Historia ya malipo yako itaonekana hapa", style = MaterialTheme.typography.bodyMedium, color = Color.Gray, textAlign = TextAlign.Center)
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Summary card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF2196F3))
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text("Jumla ya Matumizi", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "TSh ${NumberFormat.getNumberInstance(Locale("sw", "TZ")).format(totalSpent)}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${payments.count { it.status == "completed" }} malipo yamekamilika",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        // Payment items
                        items(payments) { payment ->
                            PaymentCard(payment)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentCard(payment: PaymentHistoryDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(payment.providerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(payment.service, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when (payment.status.lowercase()) {
                        "completed" -> Color(0xFFE8F5E9)
                        "pending" -> Color(0xFFFFF3E0)
                        "failed" -> Color(0xFFFFEBEE)
                        else -> Color(0xFFE3F2FD)
                    }
                ) {
                    Text(
                        when (payment.status.lowercase()) {
                            "completed" -> "Imekamilika"
                            "pending" -> "Inasubiri"
                            "failed" -> "Imeshindwa"
                            "refunded" -> "Imerudishwa"
                            else -> payment.status
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = when (payment.status.lowercase()) {
                            "completed" -> Color(0xFF2E7D32)
                            "pending" -> Color(0xFFEF6C00)
                            "failed" -> Color(0xFFC62828)
                            else -> Color(0xFF1976D2)
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Kiasi", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "TSh ${NumberFormat.getNumberInstance(Locale("sw", "TZ")).format(payment.amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2196F3)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Njia ya Malipo", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    Spacer(Modifier.height(4.dp))
                    Text(payment.paymentMethod, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                    Spacer(Modifier.width(6.dp))
                    Text(payment.paymentDate, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }

                Text("ID: ${payment.transactionId.take(8)}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
        }
    }
}
