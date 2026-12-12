package com.egorroman.studentaccount.feature

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.egorroman.studentaccount.DesignNavigation
import com.egorroman.studentaccount.design.StudentTheme
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.result.*
import com.egorroman.studentaccount.domain.usecase.LoadDiary
import com.egorroman.studentaccount.feature.attendance.*
import com.egorroman.studentaccount.feature.auth.*
import com.egorroman.studentaccount.feature.diary.*
import com.egorroman.studentaccount.feature.grades.*
import com.egorroman.studentaccount.feature.profile.ProfileScreen
import com.egorroman.studentaccount.feature.schedule.*
import com.egorroman.studentaccount.navigation.Route

@Composable
fun StudentApplication(services: FeatureServices?, configurationError: String? = null) {
    StudentTheme {
        if (services == null) {
            DesignNavigation(role = null) { _, _, _ ->
                Text(configurationError ?: "Адрес API не настроен. Укажите HTTPS-адрес стенда при сборке.")
            }
        } else {
            val login = viewModel { LoginViewModel(services) }
            val session by login.state.collectAsStateWithLifecycle()
            val profile = session.profile
            val snackbar = remember { SnackbarHostState() }
            key(profile?.id) {
                var gradesRevision by remember { mutableIntStateOf(0) }
                var editor by remember { mutableStateOf<GradeEditorViewModel?>(null) }
                var pendingNavigation by remember { mutableStateOf<(() -> Unit)?>(null) }
                DesignNavigation(
                    role = profile?.role,
                    snackbarHostState = snackbar,
                    onLogout = login::logout,
                    onLeaveEditor = { action ->
                        val currentEditor = editor
                        if (currentEditor?.state?.value?.saving != true) {
                            if (currentEditor?.hasChanges() == true) pendingNavigation = action else action()
                        }
                    },
                ) { route, open, back ->
                    if (profile == null) {
                        val error = session.error
                        val messageId = session.messageId
                        if (error != null && messageId != null) {
                            UiMessageEffect(snackbar, messageId, error.message(), login::messageShown)
                        }
                        LoginScreen(session, login.identifier, login.password, login::submit, login::logout)
                    } else {
                        StudentDestination(
                            route, profile, services, open, back, login::logout, gradesRevision, snackbar,
                            onGradeChanged = { gradesRevision++ }, onEditor = { editor = it },
                        )
                    }
                }
                pendingNavigation?.let { navigate ->
                    AlertDialog(
                        onDismissRequest = { pendingNavigation = null },
                        title = { Text("Отбросить изменения?") },
                        confirmButton = {
                            TextButton(onClick = { pendingNavigation = null; navigate() }) {
                                Text("Отбросить изменения")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingNavigation = null }) { Text("Продолжить редактирование") }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentDestination(
    route: Route,
    profile: Profile,
    services: FeatureServices,
    open: (Route) -> Unit,
    back: () -> Unit,
    onSessionExpired: () -> Unit,
    gradesRevision: Int,
    snackbar: SnackbarHostState,
    onGradeChanged: () -> Unit,
    onEditor: (GradeEditorViewModel?) -> Unit,
) {
    when (route) {
        Route.Login -> Unit
        Route.Schedule -> {
            val model = viewModel { ScheduleViewModel(profile, services) }
            val state by model.state.collectAsStateWithLifecycle()
            ExpiredSession(state.request.error, onSessionExpired)
            ErrorSnackbar(snackbar, state.request.pendingError, model::acknowledge)
            ScheduleScreen(state, model::setMode, model::shift, model::selectDate, model::today, model::reload, currentTime = services.time::now) {
                open(Route.Lesson(it.lessonId, it.campusDate))
            }
        }
        is Route.Lesson -> {
            val model = viewModel { LessonViewModel(profile, services, route.id, route.date) }
            val state by model.state.collectAsStateWithLifecycle()
            ExpiredSession(state.resource.error ?: state.writeError, onSessionExpired)
            ErrorSnackbar(snackbar, state.writeMessage ?: state.resource.pendingError, model::acknowledge)
            LessonScreen(
                state.resource, profile, state.saving, null, model::load, model::checkIn,
            ) { open(Route.AttendanceJournal(route.id, route.date)) }
        }
        is Route.AttendanceJournal -> {
            val model = viewModel { AttendanceJournalViewModel(profile, services, route.lessonId, route.date) }
            val state by model.state.collectAsStateWithLifecycle()
            ExpiredSession(state.resource.error ?: state.failures.values.firstOrNull { it == AppError.Unauthenticated }, onSessionExpired)
            ErrorSnackbar(snackbar, state.messages.firstOrNull() ?: state.resource.pendingError, model::acknowledge)
            AttendanceJournalScreen(state, model::load, model::mark)
        }
        Route.Profile -> ProfileScreen(profile)
        Route.Courses -> WithTerm(services, onSessionExpired, snackbar) { term ->
            CourseDestination(term.id, services, onSessionExpired, snackbar) { open(Route.Gradebook(it.id, term.id)) }
        }
        is Route.Gradebook -> {
            val model = viewModel<ResourceViewModel<Gradebook>>(key = "gradebook/${route.courseId}/$gradesRevision") {
                ResourceViewModel { loadGradebook(services, route.courseId) }
            }
            val state by model.state.collectAsStateWithLifecycle()
            ExpiredSession(state.error, onSessionExpired)
            ErrorSnackbar(snackbar, state.pendingError, model::acknowledge)
            GradebookScreen(state, model::reload) {
                val termId = route.termId
                if (termId != null) open(Route.GradeEditor(route.courseId, it?.id, termId))
            }
        }
        is Route.GradeEditor -> {
            val termId = route.termId
            if (termId == null) {
                Text("Вернитесь к списку дисциплин и выберите семестр.")
                return
            }
            val model = viewModel {
                GradeEditorViewModel(profile, services, route.courseId, termId, route.gradeId)
            }
            val state by model.state.collectAsStateWithLifecycle()
            ExpiredSession(state.error, onSessionExpired)
            DisposableEffect(model) {
                onEditor(model)
                onDispose { onEditor(null) }
            }
            LaunchedEffect(state.saved) {
                if (state.saved != null) {
                    onGradeChanged()
                    back()
                }
            }
            ErrorSnackbar(snackbar, state.pendingError, model::acknowledge)
            GradeEditorScreen(
                state, model.title, model.value, route.gradeId != null,
                model::selectStudent, model::selectDate, model::save, model::load,
            ) {
                onGradeChanged()
                back()
            }
        }
        Route.Diary -> WithTerm(services, onSessionExpired, snackbar) { term ->
            val model = viewModel<ResourceViewModel<Map<Course, List<Grade>>>>(key = "diary/${term.id}") {
                ResourceViewModel { LoadDiary(services.grades)(term.id) }
            }
            val state by model.state.collectAsStateWithLifecycle()
            ExpiredSession(state.error, onSessionExpired)
            ErrorSnackbar(snackbar, state.pendingError, model::acknowledge)
            DiaryScreen(state, model::reload) { open(Route.DiaryCourse(it.id, term.id)) }
        }
        is Route.DiaryCourse -> {
            val model = viewModel<ResourceViewModel<Map<Course, List<Grade>>>> {
                ResourceViewModel { LoadDiary(services.grades)(route.termId) }
            }
            val state by model.state.collectAsStateWithLifecycle()
            ExpiredSession(state.error, onSessionExpired)
            ErrorSnackbar(snackbar, state.pendingError, model::acknowledge)
            DiaryCourseScreen(state, route.courseId, model::reload)
        }
    }
}

@Composable
private fun ExpiredSession(error: AppError?, onExpire: () -> Unit) {
    LaunchedEffect(error) { if (error == AppError.Unauthenticated) onExpire() }
}

@Composable
private fun WithTerm(
    services: FeatureServices,
    onExpire: () -> Unit,
    snackbar: SnackbarHostState,
    content: @Composable (Term) -> Unit,
) {
    val model = viewModel<ResourceViewModel<List<Term>>>(key = "terms") {
        ResourceViewModel { services.academic.terms() }
    }
    val state by model.state.collectAsStateWithLifecycle()
    ExpiredSession(state.error, onExpire)
    ErrorSnackbar(snackbar, state.pendingError, model::acknowledge)
    TermSelector(state, services.time.today(), model::reload, content)
}

@Composable
private fun CourseDestination(termId: String, services: FeatureServices, onExpire: () -> Unit, snackbar: SnackbarHostState, open: (Course) -> Unit) {
    val model = viewModel<ResourceViewModel<List<Course>>>(key = "courses/$termId") {
        ResourceViewModel { services.academic.courses(termId) }
    }
    val state by model.state.collectAsStateWithLifecycle()
    ExpiredSession(state.error, onExpire)
    ErrorSnackbar(snackbar, state.pendingError, model::acknowledge)
    CourseListScreen(state, model::reload, open)
}

private suspend fun loadGradebook(services: FeatureServices, id: String): AppResult<Gradebook> {
    val students = when (val result = services.grades.students(id)) {
        is AppResult.Failure -> return result
        is AppResult.Success -> result.value
    }
    return when (val result = services.grades.list(id)) {
        is AppResult.Failure -> result
        is AppResult.Success -> AppResult.Success(Gradebook(students, result.value))
    }
}
