package com.egorroman.studentaccount.data.remote

import com.egorroman.studentaccount.data.remote.dto.ErrorDto
import com.egorroman.studentaccount.domain.repository.SessionStore
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.domain.result.AppResult
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.*
import io.ktor.client.statement.HttpResponse
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.errors.IOException
import kotlinx.serialization.SerializationException

class ApiRequests(
    private val client: HttpClient,
    private val sessions: SessionStore,
) {
    suspend fun <T> request(
        method: HttpMethod,
        path: List<String>,
        query: Map<String, String> = emptyMap(),
        authenticated: Boolean = true,
        body: OutgoingContent? = null,
        decode: suspend (HttpResponse) -> T,
    ): AppResult<T> {
        require(path.isNotEmpty() && path.none { it.isBlank() || it == "." || it == ".." })
        return try {
            val token = if (authenticated) {
                sessions.read()?.accessToken ?: return AppResult.Failure(AppError.Unauthenticated)
            } else null

            val response = client.request {
                this.method = method
                url {
                    appendPathSegments(path, encodeSlash = true)
                    query.forEach { (key, value) -> parameters.append(key, value) }
                }
                if (token != null) bearerAuth(token)
                if (body != null) setBody(body)
            }
            if (response.status.isSuccess()) AppResult.Success(decode(response))
            else AppResult.Failure(mapApiError(response.status.value, response.apiError()))
        } catch (_: HttpRequestTimeoutException) {
            AppResult.Failure(AppError.Timeout)
        } catch (_: IOException) {
            AppResult.Failure(AppError.Offline)
        } catch (_: SerializationException) {
            AppResult.Failure(AppError.InvalidResponse)
        } catch (_: io.ktor.serialization.JsonConvertException) {
            AppResult.Failure(AppError.InvalidResponse)
        } catch (_: IllegalArgumentException) {
            AppResult.Failure(AppError.InvalidResponse)
        }
    }

    private suspend fun HttpResponse.apiError(): ErrorDto? =
        try {
            body<ErrorDto>()
        } catch (_: SerializationException) {
            null
        } catch (_: io.ktor.serialization.JsonConvertException) {
            null
        } catch (_: io.ktor.client.call.NoTransformationFoundException) {
            null
        }
}
