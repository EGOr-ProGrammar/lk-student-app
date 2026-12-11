package com.egorroman.studentaccount.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class RoleDto {
    @SerialName("student") Student,
    @SerialName("staff") Staff,
    @SerialName("admin") Admin,
}

@Serializable
enum class AttendanceStatusDto {
    @SerialName("unmarked") Unmarked,
    @SerialName("present") Present,
    @SerialName("absent") Absent,
}

@Serializable
data class RefDto(
    val id: String,
    val name: String,
)

@Serializable
class LoginInputDto(
    val identifier: String,
    val password: String,
)

@Serializable
class RefreshInputDto(
    val refreshToken: String,
)

@Serializable
class SessionDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: String,
)

@Serializable
data class ProfileDto(
    val id: String,
    val fullName: String,
    val role: RoleDto,
    val group: RefDto?,
    val year: Int?,
)

@Serializable
data class ErrorDto(
    val code: String,
    val message: String,
    val fieldErrors: Map<String, String>,
)

@Serializable
data class TermDto(
    val id: String,
    val name: String,
    val start: String,
    val end: String,
)

@Serializable
data class CourseInputDto(
    val subjectId: String,
    val groupId: String,
    val teacherId: String,
    val termId: String,
)

@Serializable
data class CourseDto(
    val id: String,
    val subject: RefDto,
    val group: RefDto,
    val teacher: RefDto,
    val termId: String,
)

@Serializable
data class LessonInputDto(
    val courseId: String,
    val startsAt: String,
    val endsAt: String,
    val place: String,
)

@Serializable
data class LessonDto(
    val id: String,
    val course: CourseDto,
    val startsAt: String,
    val endsAt: String,
    val place: String,
    val canCheckIn: Boolean,
    val myAttendance: AttendanceDto?,
)

@Serializable
data class AttendanceDto(
    val person: RefDto,
    val status: AttendanceStatusDto,
    val updatedAt: String?,
)

@Serializable
data class AttendanceUpdateDto(
    val status: AttendanceStatusDto,
)

@Serializable
data class GradeInputDto(
    val studentId: String,
    val title: String,
    val value: String,
    val date: String,
)

@Serializable
data class GradeDto(
    val id: String,
    val courseId: String,
    val data: GradeInputDto,
)

@Serializable
data class DiaryDto(
    val term: TermDto,
    val courses: List<CourseDto>,
    val current: List<GradeDto>,
)

@Serializable
data class UserInputDto(
    val login: String,
    val fullName: String,
    val role: RoleDto,
    val groupId: String?,
    val year: Int?,
    val blocked: Boolean,
)

@Serializable
class UserCreateDto(
    val login: String,
    val fullName: String,
    val role: RoleDto,
    val groupId: String?,
    val year: Int?,
    val blocked: Boolean,
    val initialPassword: String,
)

@Serializable
data class UserDto(
    val id: String,
    val data: UserInputDto,
)

@Serializable
data class NameInputDto(
    val name: String,
)

@Serializable
data class TermInputDto(
    val name: String,
    val start: String,
    val end: String,
)

@Serializable
data class AdminLessonDto(
    val id: String,
    val published: LessonInputDto?,
    val draft: LessonInputDto?,
)
