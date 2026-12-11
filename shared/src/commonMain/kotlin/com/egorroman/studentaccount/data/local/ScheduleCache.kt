package com.egorroman.studentaccount.data.local

import com.egorroman.studentaccount.domain.model.DateRange
import com.egorroman.studentaccount.domain.model.Lesson
import com.egorroman.studentaccount.domain.policy.SchedulePolicy
import androidx.room3.withWriteTransaction
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class ScheduleCache(
    private val database: StudentDatabase,
    private val clock: Clock = Clock.System,
    private val zone: TimeZone = TimeZone.of("Europe/Moscow"),
) {
    class Request internal constructor(
        internal val owner: String,
        internal val dates: List<LocalDate>,
        internal val generation: Long,
    )
    private val mutex = Mutex()
    private val requests = mutableMapOf<Pair<String, LocalDate>, Long>()
    private var generation = 0L

    suspend fun begin(owner: String, range: DateRange): Request = mutex.withLock {
        val dates = generateSequence(range.from) { if (it < range.to) it.plus(1, DateTimeUnit.DAY) else null }
            .take(8).toList()
        require(dates.size in 1..7)
        val current = ++generation
        dates.forEach { requests[owner to it] = current }
        Request(owner, dates, current)
    }

    suspend fun save(request: Request, lessons: List<Lesson>) = mutex.withLock {
        val owner = request.owner
        val currentDates = request.dates.filter { requests[owner to it] == request.generation }.toSet()
        if (currentDates.isEmpty()) return@withLock
        val now = clock.now().toEpochMilliseconds()
        val rows = lessons.mapNotNull { lesson ->
            val start = lesson.startsAt.toLocalDateTime(zone).date
            if (start !in currentDates) return@mapNotNull null
            ScheduleLessonEntity(
                owner, lesson.id, start.toString(), lesson.course.id, lesson.course.subject.name,
                lesson.course.teacher.name, lesson.course.group.name, lesson.startsAt.toString(),
                lesson.endsAt.toString(), lesson.place,
            )
        }
        val dao = database.schedule()
        database.withWriteTransaction {
            dao.replaceRange(owner, currentDates.map { ScheduleDayEntity(owner, it.toString(), now) }, rows)
            val weeks = dao.days(owner).groupBy { SchedulePolicy.range(LocalDate.parse(it.campusDate), week = true).from }
            val evicted = weeks.values.sortedByDescending { week -> week.maxOf(ScheduleDayEntity::lastFetchedAt) }
                .drop(3).flatten()
            for (day in evicted) dao.deleteDay(owner, day.campusDate)
        }
        currentDates.forEach { requests.remove(owner to it) }
    }

    suspend fun clear(owner: String) = mutex.withLock {
        requests.keys.removeAll { it.first == owner }
        database.schedule().clear(owner)
    }

    fun isFresh(days: List<ScheduleDayEntity>, range: DateRange): Boolean {
        val now = clock.now().toEpochMilliseconds()
        val fresh = days.filter { now - it.lastFetchedAt in 0 until 300_000 }.map { it.campusDate }.toSet()
        return generateSequence(range.from) { if (it < range.to) it.plus(1, DateTimeUnit.DAY) else null }
            .all { it.toString() in fresh }
    }
}
