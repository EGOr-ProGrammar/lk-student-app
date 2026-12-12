package com.egorroman.studentaccount.feature.preview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.egorroman.studentaccount.data.local.ScheduleLessonEntity
import com.egorroman.studentaccount.design.StudentTheme
import com.egorroman.studentaccount.design.Tokens
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.feature.ResourceState
import com.egorroman.studentaccount.feature.attendance.*
import com.egorroman.studentaccount.feature.diary.*
import com.egorroman.studentaccount.feature.grades.*
import com.egorroman.studentaccount.feature.profile.ProfileScreen
import com.egorroman.studentaccount.feature.schedule.*
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

private val day = LocalDate(2026, 12, 11)
private val group = Ref("group", "ИКПИ-42")
private val person = Ref("student", "Иван Петров")
private val teacher = Ref("staff", "Мария Иванова")
private val course = Course("course", Ref("subject", "Математический анализ"), group, teacher, "term")
private val profile = Profile(person.id, person.name, Role.Student, group, 2)
private val starts = Instant.parse("2026-12-11T09:05:00+03:00")
private val ends = Instant.parse("2026-12-11T10:40:00+03:00")
private val lesson = Lesson("lesson", course, starts, ends, "ауд. 318", true, null)
private val grade = Grade("grade", course.id, GradeInput(person.id, "Контрольная работа", "5", day))

@Preview
@Composable
private fun SchedulePreview() = StudentTheme {
    val row = ScheduleLessonEntity(profile.id, lesson.id, day.toString(), course.id, course.subject.name,
        teacher.name, group.name, starts.toString(), ends.toString(), lesson.place)
    ScheduleScreen(ScheduleUiState(day, rows = listOf(row), request = ResourceState(Unit, false)),
        {}, {}, {}, {}, {}, onLesson = {})
}

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun ScheduleEmptyPreview() = StudentTheme {
    ScheduleScreen(ScheduleUiState(day, request = ResourceState(Unit, false)), {}, {}, {}, {}, {}, onLesson = {})
}

@Preview
@Composable
private fun LessonPreview() = Frame {
    LessonScreen(ResourceState(lesson, false), profile, false, null, {}, {}, {})
}

@Preview
@Composable
private fun AttendancePreview() = Frame(scroll = false) {
    val row = Attendance(person, AttendanceStatus.Unmarked, null)
    AttendanceJournalScreen(AttendanceJournalState(ResourceState(listOf(row), false)), {}, { _, _ -> })
}

@Preview
@Composable
private fun CourseListPreview() = Frame(scroll = false) {
    CourseListScreen(ResourceState(listOf(course), false), {}, {})
}

@Preview
@Composable
private fun GradebookPreview() = Frame(scroll = false) {
    GradebookScreen(ResourceState(Gradebook(listOf(person), listOf(grade)), false), {}, {})
}

@Preview
@Composable
private fun GradeEditorErrorPreview() = Frame {
    GradeEditorScreen(
        GradeEditorState(listOf(person), person.id, day, loading = false, ready = true,
            error = AppError.Validation(mapOf("value" to "Проверьте значение"))),
        remember { TextFieldState("Контрольная работа") }, remember { TextFieldState("11") },
        true, {}, {}, {}, {}, {},
    )
}

@Preview
@Composable
private fun DiaryPreview() = Frame(scroll = false) {
    DiaryScreen(ResourceState(mapOf(course to listOf(grade)), false), {}, {})
}

@Preview
@Composable
private fun DiaryCoursePreview() = Frame(scroll = false) {
    DiaryCourseScreen(ResourceState(mapOf(course to listOf(grade)), false), course.id, {})
}

@Preview
@Composable
private fun ProfilePreview() = Frame { ProfileScreen(profile) }

@Composable
private fun Frame(scroll: Boolean = true, content: @Composable () -> Unit) {
    StudentTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxSize()
                    .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(Tokens.screen),
                verticalArrangement = Arrangement.spacedBy(Tokens.gap),
            ) { content() }
        }
    }
}

@Preview(widthDp = 360, heightDp = 720, fontScale = 2f)
@Composable
private fun LoginLargeTextPreview() {
    StudentTheme(darkTheme = true) {
        Surface {
            Box(Modifier.fillMaxSize().padding(Tokens.screen), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
                com.egorroman.studentaccount.feature.auth.LoginScreen(
                    com.egorroman.studentaccount.feature.auth.LoginUiState(
                        busy = false, error = AppError.Validation(mapOf("password" to "Введите пароль")),
                    ),
                    remember { TextFieldState("student.demo") },
                    remember { TextFieldState() },
                    {},
                    {},
                )
            }
        }
    }
}

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun GradeEditorUncertainPreview() = Frame {
    GradeEditorScreen(
        GradeEditorState(listOf(person), person.id, day, loading = false, ready = true,
            error = AppError.Timeout, uncertain = true),
        remember { TextFieldState("Контрольная работа по математическому анализу") },
        remember { TextFieldState("5") }, false, {}, {}, {}, {}, {},
    )
}
@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun ScheduleCachedAfterFailurePreview() = StudentTheme {
    val row = ScheduleLessonEntity(
        profile.id, lesson.id, day.toString(), course.id,
        "Современные методы проектирования пользовательских интерфейсов",
        teacher.name, group.name, starts.toString(), ends.toString(), lesson.place,
    )
    ScheduleScreen(
        ScheduleUiState(day, rows = listOf(row), fetchedAt = starts.toEpochMilliseconds(),
            request = ResourceState(loading = false, error = AppError.Offline)),
        {}, {}, {}, {}, {}, currentTime = { starts }, onLesson = {},
    )
}

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun AttendanceRowFailurePreview() = StudentTheme {
    androidx.compose.material3.Scaffold(
        snackbarHost = {
            androidx.compose.material3.Snackbar {
                androidx.compose.material3.Text("${person.name}. Нет связи с сервером")
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(Tokens.screen)) {
            AttendanceJournalScreen(
                AttendanceJournalState(
                    resource = ResourceState(listOf(Attendance(person, AttendanceStatus.Present, null)), false),
                    failures = mapOf(person.id to AppError.Offline),
                ),
                {}, { _, _ -> },
            )
        }
    }
}
