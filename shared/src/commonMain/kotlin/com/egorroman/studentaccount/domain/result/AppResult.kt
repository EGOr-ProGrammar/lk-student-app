package com.egorroman.studentaccount.domain.result

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
    data object Offline : AppError
    data object Timeout : AppError
    data object Unauthenticated : AppError
    data object Forbidden : AppError
    data object WebPortalRequired : AppError
    data object NotFound : AppError
    data object CheckInClosed : AppError
    data object Conflict : AppError
    data object InvalidResponse : AppError
    data class Validation(val fields: Map<String, String>) : AppError
    data class Server(val status: Int) : AppError
}
