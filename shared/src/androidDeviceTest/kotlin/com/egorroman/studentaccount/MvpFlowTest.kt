package com.egorroman.studentaccount

import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.platform.app.InstrumentationRegistry
import com.egorroman.studentaccount.data.local.*
import com.egorroman.studentaccount.data.remote.ApiRequests
import com.egorroman.studentaccount.data.remote.createApiClient
import com.egorroman.studentaccount.data.repository.*
import com.egorroman.studentaccount.domain.model.Session
import com.egorroman.studentaccount.domain.repository.SessionStore
import com.egorroman.studentaccount.feature.FeatureServices
import com.egorroman.studentaccount.feature.StudentApplication
import com.egorroman.studentaccount.platform.CampusTime
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalTestApi::class)
class MvpFlowTest {
    @Test
    fun missingCredentialsMoveFocusToTheLoginField() {
        Fixture(staff = false).use { fixture ->
            runComposeUiTest {
                setContent { StudentApplication(fixture.services) }
                awaitText("Логин")
                onNodeWithText("Войти").performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Введите логин")
                onNode(hasText("Логин") and hasSetTextAction()).assertIsFocused()
            }
        }
    }

    @Test
    fun studentSignsInChecksInAndReadsDiary() {
        Fixture(staff = false).use { fixture ->
            runComposeUiTest {
                setContent { StudentApplication(fixture.services) }
                awaitText("Логин")
                onNodeWithText("Логин").performTextInput("student")
                onNodeWithText("Пароль").performTextInput("secret")
                onNodeWithText("Войти").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Математика")
                onNodeWithText("Неделя").performClick()
                awaitText("7 декабря – 13 декабря")
                onNodeWithText("День").performClick()
                awaitText("Математика")
                onNodeWithText("Математика").performClick()
                awaitText("Отметиться")
                onNodeWithText("Отметиться").performClick()
                awaitText("Присутствует")
                onNodeWithText("Дневник").performClick()
                awaitText("Математика")
                onNodeWithText("Математика").performClick()
                awaitText("Контрольная")
                onNodeWithText("5").assertIsDisplayed()
            }
            assertEquals(1, fixture.checkIns.get())
        }
    }

    @Test
    fun failedAttendanceKeepsTheLastConfirmedStatus() {
        Fixture(staff = true, failAttendance = true).use { fixture ->
            runComposeUiTest {
                setContent { StudentApplication(fixture.services) }
                awaitText("Логин")
                onNodeWithText("Логин").performTextInput("staff")
                onNodeWithText("Пароль").performTextInput("secret")
                onNodeWithText("Войти").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Математика")
                onNodeWithText("Математика").performClick()
                awaitText("Журнал пары")
                onNodeWithText("Журнал пары").performClick()
                awaitText("Без отметки")
                onNodeWithText("Отсутствует").performScrollTo().performClick()
                awaitText("Иван Петров. Сервер недоступен (500)")
                onNodeWithText("Без отметки").assertIsDisplayed()
            }
            assertEquals(1, fixture.corrections.get())
        }
    }

    @Test
    fun parallelAttendanceFailuresLeaveBothStatusesIntactAndQueueBothMessages() {
        Fixture(staff = true, parallelAttendanceFailures = true).use { fixture ->
            runComposeUiTest {
                setContent { StudentApplication(fixture.services) }
                awaitText("Логин")
                onNodeWithText("Логин").performTextInput("staff")
                onNodeWithText("Пароль").performTextInput("secret")
                onNodeWithText("Войти").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Математика")
                onNodeWithText("Математика").performClick()
                awaitText("Журнал пары")
                onNodeWithText("Журнал пары").performClick()
                awaitText("Анна Соколова")
                onAllNodesWithText("Отсутствует")[0].performScrollTo().performClick()
                onAllNodesWithText("Отсутствует")[1].performScrollTo().performClick()
                val names = setOf("Иван Петров", "Анна Соколова")
                val shown = mutableSetOf<String>()
                repeat(2) {
                    waitUntil(timeoutMillis = 8_000) {
                        names.any { name ->
                            name !in shown && onAllNodesWithText("$name. Сервер недоступен (500)")
                                .fetchSemanticsNodes().isNotEmpty()
                        }
                    }
                    val name = names.first {
                        it !in shown && onAllNodesWithText("$it. Сервер недоступен (500)")
                            .fetchSemanticsNodes().isNotEmpty()
                    }
                    shown += name
                    onNodeWithContentDescription("Dismiss").performClick()
                }
                onAllNodesWithText("Без отметки").assertCountEquals(2)
                assertEquals(names, shown)
            }
            assertEquals(2, fixture.corrections.get())
        }
    }

