package com.egorroman.studentaccount

import com.egorroman.studentaccount.data.remote.ApiRequests
import com.egorroman.studentaccount.data.remote.createApiClient
import com.egorroman.studentaccount.domain.model.Session
import com.egorroman.studentaccount.domain.repository.SessionStore
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.domain.result.AppResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ApiRequestsTest {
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
        }
        createApiClient(engine, "https://example.test/api/v1/").use { client ->
            val api = ApiRequests(client, session)
            assertEquals(
                AppResult.Failure(AppError.CheckInClosed),
                api.request(HttpMethod.Put, listOf("lessons", "abc", "attendance", "me")) { Unit },
            )
        }
    }
}
