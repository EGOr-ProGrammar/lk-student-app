package com.egorroman.studentaccount.data.remote

import com.egorroman.studentaccount.data.remote.dto.ErrorDto
import com.egorroman.studentaccount.domain.result.AppError
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

val apiJson = Json { ignoreUnknownKeys = true }

private const val localDeviceApi = "http://127.0.0.1:18004/api/v1/"

fun isSupportedApiUrl(baseUrl: String, allowLocalDeviceApi: Boolean = false): Boolean =
    (baseUrl.startsWith("https://") && baseUrl.endsWith("/api/v1/")) ||
        (allowLocalDeviceApi && baseUrl == localDeviceApi)

fun createApiClient(engine: HttpClientEngine, baseUrl: String, allowLocalDeviceApi: Boolean = false): HttpClient {
    require(isSupportedApiUrl(baseUrl, allowLocalDeviceApi))
    return HttpClient(engine) {
        expectSuccess = false
        defaultRequest { url(baseUrl) }
        install(ContentNegotiation) { json(apiJson) }
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 10_000
        }
    }
}

fun mapApiError(status: Int, error: ErrorDto?): AppError = when (status) {
    401 -> AppError.Unauthenticated
    403 -> AppError.Forbidden
    404 -> AppError.NotFound
    409 -> if (error?.code == "CHECK_IN_CLOSED") AppError.CheckInClosed else AppError.Conflict
    422 -> AppError.Validation(error?.fieldErrors.orEmpty())
    else -> AppError.Server(status)
}
