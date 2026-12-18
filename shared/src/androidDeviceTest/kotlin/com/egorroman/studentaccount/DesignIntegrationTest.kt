package com.egorroman.studentaccount

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.performScrollToIndex
import com.egorroman.studentaccount.data.local.ScheduleCache
import com.egorroman.studentaccount.data.remote.ApiRequests
import com.egorroman.studentaccount.di.startAndroidGraph
import com.egorroman.studentaccount.domain.model.DateRange
import com.egorroman.studentaccount.domain.model.Term
import com.egorroman.studentaccount.domain.model.Ref
import com.egorroman.studentaccount.feature.grades.Gradebook
import com.egorroman.studentaccount.feature.grades.GradebookScreen
import com.egorroman.studentaccount.feature.ResourceState
import com.egorroman.studentaccount.feature.diary.TermSelector
import io.ktor.client.HttpClient
import kotlinx.datetime.LocalDate
import org.koin.core.context.stopKoin
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.platform.app.InstrumentationRegistry
import com.egorroman.studentaccount.data.local.ScheduleDayEntity
import com.egorroman.studentaccount.data.local.ScheduleLessonEntity
import com.egorroman.studentaccount.data.local.StudentDatabase
import com.egorroman.studentaccount.data.session.AndroidSessionStore
import com.egorroman.studentaccount.design.StudentTheme
import com.egorroman.studentaccount.domain.model.Role
import com.egorroman.studentaccount.domain.model.Session
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

@OptIn(ExperimentalTestApi::class)
class DesignIntegrationTest {
    @Test
    fun staffCanOpenLessonAndReturn() = runComposeUiTest {
        setContent { StudentTheme { DesignNavigation(Role.Staff) } }
        onNodeWithText("Методы разработки мобильных приложений").performClick()
        onNodeWithText("Журнал пары").assertIsDisplayed()
        onNodeWithContentDescription("Назад").performClick()
        onNodeWithText("Методы разработки мобильных приложений").assertIsDisplayed()
    }

    @Test
    fun loginPasswordToggleHasAccessibleName() = runComposeUiTest {
        setContent { App() }
        onNodeWithContentDescription("Показать пароль").performClick()
        onNodeWithContentDescription("Скрыть пароль").assertIsDisplayed()
    }

    @Test
    fun termSelectorRequiresAChoiceWhenActiveTermsOverlap() = runComposeUiTest {
        val today = LocalDate(2026, 12, 12)
        val autumn = Term("autumn", "Осень", LocalDate(2026, 9, 1), LocalDate(2026, 12, 31))
        val intensive = Term("intensive", "Интенсив", LocalDate(2026, 12, 1), LocalDate(2026, 12, 20))
        val terms = mutableStateOf(emptyList<Term>())
        setContent {
            StudentTheme {
                Column {
                    TermSelector(ResourceState(terms.value, false), today, {}) { Text("Выбран ${it.name}") }
                }
            }
        }
        onNodeWithText("Семестры недоступны").assertIsDisplayed()
        runOnIdle { terms.value = listOf(autumn, intensive) }
        onNodeWithText("Выбрать семестр").performClick()
        onNodeWithText("Интенсив").performClick()
        onNodeWithText("Выбран Интенсив").assertIsDisplayed()
    }

    @Test
    fun gradebookShowsAnEmptyGroupAndCanReachTheEndOfALargeGroup() = runComposeUiTest {
        val people = (1..80).map { Ref("student-$it", "Студент $it") }
        val book = mutableStateOf(Gradebook(emptyList(), emptyList()))
        setContent {
            StudentTheme {
                Column { GradebookScreen(ResourceState(book.value, false), {}, {}) }
            }
        }
        onNodeWithText("В дисциплине пока нет студентов").assertIsDisplayed()
        runOnIdle { book.value = Gradebook(people, emptyList()) }
        onNode(hasScrollToIndexAction()).performScrollToIndex(79)
        onNodeWithText("Студент 80").assertIsDisplayed()
    }

    @Test
    fun replacingEmptyDayClearsOnlyItsOwner() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder<StudentDatabase>(context)
            .setDriver(BundledSQLiteDriver()).build()
        try {
            val dao = database.schedule()
            val date = "2026-12-11"
            val lesson = ScheduleLessonEntity("owner", "lesson", date, "course", "Разработка", "Иван Петров",
                "Группа", "2026-12-11T09:00:00Z", "2026-12-11T10:00:00Z", "318")
            dao.replaceRange("owner", listOf(ScheduleDayEntity("owner", date, 1)), listOf(lesson))
            dao.replaceRange("other", listOf(ScheduleDayEntity("other", date, 1)), listOf(lesson.copy(profileId = "other")))
            dao.replaceRange("owner", listOf(ScheduleDayEntity("owner", date, 2)), emptyList())
            assertEquals(emptyList(), dao.observeLessons("owner", date, date).first())
            assertEquals(2L, dao.observeDays("owner", date, date).first().single().lastFetchedAt)
            assertEquals(1, dao.observeLessons("other", date, date).first().size)
        } finally {
            database.close()
        }
    }

    @Test
    fun cacheRejectsLateSnapshotAfterLogout() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder<StudentDatabase>(context)
            .setDriver(BundledSQLiteDriver()).build()
        try {
            val cache = ScheduleCache(database)
            val date = LocalDate(2026, 12, 11)
            val range = DateRange(date, date)
            val stale = cache.begin("owner", range)
            cache.clear("owner")
            cache.save(stale, emptyList())
            assertEquals(emptyList(), database.schedule().days("owner"))
        } finally {
            database.close()
        }
    }

    @Test
    fun androidGraphResolvesStorageAndNetworking() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val graph = startAndroidGraph(context, "https://example.test/api/v1/")
        try {
            graph.koin.get<ScheduleCache>()
            graph.koin.get<ApiRequests>()
        } finally {
            graph.koin.get<HttpClient>().close()
            graph.koin.get<StudentDatabase>().close()
            stopKoin()
        }
    }

    @Test
    fun sessionRoundTripUsesKeystore() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AndroidSessionStore(context)
        val session = Session("test-access", "test-refresh", Instant.parse("2026-12-12T00:00:00Z"))
        try {
            store.replace(session)
            assertEquals(session, store.read())
        } finally {
            store.replace(null)
        }
        assertNull(store.read())
    }
}
