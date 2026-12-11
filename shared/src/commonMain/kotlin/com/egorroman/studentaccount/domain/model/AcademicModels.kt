package com.egorroman.studentaccount.domain.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

enum class Role { Student, Staff, Admin }
enum class AttendanceStatus { Unmarked, Present, Absent }

data class Ref(val id: String, val name: String)
data class Profile(val id: String, val fullName: String, val role: Role, val group: Ref?, val year: Int?)
data class Term(val id: String, val name: String, val start: LocalDate, val end: LocalDate)
data class Course(val id: String, val subject: Ref, val group: Ref, val teacher: Ref, val termId: String)
data class Attendance(val person: Ref, val status: AttendanceStatus, val updatedAt: Instant?)
data class Lesson(
    val id: String,
    val course: Course,
    val startsAt: Instant,
    val endsAt: Instant,
    val place: String,
    val canCheckIn: Boolean,
    val myAttendance: Attendance?,
)
data class GradeInput(val studentId: String, val title: String, val value: String, val date: LocalDate)
data class Grade(val id: String, val courseId: String, val data: GradeInput)
data class Diary(val term: Term, val courses: List<Course>, val grades: List<Grade>)
data class DateRange(val from: LocalDate, val to: LocalDate) {
    init { require(from <= to) }
}
data class Session(val accessToken: String, val refreshToken: String, val expiresAt: Instant) {
    override fun toString(): String = "Session(expiresAt=$expiresAt)"
}