    @Test
    fun uncertainGradeCreationRequiresCheckingTheJournal() {
        Fixture(staff = true, loseGradeResponse = true).use { fixture ->
            runComposeUiTest {
                setContent { StudentApplication(fixture.services) }
                awaitText("Логин")
                onNodeWithText("Логин").performTextInput("staff")
                onNodeWithText("Пароль").performTextInput("secret")
                onNodeWithText("Войти").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Дисциплины")
                onNodeWithText("Дисциплины").performClick()
                awaitText("Математика")
                onNodeWithText("Математика").performClick()
                awaitText("Добавить оценку")
                onNodeWithText("Добавить оценку").performClick()
                awaitText("Выбрать студента")
                onNodeWithText("Выбрать студента").performClick()
                awaitText("Иван Петров")
                onNodeWithText("Иван Петров").performClick()
                onNodeWithText("Название работы").performTextInput("Контрольная")
                onNode(hasText("Оценка") and hasSetTextAction()).performTextInput("5")
                saveGradeAfterScrolling()
                awaitText("Проверить журнал")
                onNodeWithText("Сохранить оценку").assertDoesNotExist()
                onNodeWithText("Проверить журнал").performScrollTo()
                    .performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Контрольная")
                onNodeWithText("5").assertIsDisplayed()
            }
            assertEquals(1, fixture.writes.get())
        }
    }

    @Test
    fun staffSignsInAndCreatesGrade() {
        Fixture(staff = true).use { fixture ->
            runComposeUiTest {
                setContent { StudentApplication(fixture.services) }
                awaitText("Логин")
                onNodeWithText("Логин").performTextInput("staff")
                onNodeWithText("Пароль").performTextInput("secret")
                onNodeWithText("Войти").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Математика")
                onNodeWithText("Математика").performClick()
                awaitText("Журнал пары")
                onNodeWithText("Журнал пары").performClick()
                awaitText("Без отметки")
                onNodeWithText("Отсутствует").performScrollTo().performClick()
                waitUntil(timeoutMillis = 12_000) {
                    onAllNodesWithText("Отсутствует").fetchSemanticsNodes().size >= 2
                }
                awaitText("Дисциплины")
                onNodeWithText("Дисциплины").performClick()
                awaitText("Математика")
                onNodeWithText("Математика").performClick()
                awaitText("Добавить оценку")
                onNodeWithText("Добавить оценку").performClick()
                awaitText("Выбрать студента")
                onNodeWithText("Выбрать студента").performClick()
                awaitText("Иван Петров")
                onNodeWithText("Иван Петров").performClick()
                onNodeWithText("Название работы").performTextInput("Контрольная")
                onNode(hasText("Оценка") and hasSetTextAction()).performTextInput("5")
                onNodeWithContentDescription("Назад").performClick()
                awaitText("Отбросить изменения?")
                onNodeWithText("Продолжить редактирование").performClick()
                onNodeWithText("Контрольная").assertExists()
                if (onAllNodesWithText("Профиль").fetchSemanticsNodes().isEmpty()) {
                    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
                }
                awaitText("Профиль")
                onNodeWithText("Профиль").performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Отбросить изменения?")
                onNodeWithText("Продолжить редактирование").performClick()
                onNodeWithText("Контрольная").assertExists()
                onNodeWithText("Название работы").assertTextContains("Контрольная")
                saveGradeAfterScrolling()
                awaitText("Добавить оценку")
                awaitText("Контрольная")
                onNodeWithText("5").assertIsDisplayed()

                onNodeWithText("Контрольная").performScrollTo().performClick()
                awaitText("Иван Петров")
                onNodeWithText("Выбрать студента").assertDoesNotExist()
                val valueField = onNode(hasText("Оценка") and hasSetTextAction())
                valueField.performTextReplacement("9")
                saveGradeAfterScrolling()
                awaitText("Допустимая оценка от 2 до 5")
                valueField.assertTextContains("9")
                onNodeWithText("Контрольная").assertExists()
                valueField.performTextReplacement("4")
                saveGradeAfterScrolling()
                awaitText("Добавить оценку")
                onNodeWithText("4").assertIsDisplayed()
            }
            assertEquals(1, fixture.writes.get())
            assertEquals(2, fixture.edits.get())
            assertEquals(1, fixture.corrections.get())
        }
    }

