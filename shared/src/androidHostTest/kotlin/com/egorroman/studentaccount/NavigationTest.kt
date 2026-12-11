package com.egorroman.studentaccount

import com.egorroman.studentaccount.domain.model.Role
import com.egorroman.studentaccount.navigation.*
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationTest {
    @Test
    fun roundTripsAllRoutes() {
        val routes = listOf(
            Route.Login, Route.Schedule, Route.Profile, Route.Diary, Route.Courses,
            Route.Lesson("lesson", "2026-12-11"), Route.DiaryCourse("course", "term"),
            Route.AttendanceJournal("lesson", "2026-12-11"), Route.Gradebook("course"),
            Route.GradeEditor("course"), Route.GradeEditor("course", "grade"),
        )
        assertEquals(routes, Json.decodeFromString<List<Route>>(Json.encodeToString(routes)))
    }

    @Test
    fun protectsRoleSpecificRoutes() {
        assertTrue(canOpen(null, Route.Login))
        assertFalse(canOpen(Role.Admin, Route.Schedule))
        assertFalse(canOpen(Role.Student, Route.GradeEditor("course")))
        assertFalse(canOpen(Role.Staff, Route.Diary))
        assertTrue(canOpen(Role.Staff, Route.AttendanceJournal("lesson", "2026-12-11")))
    }
}
