package com.egorroman.studentaccount.data.remote

import com.egorroman.studentaccount.data.remote.dto.ErrorDto
import com.egorroman.studentaccount.data.remote.dto.RefreshInputDto
import com.egorroman.studentaccount.data.remote.dto.SessionDto
import com.egorroman.studentaccount.domain.model.Session
import io.ktor.http.content.TextContent
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
import kotlinx.io.IOException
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
            val session = if (authenticated) {
                sessions.read() ?: return AppResult.Failure(AppError.Unauthenticated)
            } else null

            suspend fun send(token: String?) = client.request {
                this.method = method
                url {
                    appendPathSegments(path, encodeSlash = true)
                    query.forEach { (key, value) -> parameters.append(key, value) }
                }
                if (token != null) bearerAuth(token)
                if (body != null) setBody(body)
            }
            val first = send(session?.accessToken)
            val response = if (session != null && method == HttpMethod.Get && first.status == HttpStatusCode.Unauthorized) {
                val refreshed = when (val result = refresh(session)) {
                    is AppResult.Failure -> return result
                    is AppResult.Success -> result.value
                }
                send(refreshed.accessToken)
            } else first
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
        } catch (_: io.ktor.client.call.NoTransformationFoundException) {
            AppResult.Failure(AppError.InvalidResponse)
        } catch (_: IllegalArgumentException) {
            AppResult.Failure(AppError.InvalidResponse)
        }
    }

    private val refreshLock = Mutex()
    private var lastRotation: Pair<Session, Session>? = null

    private suspend fun refresh(expired: Session): AppResult<Session> = refreshLock.withLock {
        val current = sessions.read() ?: return@withLock AppResult.Failure(AppError.Unauthenticated)
        if (current != expired) {
            val rotated = lastRotation
            return@withLock if (rotated?.first == expired && rotated.second == current) AppResult.Success(current)
            else AppResult.Failure(AppError.Unauthenticated)
        }
        val payload = TextContent(apiJson.encodeToString(RefreshInputDto(expired.refreshToken)), ContentType.Application.Json)
        val result = request(HttpMethod.Post, listOf("auth", "refresh"), authenticated = false, body = payload) {
            it.body<SessionDto>().toDomain()
        }
        return@withLock when (result) {
            is AppResult.Success -> {
                if (!sessions.compareAndReplace(expired, result.value)) AppResult.Failure(AppError.Unauthenticated)
                else {
                    lastRotation = expired to result.value
                    result
                }
            }
            is AppResult.Failure -> {
                if (result.error == AppError.Unauthenticated) sessions.compareAndReplace(expired, null)
                result
            }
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