    @Test
    fun logoutClearsRoleBeforeAnotherAccountSignsIn() {
        Fixture(staff = false).use { fixture ->
            runComposeUiTest {
                setContent { StudentApplication(fixture.services) }
                awaitText("Логин")
                onNodeWithText("Логин").performTextInput("student")
                onNodeWithText("Пароль").performTextInput("wrong")
                onNodeWithText("Войти").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Войдите снова или проверьте логин и пароль")
                onNodeWithText("Дневник").assertDoesNotExist()
                onNodeWithText("Пароль").performTextReplacement("secret")
                onNodeWithText("Войти").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Дневник")
                onNodeWithText("Профиль").performClick()
                awaitText("Иван Петров")
                onNodeWithContentDescription("Выйти из аккаунта").performClick()
                awaitText("Логин")
                onNodeWithText("Дневник").assertDoesNotExist()
                onNodeWithText("Иван Петров").assertDoesNotExist()
                onNodeWithText("Логин").performTextReplacement("staff")
                onNodeWithText("Пароль").performTextInput("secret")
                onNodeWithText("Войти").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Дисциплины")
                onNodeWithText("Дневник").assertDoesNotExist()
                onNodeWithText("Профиль").performClick()
                awaitText("Мария Иванова")
            }
        }
    }

    @Test
    fun adminSeesWebPortalMessageWithoutOpeningPrivateRoutes() {
        Fixture(staff = false).use { fixture ->
            runComposeUiTest {
                setContent { StudentApplication(fixture.services) }
                awaitText("Логин")
                onNodeWithText("Логин").performTextInput("admin")
                onNodeWithText("Пароль").performTextInput("secret")
                onNodeWithText("Войти").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
                awaitText("Войдите в веб-панель администратора")
                onNodeWithText("Расписание").assertDoesNotExist()
                onNodeWithText("Профиль").assertDoesNotExist()
            }
        }
    }

