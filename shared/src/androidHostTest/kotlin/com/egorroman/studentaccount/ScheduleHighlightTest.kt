package com.egorroman.studentaccount

import com.egorroman.studentaccount.data.local.ScheduleLessonEntity
import com.egorroman.studentaccount.feature.schedule.featuredLesson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ScheduleHighlightTest {
    @Test
    fun startsAreInclusiveAndEndsAreExclusive() {
        val first = lesson("first", "06:00", "07:00")
        val second = lesson("second", "08:00", "09:00")
        val rows = listOf(second, first)
        assertEquals(first, featuredLesson(rows, at("05:59")))
        assertEquals(first, featuredLesson(rows, at("06:00")))
        assertEquals(second, featuredLesson(rows, at("07:00")))
        assertEquals(second, featuredLesson(rows, at("08:00")))
        assertNull(featuredLesson(rows, at("09:00")))
    }

    private fun at(time: String) = Instant.parse("2026-12-12T${time}:00Z")

    private fun lesson(id: String, start: String, end: String) =
        ScheduleLessonEntity("owner", id, "2026-12-12", "course", "Предмет", "Преподаватель",
            "Группа", at(start).toString(), at(end).toString(), "101")
}
