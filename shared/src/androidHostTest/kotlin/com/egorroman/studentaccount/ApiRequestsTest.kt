package com.egorroman.studentaccount

import com.egorroman.studentaccount.data.remote.isSupportedApiUrl
import com.egorroman.studentaccount.data.remote.ApiRequests
import com.egorroman.studentaccount.data.remote.createApiClient
import com.egorroman.studentaccount.domain.model.Session
import com.egorroman.studentaccount.domain.repository.SessionStore
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.domain.result.AppResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ApiRequestsTest {
    @Test
    fun onlyExplicitDebugLoopbackCanUseHttp() {
        val loopback = "http://127.0.0.1:18004/api/v1/"
        assertEquals(false, isSupportedApiUrl(loopback))
        assertEquals(true, isSupportedApiUrl(loopback, allowLocalDeviceApi = true))
        assertEquals(false, isSupportedApiUrl("http://example.test/api/v1/", allowLocalDeviceApi = true))
        assertEquals(true, isSupportedApiUrl("https://example.test/api/v1/"))
    }

    @Test
    fun sendsBearerAndMapsClosedCheckIn() = runTest {
        val engine = MockEngine { request ->
            assertEquals("https://example.test/api/v1/lessons/abc/attendance/me", request.url.toString())
            assertEquals("Bearer sample-token", request.headers[HttpHeaders.Authorization])
            assertEquals(HttpMethod.Put, request.method)
            respond(
                """{"code":"CHECK_IN_CLOSED","message":"Закрыто","fieldErrors":{}}""",
                HttpStatusCode.Conflict,
                headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val session = object : SessionStore {
            override suspend fun read() =
                Session("sample-token", "sample-refresh", Instant.parse("2026-12-12T00:00:00Z"))
            override suspend fun replace(session: Session?) = Unit
            override suspend fun compareAndReplace(expected: Session, replacement: Session?) = false
        }
        createApiClient(engine, "https://example.test/api/v1/").use { client ->
            val api = ApiRequests(client, session)
            assertEquals(
                AppResult.Failure(AppError.CheckInClosed),
                api.request(HttpMethod.Put, listOf("lessons", "abc", "attendance", "me")) { Unit },
            )
        }
    }

    @Test
    fun concurrentReadsReuseOneRefresh() = runTest {
        val refreshes = AtomicInteger()
        val expired = Session("old", "refresh-old", Instant.parse("2026-12-12T00:00:00Z"))
        val sessions = object : SessionStore {
            private var current: Session? = expired
            override suspend fun read() = current
            override suspend fun replace(session: Session?) { current = session }
            override suspend fun compareAndReplace(expected: Session, replacement: Session?): Boolean {
                if (current != expected) return false
                current = replacement
                return true
            }
        }
        val engine = MockEngine { request ->
            when {
                request.url.encodedPath.endsWith("/auth/refresh") -> {
                    assertEquals(null, request.headers[HttpHeaders.Authorization])
                    refreshes.incrementAndGet()
                    respond(
                        """{"accessToken":"new","refreshToken":"refresh-new","expiresAt":"2026-12-13T00:00:00Z"}""",
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
                request.headers[HttpHeaders.Authorization] == "Bearer new" -> respond("ok")
                else -> respond("", HttpStatusCode.Unauthorized)
            }
        }
        createApiClient(engine, "https://example.test/api/v1/").use { client ->
            val api = ApiRequests(client, sessions)
            val one = async { api.request(HttpMethod.Get, listOf("me")) { Unit } }
            val two = async { api.request(HttpMethod.Get, listOf("terms")) { Unit } }
            assertEquals(AppResult.Success(Unit), one.await())
            assertEquals(AppResult.Success(Unit), two.await())
            assertEquals(1, refreshes.get())
        }
    }
}