    private fun ComposeUiTest.saveGradeAfterScrolling() {
        val save = onNodeWithText("Сохранить оценку")
        waitUntil(timeoutMillis = 5_000) {
            save.performScrollTo()
            save.isDisplayed()
        }
        save.performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun ComposeUiTest.awaitText(text: String) {
        try {
            waitUntil(timeoutMillis = 12_000) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        } catch (failure: ComposeTimeoutException) {
            throw AssertionError("Ожидался текст: $text\n${onRoot().printToString()}", failure)
        }
    }

    private class Fixture(
        staff: Boolean,
        private val failAttendance: Boolean = false,
        private val loseGradeResponse: Boolean = false,
        private val parallelAttendanceFailures: Boolean = false,
    ) : AutoCloseable {
        private val signedInRole = AtomicReference(if (staff) "staff" else "student")
        private val context = InstrumentationRegistry.getInstrumentation().targetContext
        private val directory = Files.createTempDirectory(context.cacheDir.toPath(), "mvp").toFile()
        private val storageScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val database = Room.inMemoryDatabaseBuilder<StudentDatabase>(context)
            .setDriver(BundledSQLiteDriver()).build()
        val checkIns = AtomicInteger()
        val writes = AtomicInteger()
        val edits = AtomicInteger()
        private val savedValue = AtomicReference("5")
        val corrections = AtomicInteger()
        private val bothCorrectionsStarted = kotlinx.coroutines.CompletableDeferred<Unit>()
        private val term = """{"id":"term","name":"Осенний семестр","start":"2026-09-01","end":"2027-01-31"}"""
        private val course = """{"id":"course","subject":{"id":"subject","name":"Математика"},"group":{"id":"group","name":"Группа"},"teacher":{"id":"staff","name":"Мария Иванова"},"termId":"term"}"""
        private val student = """{"id":"student","name":"Иван Петров"}"""
        private val grade = """{"id":"grade","courseId":"course","data":{"studentId":"student","title":"Контрольная","value":"5","date":"2026-12-11"}}"""
        private val engine = MockEngine { request ->
            val route = request.url.encodedPath.removePrefix("/api/v1/")
            val headers = headersOf(HttpHeaders.ContentType, "application/json")
            val body = when (route) {
                "auth/login" -> {
                    val input = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                    if (input.getValue("password").jsonPrimitive.content != "secret") {
                        return@MockEngine respond(
                            """{"code":"UNAUTHENTICATED","message":"Неверный пароль","fieldErrors":{}}""",
                            HttpStatusCode.Unauthorized,
                            headers,
                        )
                    }
                    signedInRole.set(input.getValue("identifier").jsonPrimitive.content)
                    """{"accessToken":"access","refreshToken":"refresh","expiresAt":"2027-01-01T00:00:00Z"}"""
                }
                "auth/logout" -> return@MockEngine respond("", HttpStatusCode.NoContent)
                "me" -> if (signedInRole.get() == "admin") {
                    """{"id":"admin","fullName":"Администратор","role":"admin","group":null,"year":null}"""
                } else if (signedInRole.get() == "staff") """{"id":"staff","fullName":"Мария Иванова","role":"staff","group":null,"year":null}"""
                    else """{"id":"student","fullName":"Иван Петров","role":"student","group":{"id":"group","name":"Группа"},"year":2}"""
                "terms" -> "[$term]"
                "me/courses" -> "[$course]"
                "me/lessons" -> """[{"id":"lesson","course":$course,"startsAt":"2026-12-11T09:00:00+03:00","endsAt":"2026-12-11T10:00:00+03:00","place":"318","canCheckIn":${signedInRole.get() == "student"},"myAttendance":null}]"""
                "lessons/lesson/attendance/me" -> {
                    checkIns.incrementAndGet()
                    """{"person":$student,"status":"present","updatedAt":null}"""
                }
                "lessons/lesson/attendance" -> if (parallelAttendanceFailures)
                    """[{"person":$student,"status":"unmarked","updatedAt":null},{"person":{"id":"student-two","name":"Анна Соколова"},"status":"unmarked","updatedAt":null}]"""
                else """[{"person":$student,"status":"unmarked","updatedAt":null}]"""
                "lessons/lesson/attendance/student", "lessons/lesson/attendance/student-two" -> {
                    check(request.method == HttpMethod.Put)
                    val started = corrections.incrementAndGet()
                    if (parallelAttendanceFailures) {
                        if (started == 2) bothCorrectionsStarted.complete(Unit)
                        bothCorrectionsStarted.await()
                        return@MockEngine respond("{}", HttpStatusCode.InternalServerError, headers)
                    }
                    if (failAttendance) return@MockEngine respond("{}", HttpStatusCode.InternalServerError, headers)
                    """{"person":$student,"status":"absent","updatedAt":null}"""
                }
                "courses/course/students" -> "[$student]"
                "courses/course/grades" -> if (request.method == HttpMethod.Post) {
                    check(request.body.toByteArray().decodeToString().contains("Контрольная"))
                    writes.incrementAndGet()
                    if (loseGradeResponse) throw kotlinx.io.IOException("Test connection lost after save")
                    return@MockEngine respond(grade, HttpStatusCode.Created, headers)
                } else if (writes.get() > 0) "[${gradeWithValue(savedValue.get())}]" else "[]"
                "courses/course/grades/grade" -> {
                    check(request.method == HttpMethod.Put)
                    val input = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                    check(input.getValue("studentId").jsonPrimitive.content == "student")
                    val value = input.getValue("value").jsonPrimitive.content
                    edits.incrementAndGet()
                    if (value == "9") return@MockEngine respond(
                        """{"code":"VALIDATION_ERROR","message":"Проверьте оценку","fieldErrors":{"value":"Допустимая оценка от 2 до 5"}}""",
                        HttpStatusCode.UnprocessableEntity,
                        headers,
                    )
                    savedValue.set(value)
                    gradeWithValue(value)
                }
                "me/diary" -> """{"term":$term,"courses":[$course],"current":[$grade]}"""
                else -> error("Unexpected API route: $route")
            }
            respond(body, headers = headers)
        }
        private val sessions = object : SessionStore {
            private var current: Session? = null
            override suspend fun read() = current
            override suspend fun replace(session: Session?) { current = session }
            override suspend fun compareAndReplace(expected: Session, replacement: Session?): Boolean {
                if (current != expected) return false
                current = replacement
                return true
            }
        }
        private val client = createApiClient(engine, "https://example.test/api/v1/")
        private val api = ApiRequests(client, sessions)
        val services = FeatureServices(
            KtorAuthRepository(api), KtorProfileRepository(api), KtorAcademicRepository(api),
            KtorAttendanceRepository(api), KtorGradesRepository(api), sessions, database.schedule(),
            ScheduleCache(database),
            SchedulePreferences(PreferenceDataStoreFactory.create(scope = storageScope) {
                directory.resolve("test.preferences_pb")
            }),
            CampusTime(clock = object : Clock {
                override fun now() = Instant.parse("2026-12-11T06:00:00Z")
            }),
        )

        private fun gradeWithValue(value: String) = grade.replace(""""value":"5"""", """"value":"$value"""")

        override fun close() {
            storageScope.cancel()
            client.close()
            database.close()
        }
    }
}
