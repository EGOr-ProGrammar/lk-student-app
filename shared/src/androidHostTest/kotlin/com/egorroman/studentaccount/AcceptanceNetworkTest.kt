package com.egorroman.studentaccount

import com.egorroman.studentaccount.data.remote.ApiRequests
import com.egorroman.studentaccount.data.remote.createApiClient
import com.egorroman.studentaccount.domain.model.Session
import com.egorroman.studentaccount.domain.repository.SessionStore
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.domain.result.AppResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class AcceptanceNetworkTest {
    @Test
    fun revokedRefreshClearsSessionWithoutRetryingTheRead() = runTest {
        val store = MemorySession()
        val calls = mutableListOf<String>()
        val engine = MockEngine { request ->
            calls += request.url.encodedPath
            respond("", HttpStatusCode.Unauthorized)
        }
        createApiClient(engine, "https://example.test/api/v1/").use { client ->
            val api = ApiRequests(client, store)
            assertEquals(AppResult.Failure(AppError.Unauthenticated),
                api.request(HttpMethod.Get, listOf("me")) { Unit })
            assertNull(store.read())
            assertEquals(listOf("/api/v1/me", "/api/v1/auth/refresh"), calls)
        }
    }

    @Test
    fun gradePostTimeoutNeverResendsTheMutation() = runTest {
        var attempts = 0
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            attempts++
            throw HttpRequestTimeoutException(request)
        }
        createApiClient(engine, "https://example.test/api/v1/").use { client ->
            val api = ApiRequests(client, MemorySession())
            assertEquals(AppResult.Failure(AppError.Timeout),
                api.request(HttpMethod.Post, listOf("courses", "course", "grades")) { Unit })
            assertEquals(1, attempts)
        }
    }

    @Test
    fun distinguishesForbiddenMissingAndConflictingResources() = runTest {
        val cases = listOf(
            HttpStatusCode.Forbidden to AppError.Forbidden,
            HttpStatusCode.NotFound to AppError.NotFound,
            HttpStatusCode.Conflict to AppError.Conflict,
        )
        for ((status, error) in cases) {
            val engine = MockEngine {
                respond(
                    """{"code":"REJECTED","message":"Rejected","fieldErrors":{}}""",
                    status,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            createApiClient(engine, "https://example.test/api/v1/").use { client ->
                val api = ApiRequests(client, MemorySession())
                assertEquals(AppResult.Failure(error),
                    api.request(HttpMethod.Get, listOf("courses", "course", "grades")) { Unit })
            }
        }
    }

    private class MemorySession : SessionStore {
        private var value: Session? = Session("expired", "revoked", Instant.parse("2026-12-11T00:00:00Z"))
        override suspend fun read() = value
        override suspend fun replace(session: Session?) { value = session }
        override suspend fun compareAndReplace(expected: Session, replacement: Session?): Boolean {
            if (value != expected) return false
            value = replacement
            return true
        }
    }
}
