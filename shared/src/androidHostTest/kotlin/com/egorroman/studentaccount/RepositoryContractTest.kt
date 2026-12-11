package com.egorroman.studentaccount

import com.egorroman.studentaccount.data.remote.ApiRequests
import com.egorroman.studentaccount.data.remote.createApiClient
import com.egorroman.studentaccount.data.repository.*
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.repository.SessionStore
import com.egorroman.studentaccount.domain.result.AppResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class RepositoryContractTest {
    private data class Exchange(
        val method: HttpMethod,
        val path: String,
        val response: String,
        val query: Map<String, String> = emptyMap(),
        val request: String? = null,
        val bearer: Boolean = true,
        val status: HttpStatusCode = HttpStatusCode.OK,
    )

    @Test
    fun allMobileOperationsUseTheDocumentedHttpContract() = runTest {
        val session = """{"accessToken":"access","refreshToken":"refresh","expiresAt":"2026-12-13T00:00:00Z"}"""
        val term = """{"id":"term","name":"Семестр","start":"2026-09-01","end":"2027-01-31"}"""
        val course = """{"id":"course","subject":{"id":"subject","name":"Математика"},"group":{"id":"group","name":"Группа"},"teacher":{"id":"staff","name":"Преподаватель"},"termId":"term"}"""
        val student = """{"id":"student","name":"Иван Петров"}"""
        val attendance = """{"person":$student,"status":"present","updatedAt":null}"""
        val lesson = """{"id":"lesson","course":$course,"startsAt":"2026-12-11T09:00:00+03:00","endsAt":"2026-12-11T10:00:00+03:00","place":"318","canCheckIn":true,"myAttendance":null}"""
        val gradeInput = """{"studentId":"student","title":"Контрольная","value":"5","date":"2026-12-11"}"""
        val grade = """{"id":"grade","courseId":"course","data":$gradeInput}"""
        val exchanges = ArrayDeque(listOf(
            Exchange(HttpMethod.Post, "/auth/login", session, request = """{"identifier":"user","password":"pw"}""", bearer = false),
            Exchange(HttpMethod.Post, "/auth/refresh", session, request = """{"refreshToken":"refresh"}""", bearer = false),
            Exchange(HttpMethod.Post, "/auth/logout", "", request = """{"refreshToken":"refresh"}""", status = HttpStatusCode.NoContent),
            Exchange(HttpMethod.Get, "/me", """{"id":"student","fullName":"Иван Петров","role":"student","group":{"id":"group","name":"Группа"},"year":2}"""),
            Exchange(HttpMethod.Get, "/terms", "[$term]"),
            Exchange(HttpMethod.Get, "/me/courses", "[$course]", mapOf("termId" to "term")),
            Exchange(HttpMethod.Get, "/me/lessons", "[$lesson]", mapOf("from" to "2026-12-11", "to" to "2026-12-11")),
            Exchange(HttpMethod.Put, "/lessons/lesson/attendance/me", attendance),
            Exchange(HttpMethod.Get, "/lessons/lesson/attendance", "[$attendance]"),
            Exchange(HttpMethod.Put, "/lessons/lesson/attendance/student", attendance, request = """{"status":"present"}"""),
            Exchange(HttpMethod.Get, "/courses/course/students", "[$student]"),
            Exchange(HttpMethod.Get, "/courses/course/grades", "[$grade]"),
            Exchange(HttpMethod.Post, "/courses/course/grades", grade, request = gradeInput, status = HttpStatusCode.Created),
            Exchange(HttpMethod.Put, "/courses/course/grades/grade", grade, request = gradeInput),
            Exchange(HttpMethod.Get, "/me/diary", """{"term":$term,"courses":[$course],"current":[$grade]}""", mapOf("termId" to "term")),
        ))

        val engine = MockEngine { request ->
            val expected = exchanges.removeFirst()
            assertEquals(expected.method, request.method)
            assertEquals("/api/v1${expected.path}", request.url.encodedPath)
            assertEquals(expected.query, request.url.parameters.entries().associate { it.key to it.value.single() })
            assertEquals(if (expected.bearer) "Bearer access" else null, request.headers[HttpHeaders.Authorization])
            val body = request.body.toByteArray().decodeToString()
            if (expected.request == null) assertTrue(body.isEmpty())
            else {
                assertEquals(Json.parseToJsonElement(expected.request), Json.parseToJsonElement(body))
                assertEquals(ContentType.Application.Json, request.body.contentType)
            }
            respond(expected.response, expected.status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val store = object : SessionStore {
            override suspend fun read() = Session("access", "refresh", Instant.parse("2026-12-13T00:00:00Z"))
            override suspend fun replace(session: Session?) = Unit
            override suspend fun compareAndReplace(expected: Session, replacement: Session?) = false
        }
        createApiClient(engine, "https://example.test/api/v1/").use { client ->
            val api = ApiRequests(client, store)
            val date = LocalDate(2026, 12, 11)
            val input = GradeInput("student", "Контрольная", "5", date)
            val auth = KtorAuthRepository(api)
            val academic = KtorAcademicRepository(api)
            val records = KtorAttendanceRepository(api)
            val grades = KtorGradesRepository(api)
            assertIs<AppResult.Success<*>>(auth.login("user", "pw"))
            assertIs<AppResult.Success<*>>(auth.refresh("refresh"))
            assertEquals(AppResult.Success(Unit), auth.logout("refresh"))
            assertEquals(Role.Student, assertIs<AppResult.Success<Profile>>(KtorProfileRepository(api).get()).value.role)
            assertIs<AppResult.Success<*>>(academic.terms())
            assertIs<AppResult.Success<*>>(academic.courses("term"))
            assertIs<AppResult.Success<*>>(academic.lessons(DateRange(date, date)))
            assertIs<AppResult.Success<*>>(records.checkIn("lesson"))
            assertIs<AppResult.Success<*>>(records.list("lesson"))
            assertIs<AppResult.Success<*>>(records.update("lesson", "student", AttendanceStatus.Present))
            assertIs<AppResult.Success<*>>(grades.students("course"))
            assertIs<AppResult.Success<*>>(grades.list("course"))
            assertEquals("grade", assertIs<AppResult.Success<Grade>>(grades.create("course", input)).value.id)
            assertIs<AppResult.Success<*>>(grades.update("course", "grade", input))
            assertIs<AppResult.Success<*>>(grades.diary("term"))
            assertTrue(exchanges.isEmpty())
        }
    }
}
