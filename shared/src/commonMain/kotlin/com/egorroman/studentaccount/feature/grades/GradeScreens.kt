package com.egorroman.studentaccount.feature.grades

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.egorroman.studentaccount.design.components.AppButton
import com.egorroman.studentaccount.design.components.AppTextField
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.feature.ResourceContent
import com.egorroman.studentaccount.feature.ResourceState
import com.egorroman.studentaccount.feature.message
import kotlinx.datetime.LocalDate
import com.egorroman.studentaccount.feature.schedule.readableDate

@Composable
fun CourseListScreen(state: ResourceState<List<Course>>, reload: () -> Unit, open: (Course) -> Unit) {
    ResourceContent(state, reload) { courses ->
        if (courses.isEmpty()) Text("Назначений на этот семестр нет")
        for (course in courses) {
            ListItem(
                headlineContent = { Text(course.subject.name) },
                supportingContent = { Text(course.group.name) },
                modifier = Modifier.clickable { open(course) },
            )
        }
    }
}

data class Gradebook(val students: List<Ref>, val grades: List<Grade>)

@Composable
fun GradebookScreen(state: ResourceState<Gradebook>, reload: () -> Unit, edit: (Grade?) -> Unit) {
    ResourceContent(state, reload) { book ->
        AppButton("Добавить оценку", { edit(null) })
        if (book.students.isEmpty()) Text("В дисциплине пока нет студентов")
        for (student in book.students) {
            Text(student.name, style = MaterialTheme.typography.titleMedium)
            val grades = book.grades.filter { it.data.studentId == student.id }
            if (grades.isEmpty()) Text("Оценок нет")
            for (grade in grades) {
                ListItem(
                    headlineContent = { Text(grade.data.title) },
                    supportingContent = { Text(grade.data.date.toString()) },
                    trailingContent = { Text(grade.data.value) },
                    modifier = Modifier.clickable { edit(grade) },
                )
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
    val fields = (state.error as? AppError.Validation)?.fields.orEmpty()
    if (state.loading) LinearProgressIndicator()
    state.error?.let { Text(it.message(), color = MaterialTheme.colorScheme.error) }
    if (!state.ready) {
        if (!state.loading) AppButton("Загрузить снова", onLoad)
        return
    }

    val student = state.students.firstOrNull { it.id == state.studentId }
    Box {
        if (editing) Text(student?.name ?: "Студент недоступен")
        else TextButton(onClick = { studentMenu = true }, enabled = !state.saving) {
            Text(student?.name ?: "Выбрать студента")
        }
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
    TextButton(onClick = { calendar = true }, enabled = !state.saving) { Text("Дата · ${state.date.readableDate()}") }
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
        AppButton("Сохранить оценку", onSave, busy = state.saving)
    }
}

private fun String.userText(fallback: String) = if (this == "invalid") fallback else this
