package com.natormail.app.core.model

sealed interface AppError {
    val message: String

    data object Offline : AppError {
        override val message: String = "No active network connection"
    }

    data class MessageNotFound(
        override val message: String,
        val statusCode: Int = 404,
    ) : AppError

    data class RateLimited(
        override val message: String,
        val statusCode: Int = 429,
    ) : AppError

    data class ChallengeOrNonJson(
        override val message: String,
        val statusCode: Int? = null,
        val snippet: String = "",
    ) : AppError

    data class ApiError(
        override val message: String,
        val statusCode: Int? = null,
    ) : AppError

    data class NetworkError(
        override val message: String,
    ) : AppError
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}

fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.data
