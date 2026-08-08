package com.garudkavach.core.common.result

/**
 * Generic wrapper for repository/use-case results so ViewModels never deal with raw
 * exceptions or Retrofit's [retrofit2.HttpException] directly.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: AppError) : AppResult<Nothing>
    data object Loading : AppResult<Nothing>
}

sealed interface AppError {
    /** HTTP 401 after a refresh attempt also failed — caller should force logout. */
    data object SessionExpired : AppError

    /** HTTP 403 — authenticated, but the current role isn't allowed to do this. */
    data object Forbidden : AppError

    data class Http(val code: Int, val message: String?) : AppError
    data class Network(val cause: Throwable) : AppError
    data class Unknown(val cause: Throwable) : AppError
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
    is AppResult.Loading -> this
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(data)
    return this
}

inline fun <T> AppResult<T>.onError(action: (AppError) -> Unit): AppResult<T> {
    if (this is AppResult.Error) action(error)
    return this
}

/** Centralized so every ViewModel shows consistent copy for the same failure class. */
fun AppError.toUserMessage(): String = when (this) {
    AppError.SessionExpired -> "Your session has expired. Please log in again."
    AppError.Forbidden -> "You don't have permission to do that."
    is AppError.Http -> message?.takeIf { it.isNotBlank() } ?: "Something went wrong (HTTP $code). Please try again."
    is AppError.Network -> "Can't reach the server. Check your connection and try again."
    is AppError.Unknown -> "Something went wrong. Please try again."
}
