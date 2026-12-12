package com.egorroman.studentaccount

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.egorroman.studentaccount.design.StudentTheme
import com.egorroman.studentaccount.design.Tokens
import com.egorroman.studentaccount.design.components.*
import com.egorroman.studentaccount.domain.model.Role
import com.egorroman.studentaccount.navigation.*
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.painterResource
import studentaccount.shared.generated.resources.*

@Composable
fun App() {
    StudentTheme { DesignNavigation(role = null) }
}

@Preview
@Composable
private fun StudentShellPreview() {
    StudentTheme { DesignNavigation(Role.Student) }
}

@Preview
@Composable
private fun StaffShellPreview() {
    StudentTheme { DesignNavigation(Role.Staff) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun DesignNavigation(
    role: Role?,
    onLogout: () -> Unit = {},
    onLeaveEditor: ((() -> Unit) -> Unit)? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    content: (@Composable (Route, (Route) -> Unit, () -> Unit) -> Unit)? = null,
) {
    val tabs = roleTabs(role)
    val root = tabs.firstOrNull() ?: Route.Login
    var selected by rememberSaveable(role) { mutableIntStateOf(0) }
    var savedStacks by rememberSaveable(role) {
        mutableStateOf(Json.encodeToString(List(maxOf(1, tabs.size)) { index ->
            listOf(tabs.getOrNull(index) ?: root)
        }))
    }
    val stacks = remember(savedStacks) { Json.decodeFromString<List<List<Route>>>(savedStacks) }
    val stack = stacks[selected].filter { canOpen(role, it) }.ifEmpty { listOf(root) }
    fun setStack(routes: List<Route>) {
        savedStacks = Json.encodeToString(stacks.mapIndexed { index, value -> if (index == selected) routes else value })
    }
    fun open(route: Route) {
        if (canOpen(role, route) && route != stack.last()) setStack(stack + route)
    }
    fun back() {
        if (stack.size > 1) setStack(stack.dropLast(1))
    }

    fun leave(action: () -> Unit) {
        if (stack.last() is Route.GradeEditor && onLeaveEditor != null) onLeaveEditor(action)
        else action()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rail = maxWidth >= 600.dp
        val density = LocalDensity.current
        val keyboardVisible = WindowInsets.ime.getBottom(density) > 0
        val compactLabels = density.fontScale >= 1.6f
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState, Modifier.imePadding()) },
            topBar = {
                if (stack.last() != Route.Login) TopAppBar(
                    title = { Text(title(stack.last())) },
                    navigationIcon = {
                        if (stack.size > 1) AppIconAction(Res.drawable.symbol_arrow_back, "Назад", { leave(::back) })
                    },
                    actions = {
                        if (stack.last() == Route.Profile) {
                            AppIconAction(Res.drawable.symbol_logout, "Выйти из аккаунта", onLogout)
                        }
                    },
                )
            },
            bottomBar = {
                if (!rail && !keyboardVisible && tabs.isNotEmpty()) NavigationBar {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(selected == index, { if (selected != index) leave { selected = index } }, {
                            Icon(painterResource(tabIcon(tab)), contentDescription = null)
                        }, label = { NavigationLabel(tab, compactLabels) })
                    }
                }
            },
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
                if (rail && tabs.isNotEmpty()) NavigationRail {
                    tabs.forEachIndexed { index, tab ->
                        NavigationRailItem(selected == index, { if (selected != index) leave { selected = index } }, {
                            Icon(painterResource(tabIcon(tab)), contentDescription = null)
                        }, label = { NavigationLabel(tab, compactLabels) })
                    }
                }
                NavDisplay(
                    backStack = stack,
                    onBack = { leave(::back) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
                    sceneStrategies = listOf(rememberListDetailSceneStrategy<Route>()),
                    entryProvider = { route ->
                        val metadata = when (route) {
                            Route.Schedule, Route.Courses, Route.Diary -> ListDetailSceneStrategy.listPane()
                            is Route.Lesson, is Route.Gradebook, is Route.DiaryCourse -> ListDetailSceneStrategy.detailPane()
                            else -> emptyMap()
                        }
                        NavEntry(route, metadata = metadata) {
                            if (content == null) Destination(route, role, ::open)
                            else if (route == Route.Schedule) content(route, ::open, ::back)
                            else Column(
                                Modifier.fillMaxSize().imePadding()
                                    .then(if (route.isListRoute()) Modifier else Modifier.verticalScroll(rememberScrollState()))
                                    .padding(horizontal = if (rail) Tokens.section else Tokens.screen, vertical = Tokens.screen),
                                horizontalAlignment = if (route == Route.Login) Alignment.CenterHorizontally else Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(Tokens.gap),
                            ) { content(route, ::open, ::back) }
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Destination(route: Route, role: Role?, open: (Route) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(Tokens.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Tokens.gap),
    ) {
        when (route) {
            Route.Login -> {
                var visible by remember { mutableStateOf(false) }
                val form = Modifier.widthIn(max = 480.dp).fillMaxWidth()
                AppTextField(rememberTextFieldState(), "Логин", form)
                OutlinedSecureTextField(
                    state = remember { androidx.compose.foundation.text.input.TextFieldState() },
                    modifier = form,
                    label = { Text("Пароль") },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(Tokens.gap),
                    textObfuscationMode = if (visible) androidx.compose.foundation.text.input.TextObfuscationMode.Visible
                    else androidx.compose.foundation.text.input.TextObfuscationMode.Hidden,
                    trailingIcon = {
                        IconToggleButton(visible, { visible = it }) {
                            Icon(
                                painterResource(if (visible) Res.drawable.symbol_visibility_off else Res.drawable.symbol_visibility),
                                if (visible) "Скрыть пароль" else "Показать пароль",
                            )
                        }
                    },
                )
                Button(onClick = {}, enabled = false, modifier = form) { Text("Войти") }
            }
            Route.Schedule -> LessonCard("Методы разработки мобильных приложений", "09:05–10:40",
                "ауд. 318", "Иван Петров", true) { open(Route.Lesson("preview-lesson", "2026-12-11")) }
            Route.Courses -> AppButton("Мобильная разработка", { open(Route.Gradebook("preview-course")) })
            Route.Diary -> AppButton("Мобильная разработка", {
                open(Route.DiaryCourse("preview-course", "preview-term"))
            })
            is Route.Lesson -> if (role == Role.Staff) AppButton("Журнал пары", {
                open(Route.AttendanceJournal(route.id, route.date))
            }) else StatePane("Статус посещения")
            is Route.Gradebook -> AppButton("Добавить оценку", { open(Route.GradeEditor(route.courseId)) })
            else -> StatePane(title(route))
        }
    }
}

private fun title(route: Route): String = when (route) {
    Route.Login -> "Вход"
    Route.Schedule -> "Расписание"
    Route.Profile -> "Профиль"
    Route.Diary -> "Дневник"
    Route.Courses -> "Дисциплины"
    is Route.Lesson -> "Занятие"
    is Route.AttendanceJournal -> "Посещаемость"
    is Route.DiaryCourse, is Route.Gradebook -> "Оценки"
    is Route.GradeEditor -> "Оценка"
}

private fun tabIcon(route: Route) = when (route) {
    Route.Schedule -> Res.drawable.symbol_calendar_month
    Route.Diary -> Res.drawable.symbol_menu_book
    Route.Courses -> Res.drawable.symbol_school
    else -> Res.drawable.symbol_person
}

private fun Route.isListRoute(): Boolean = when (this) {
    Route.Schedule, Route.Courses, Route.Diary, is Route.Gradebook, is Route.DiaryCourse,
    is Route.AttendanceJournal -> true
    else -> false
}

@Composable
private fun NavigationLabel(route: Route, compact: Boolean) {
    val fullLabel = title(route)
    val visibleLabel = if (compact) when (route) {
        Route.Schedule -> "Пары"
        Route.Courses -> "Курсы"
        else -> fullLabel
    } else fullLabel
    if (fullLabel == visibleLabel) Text(fullLabel)
    else Text(visibleLabel, Modifier.clearAndSetSemantics { contentDescription = fullLabel })
}