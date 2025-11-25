package com.africapoa.hubi.ui.screens

/**
 * Represents the loading state of data fetching operations
 */
sealed class LoadingState<out T> {
    /**
     * Initial loading state
     */
    object Loading : LoadingState<Nothing>()

    /**
     * Successfully loaded data
     */
    data class Success<T>(val data: T) : LoadingState<T>()

    /**
     * Error occurred during loading
     */
    data class Error(
        val message: String,
        val errorType: ErrorType = ErrorType.UNKNOWN
    ) : LoadingState<Nothing>()

    /**
     * Types of errors that can occur
     */
    enum class ErrorType {
        NETWORK,        // No internet connection
        SERVER,         // Server error (5xx)
        TIMEOUT,        // Request timeout
        NOT_FOUND,      // 404
        UNAUTHORIZED,   // 401/403
        UNKNOWN         // Other errors
    }
}

/**
 * Extension to check if state is loading
 */
fun <T> LoadingState<T>.isLoading(): Boolean = this is LoadingState.Loading

/**
 * Extension to check if state is success
 */
fun <T> LoadingState<T>.isSuccess(): Boolean = this is LoadingState.Success

/**
 * Extension to check if state is error
 */
fun <T> LoadingState<T>.isError(): Boolean = this is LoadingState.Error

/**
 * Extension to get data if success, null otherwise
 */
fun <T> LoadingState<T>.dataOrNull(): T? = when (this) {
    is LoadingState.Success -> data
    else -> null
}
