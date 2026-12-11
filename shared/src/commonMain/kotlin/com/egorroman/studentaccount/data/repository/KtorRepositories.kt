package com.egorroman.studentaccount.data.repository

import com.egorroman.studentaccount.data.remote.ApiRequests
import com.egorroman.studentaccount.data.remote.apiJson
import com.egorroman.studentaccount.data.remote.dto.*
import com.egorroman.studentaccount.data.remote.toDomain
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.repository.*
import io.ktor.client.call.body
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent

private inline fun <reified T> jsonBody(value: T) =
    TextContent(apiJson.encodeToString(value), ContentType.Application.Json)

class KtorAuthRepository(private val api: ApiRequests) : AuthRepository {
    override suspend fun login(identifier: String, password: String) =
        api.request(HttpMethod.Post, listOf("auth", "login"), authenticated = false,
            body = jsonBody(LoginInputDto(identifier, password))) { it.body<SessionDto>().toDomain() }

    override suspend fun refresh(refreshToken: String) =
        api.request(HttpMethod.Post, listOf("auth", "refresh"), authenticated = false,
            body = jsonBody(RefreshInputDto(refreshToken))) { it.body<SessionDto>().toDomain() }

    override suspend fun logout(refreshToken: String) =
        api.request(HttpMethod.Post, listOf("auth", "logout"), body = jsonBody(RefreshInputDto(refreshToken))) { Unit }
}

class KtorProfileRepository(private val api: ApiRequests) : ProfileRepository {
    override suspend fun get() =
        api.request(HttpMethod.Get, listOf("me")) { it.body<ProfileDto>().toDomain() }
}

class KtorAcademicRepository(private val api: ApiRequests) : AcademicRepository {
    override suspend fun terms() =
        api.request(HttpMethod.Get, listOf("terms")) { it.body<List<TermDto>>().map(TermDto::toDomain) }

    override suspend fun courses(termId: String) =
        api.request(HttpMethod.Get, listOf("me", "courses"), mapOf("termId" to termId)) {
            it.body<List<CourseDto>>().map(CourseDto::toDomain)
        }

    override suspend fun lessons(range: DateRange) =
        api.request(HttpMethod.Get, listOf("me", "lessons"), mapOf("from" to range.from.toString(), "to" to range.to.toString())) {
            it.body<List<LessonDto>>().map(LessonDto::toDomain)
        }
}

class KtorAttendanceRepository(private val api: ApiRequests) : AttendanceRepository {
    override suspend fun checkIn(lessonId: String) =
        api.request(HttpMethod.Put, listOf("lessons", lessonId, "attendance", "me")) { it.body<AttendanceDto>().toDomain() }

    override suspend fun list(lessonId: String) =
        api.request(HttpMethod.Get, listOf("lessons", lessonId, "attendance")) { it.body<List<AttendanceDto>>().map(AttendanceDto::toDomain) }

    override suspend fun update(lessonId: String, studentId: String, status: AttendanceStatus) =
        api.request(HttpMethod.Put, listOf("lessons", lessonId, "attendance", studentId),
            body = jsonBody(AttendanceUpdateDto(AttendanceStatusDto.valueOf(status.name)))) {
            it.body<AttendanceDto>().toDomain()
        }
}

class KtorGradesRepository(private val api: ApiRequests) : GradesRepository {
    override suspend fun students(courseId: String) =
        api.request(HttpMethod.Get, listOf("courses", courseId, "students")) { it.body<List<RefDto>>().map(RefDto::toDomain) }

    override suspend fun list(courseId: String) =
        api.request(HttpMethod.Get, listOf("courses", courseId, "grades")) { it.body<List<GradeDto>>().map(GradeDto::toDomain) }

    override suspend fun create(courseId: String, input: GradeInput) =
        api.request(HttpMethod.Post, listOf("courses", courseId, "grades"), body = jsonBody(input.dto())) { it.body<GradeDto>().toDomain() }

    override suspend fun update(courseId: String, gradeId: String, input: GradeInput) =
        api.request(HttpMethod.Put, listOf("courses", courseId, "grades", gradeId), body = jsonBody(input.dto())) { it.body<GradeDto>().toDomain() }

    override suspend fun diary(termId: String) =
        api.request(HttpMethod.Get, listOf("me", "diary"), mapOf("termId" to termId)) { it.body<DiaryDto>().toDomain() }

    private fun GradeInput.dto() = GradeInputDto(studentId, title, value, date.toString())
}
