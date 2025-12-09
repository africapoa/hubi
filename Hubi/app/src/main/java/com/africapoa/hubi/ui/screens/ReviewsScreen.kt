package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.reviews.ReviewsRepository
import com.africapoa.hubi.data.reviews.UserReviewDto
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.ui.components.RefreshableStateContainer
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewsScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { ReviewsRepository(context) }
    val scope = rememberCoroutineScope()

    var reviews by remember { mutableStateOf<List<UserReviewDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val loadReviews: suspend () -> Unit = {
        errorMessage = null
        repository.getMyReviews()
            .onSuccess { reviews = it }
            .onFailure { errorMessage = it.message ?: "Kosa limetokea" }
        isLoading = false
        isRefreshing = false
    }

    LaunchedEffect(Unit) {
        loadReviews()
    }

    val averageRating = if (reviews.isNotEmpty()) reviews.map { it.rating }.average() else 0.0

    HubiScaffold(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(24.dp))
                Text("Tathmini Zangu")
            }
        },
        onBack = onBack,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { paddingValues ->
        RefreshableStateContainer(
            isLoading = isLoading,
            isRefreshing = isRefreshing,
            error = errorMessage,
            items = reviews,
            onRefresh = { scope.launch { isRefreshing = true; loadReviews() } },
            onRetry = { scope.launch { isLoading = true; loadReviews() } },
            emptyIcon = Icons.Default.RateReview,
            emptyTitle = "Hakuna Tathmini",
            emptyMessage = "Tathmini ulizotoa zitaonekana hapa",
            modifier = Modifier.padding(paddingValues)
        ) { reviewList ->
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
                        Row(
                            modifier = Modifier.padding(20.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Wastani wa Tathmini", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(32.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        String.format("%.1f", averageRating),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            VerticalDivider(modifier = Modifier.height(60.dp), color = Color.White.copy(alpha = 0.3f))

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Jumla", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "${reviewList.size}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text("tathmini", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                    }
                }

                // Review items
                items(reviewList) { review ->
                    ReviewCard(review)
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(review: UserReviewDto) {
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
                    Text(review.providerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(review.category, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF2196F3))
                }

                // Star rating
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        review.rating.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFC107)
                    )
                }
            }

            review.service?.let { service ->
                Spacer(Modifier.height(8.dp))
                Text(service, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }

            review.comment?.let { comment ->
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text(comment, style = MaterialTheme.typography.bodyMedium)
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
                    Text(review.reviewDate, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }

                // Star display
                Row {
                    repeat(5) { index ->
                        Icon(
                            if (index < review.rating) Icons.Default.Star else Icons.Default.StarBorder,
                            null,
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
