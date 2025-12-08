package com.africapoa.hubi.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.theme.Blue500

/**
 * Unified Loading/Error/Empty state container.
 * Reduces ~40 lines of boilerplate per screen.
 */
@Composable
fun <T> StateContainer(
    isLoading: Boolean,
    error: String?,
    data: T?,
    isEmpty: (T) -> Boolean = { it == null || (it is Collection<*> && it.isEmpty()) },
    onRetry: (() -> Unit)? = null,
    loadingMessage: String? = null,
    emptyIcon: ImageVector = Icons.Default.Info,
    emptyTitle: String = "Hakuna data",
    emptyMessage: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            isLoading -> LoadingState(message = loadingMessage)
            error != null -> ErrorState(
                message = error,
                onRetry = onRetry
            )
            data == null || isEmpty(data) -> EmptyState(
                icon = emptyIcon,
                title = emptyTitle,
                message = emptyMessage
            )
            else -> content(data)
        }
    }
}

/**
 * Simpler overload when data is just a list
 */
@Composable
fun <T> StateContainer(
    isLoading: Boolean,
    error: String?,
    items: List<T>,
    onRetry: (() -> Unit)? = null,
    loadingMessage: String? = null,
    emptyIcon: ImageVector = Icons.Default.Info,
    emptyTitle: String = "Hakuna data",
    emptyMessage: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable (List<T>) -> Unit
) {
    StateContainer(
        isLoading = isLoading,
        error = error,
        data = items,
        isEmpty = { it.isEmpty() },
        onRetry = onRetry,
        loadingMessage = loadingMessage,
        emptyIcon = emptyIcon,
        emptyTitle = emptyTitle,
        emptyMessage = emptyMessage,
        modifier = modifier,
        content = content
    )
}

@Composable
private fun LoadingState(message: String? = null) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Blue500)
            if (message != null) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: (() -> Unit)? = null
) {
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
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = Color(0xFFE53935)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Kosa limetokea",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = Blue500)
                ) {
                    Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Jaribu Tena")
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String? = null
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = Color.Gray
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.Gray,
                fontWeight = FontWeight.Bold
            )
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * StateContainer with pull-to-refresh capability.
 * Combines PullToRefreshBox + StateContainer for screens that need both.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> RefreshableStateContainer(
    isLoading: Boolean,
    isRefreshing: Boolean,
    error: String?,
    items: List<T>,
    onRefresh: () -> Unit,
    onRetry: (() -> Unit)? = null,
    loadingMessage: String? = null,
    emptyIcon: ImageVector = Icons.Default.Info,
    emptyTitle: String = "Hakuna data",
    emptyMessage: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable (List<T>) -> Unit
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        StateContainer(
            isLoading = isLoading,
            error = error,
            items = items,
            onRetry = onRetry ?: onRefresh,
            loadingMessage = loadingMessage,
            emptyIcon = emptyIcon,
            emptyTitle = emptyTitle,
            emptyMessage = emptyMessage,
            content = content
        )
    }
}
