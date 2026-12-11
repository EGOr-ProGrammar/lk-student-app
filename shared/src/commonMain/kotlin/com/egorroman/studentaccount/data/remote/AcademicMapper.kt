package com.egorroman.studentaccount.data.remote

import com.egorroman.studentaccount.data.remote.dto.*
import com.egorroman.studentaccount.domain.model.*
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

fun RefDto.toDomain() = Ref(id, name)
fun SessionDto.toDomain() = Session(accessToken, refreshToken, Instant.parse(expiresAt))
fun ProfileDto.toDomain(): Profile {
    val profile = Profile(id, fullName, Role.valueOf(role.name), group?.toDomain(), year)
    require(if (profile.role == Role.Student) profile.group != null && (profile.year ?: 0) > 0
            else profile.group == null && profile.year == null)
    return profile
}
fun TermDto.toDomain(): Term {
    val term = Term(id, name, LocalDate.parse(start), LocalDate.parse(end))
    require(term.start <= term.end)
    return term
}
fun CourseDto.toDomain() = Course(id, subject.toDomain(), group.toDomain(), teacher.toDomain(), termId)
fun AttendanceDto.toDomain() = Attendance(person.toDomain(), AttendanceStatus.valueOf(status.name), updatedAt?.let(Instant::parse))
fun LessonDto.toDomain(): Lesson {
    val lesson = Lesson(id, course.toDomain(), Instant.parse(startsAt), Instant.parse(endsAt), place, canCheckIn, myAttendance?.toDomain())
    require(lesson.startsAt < lesson.endsAt)
    return lesson
}
fun GradeInputDto.toDomain() = GradeInput(studentId, title, value, LocalDate.parse(date))
fun GradeDto.toDomain() = Grade(id, courseId, data.toDomain())
fun DiaryDto.toDomain() = Diary(term.toDomain(), courses.map(CourseDto::toDomain), current.map(GradeDto::toDomain))
