package com.digitaldiscipline.coach.core.common

import kotlinx.coroutines.CancellationException

/**
 * Typed result wrapper used across repository and use-case boundaries.
 */
sealed interface AppResult<out T> {
    data class Success<out T>(val data: T) : AppResult<T>
    data class Error(
        val message: String,
        val cause: Throwable? = null,
    ) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
}

fun <T> AppResult<T>.getOrNull(): T? = when (this) {
    is AppResult.Success -> data
    is AppResult.Error -> null
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) {
        action(data)
    }
    return this
}

inline fun <T> AppResult<T>.onError(action: (AppResult.Error) -> Unit): AppResult<T> {
    if (this is AppResult.Error) {
        action(this)
    }
    return this
}

/**
 * Executes [block] and converts non-cancellation exceptions into [AppResult.Error],
 * preserving Kotlin structured concurrency by always rethrowing [CancellationException].
 */
inline fun <T> runCatchingResult(
    fallbackMessage: String = "Unexpected error occurred",
    block: () -> T,
): AppResult<T> = try {
    AppResult.Success(block())
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (throwable: Throwable) {
    AppResult.Error(
        message = throwable.message ?: fallbackMessage,
        cause = throwable,
    )
}
