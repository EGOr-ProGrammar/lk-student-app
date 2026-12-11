package com.egorroman.studentaccount

import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.policy.*
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class PoliciesTest {
    @Test
    fun credentialBoundsPreservePasswordWhitespace() {
        assertTrue(CredentialsPolicy.invalidFields("x".repeat(256), " ").isEmpty())
        assertEquals(setOf("identifier", "password"), CredentialsPolicy.invalidFields(" ", ""))
        assertEquals(setOf("password"), CredentialsPolicy.invalidFields("login", "x".repeat(1025)))
    }

    @Test
    fun weekCrossesYearAtMonday() {
        assertEquals(
            DateRange(LocalDate(2026, 12, 28), LocalDate(2027, 1, 3)),
            SchedulePolicy.range(LocalDate(2027, 1, 1), week = true),
        )
    }

    @Test
    fun attendanceControlsUseRoleAndOwnership() {
        val group = Ref("group", "Группа")
        val owner = Ref("staff", "Преподаватель")
        val course = Course("course", Ref("subject", "Предмет"), group, owner, "term")
        val time = Instant.parse("2026-12-11T09:00:00+03:00")
        val lesson = Lesson("lesson", course, time, time, "312", true, null)
        val student = Profile("student", "Студент", Role.Student, group, 2)
        val staff = Profile(owner.id, owner.name, Role.Staff, null, null)
        assertTrue(AttendancePolicy.canCheckIn(student, lesson))
        assertFalse(AttendancePolicy.canCheckIn(student, lesson.copy(canCheckIn = false)))
        assertTrue(AttendancePolicy.canCorrect(staff, lesson, AttendanceStatus.Absent))
        assertFalse(AttendancePolicy.canCorrect(staff.copy(id = "other"), lesson, AttendanceStatus.Present))
        assertFalse(AttendancePolicy.canCorrect(staff, lesson, AttendanceStatus.Unmarked))
    }
}
