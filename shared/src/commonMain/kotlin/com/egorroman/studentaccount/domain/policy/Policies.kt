package com.egorroman.studentaccount.domain.policy

import com.egorroman.studentaccount.domain.model.*
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

object CredentialsPolicy {
    fun invalidFields(identifier: String, password: String): Set<String> = buildSet {
        if (identifier.isBlank() || identifier.length > 256) add("identifier")
        if (password.isEmpty() || password.length > 1024) add("password")
    }
}

object AttendancePolicy {
    fun canCheckIn(profile: Profile, lesson: Lesson): Boolean =
        profile.role == Role.Student && profile.group?.id == lesson.course.group.id &&
            lesson.canCheckIn && lesson.myAttendance?.status != AttendanceStatus.Present

    fun canCorrect(profile: Profile, lesson: Lesson, status: AttendanceStatus): Boolean =
        profile.role == Role.Staff && lesson.course.teacher.id == profile.id &&
            status != AttendanceStatus.Unmarked
}

object GradePolicy {
    fun canManage(profile: Profile, course: Course): Boolean =
        profile.role == Role.Staff && course.teacher.id == profile.id

    fun invalidFields(input: GradeInput, students: List<Ref>): Set<String> = buildSet {
        if (students.none { it.id == input.studentId }) add("studentId")
        if (input.title.isBlank()) add("title")
        if (input.value.isBlank()) add("value")
    }
}

object TermPolicy {
    fun activeTerms(terms: List<Term>, date: LocalDate): List<Term> =
        terms.filter { date in it.start..it.end }
}

object SchedulePolicy {
    fun range(date: LocalDate, week: Boolean): DateRange {
        if (!week) return DateRange(date, date)
        val monday = date.plus(-date.dayOfWeek.ordinal, DateTimeUnit.DAY)
        return DateRange(monday, monday.plus(6, DateTimeUnit.DAY))
    }
}
