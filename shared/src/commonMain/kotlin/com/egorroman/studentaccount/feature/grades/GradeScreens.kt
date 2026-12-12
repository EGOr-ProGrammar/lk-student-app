package com.egorroman.studentaccount.feature.grades

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.egorroman.studentaccount.design.Tokens
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.egorroman.studentaccount.design.components.AppButton
import com.egorroman.studentaccount.design.components.AppTextField
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.feature.ResourceContent
import com.egorroman.studentaccount.feature.ResourceState
import com.egorroman.studentaccount.design.components.PickerField
import studentaccount.shared.generated.resources.*
import kotlinx.datetime.LocalDate
import com.egorroman.studentaccount.feature.schedule.readableDate

@Composable
fun CourseListScreen(state: ResourceState<List<Course>>, reload: () -> Unit, open: (Course) -> Unit) {
    ResourceContent(state, reload) { courses ->
        if (courses.isEmpty()) Text("Назначений на этот семестр нет")
        LazyColumn {
            items(courses, key = { it.id }) { course ->
                ListItem(
                    headlineContent = { Text(course.subject.name) },
                    supportingContent = { Text(course.group.name) },
                    modifier = Modifier.clickable { open(course) },
                )
            }
        }
    }
}

data class Gradebook(val students: List<Ref>, val grades: List<Grade>)

@Composable
fun GradebookScreen(state: ResourceState<Gradebook>, reload: () -> Unit, edit: (Grade?) -> Unit) {
    ResourceContent(state, reload) { book ->
        AppButton("Добавить оценку", { edit(null) }, icon = Res.drawable.symbol_add)
        if (book.students.isEmpty()) Text("В дисциплине пока нет студентов")
        val byStudent = remember(book.grades) { book.grades.groupBy { it.data.studentId } }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(Tokens.small)) {
            for (student in book.students) {
                val grades = byStudent[student.id].orEmpty()
                item(key = "student/${student.id}") {
                    Text(student.name, style = MaterialTheme.typography.titleMedium)
                    if (grades.isEmpty()) Text("Оценок нет")
                }
                items(grades, key = { "grade/${it.id}" }) { grade ->
                    ListItem(
                        headlineContent = { Text(grade.data.title) },
                        supportingContent = { Text(grade.data.date.readableDate()) },
                        trailingContent = { Text(grade.data.value) },
                        modifier = Modifier.clickable { edit(grade) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeEditorScreen(
    state: GradeEditorState,
    title: TextFieldState,
    value: TextFieldState,
    editing: Boolean,
    onStudent: (String) -> Unit,
    onDate: (LocalDate) -> Unit,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    onReviewJournal: () -> Unit,
) {
    var studentMenu by remember { mutableStateOf(false) }
    var calendar by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val fields = (state.error as? AppError.Validation)?.fields.orEmpty()
    if (state.loading) LinearProgressIndicator()

    if (!state.ready) {
        if (!state.loading) AppButton("Загрузить снова", onLoad)
        return
    }

    val student = state.students.firstOrNull { it.id == state.studentId }
    Box {
        if (editing) Text(student?.name ?: "Студент недоступен")
        else PickerField("Студент", student?.name ?: "Выбрать студента", Res.drawable.symbol_person,
            onClick = { studentMenu = true }, enabled = !state.saving)
        DropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
            for (candidate in state.students) {
                DropdownMenuItem(text = { Text(candidate.name) }, onClick = {
                    onStudent(candidate.id)
                    studentMenu = false
                })
            }
        }
    }
    fields["studentId"]?.let { Text(if (it == "invalid") "Выберите студента из списка" else it) }
    AppTextField(title, "Название работы", Modifier.fillMaxWidth(), fields["title"]?.userText("Укажите название"), enabled = !state.saving)
    AppTextField(value, "Оценка", Modifier.fillMaxWidth(), fields["value"]?.userText("Укажите оценку"), enabled = !state.saving)
    PickerField("Дата", state.date.readableDate(), Res.drawable.symbol_calendar_month,
        onClick = { calendar = true }, enabled = !state.saving)
    fields["date"]?.let { Text(it) }
    if (calendar) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = state.date.toEpochDays().toLong() * 86_400_000)
        DatePickerDialog(onDismissRequest = { calendar = false }, confirmButton = {
            TextButton(onClick = {
                picker.selectedDateMillis?.let { onDate(LocalDate.fromEpochDays((it / 86_400_000).toInt())) }
                calendar = false
            }) { Text("Выбрать") }
        }) { DatePicker(picker) }
    }

    if (state.uncertain) {
        Text("Сервер мог сохранить оценку. Проверьте журнал перед повторной отправкой.")
        AppButton("Проверить журнал", onReviewJournal)
    } else {
        AppButton("Сохранить оценку", {
            focus.clearFocus()
            keyboard?.hide()
            onSave()
        }, busy = state.saving)
    }
}

private fun String.userText(fallback: String) = if (this == "invalid") fallback else this
