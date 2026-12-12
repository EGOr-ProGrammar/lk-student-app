package com.egorroman.studentaccount.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.feature.ResourceContent
import com.egorroman.studentaccount.feature.ResourceState
import kotlinx.datetime.LocalDate

@Composable
fun TermSelector(
    state: ResourceState<List<Term>>,
    today: LocalDate,
    reload: () -> Unit,
    content: @Composable (Term) -> Unit,
) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    ResourceContent(state, reload) { terms ->
        val active = terms.filter { today in it.start..it.end }
        val term = terms.firstOrNull { it.id == selectedId } ?: active.singleOrNull()
        if (terms.isEmpty()) {
            Text("Семестры недоступны")
        } else {
            TextButton(onClick = { expanded = true }) { Text(term?.let { "Семестр · ${it.name}" } ?: "Выбрать семестр") }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                for (choice in terms) {
                    DropdownMenuItem(text = { Text(choice.name) }, onClick = {
                        selectedId = choice.id
                        expanded = false
                    })
                }
            }
            if (term != null) key(term.id) { content(term) }
        }
    }
}

@Composable
fun DiaryScreen(
    state: ResourceState<Map<Course, List<Grade>>>,
    reload: () -> Unit,
    open: (Course) -> Unit,
) {
    ResourceContent(state, reload) { courses ->
        if (courses.isEmpty()) Text("В этом семестре нет дисциплин")
        courses.forEach { (course, grades) ->
            ListItem(
                headlineContent = { Text(course.subject.name) },
                supportingContent = { Text(if (grades.isEmpty()) "Пока без оценок" else "Оценок: ${grades.size}") },
                modifier = Modifier.clickable { open(course) },
            )
        }
    }
}

@Composable
fun DiaryCourseScreen(
    state: ResourceState<Map<Course, List<Grade>>>,
    courseId: String,
    reload: () -> Unit,
) {
    ResourceContent(state, reload) { courses ->
        val entry = courses.entries.firstOrNull { it.key.id == courseId }
        if (entry == null) {
            Text("Дисциплина больше недоступна")
        } else {
            Text(entry.key.subject.name, style = MaterialTheme.typography.titleLarge)
            if (entry.value.isEmpty()) Text("Пока без оценок")
            for (grade in entry.value.sortedByDescending { it.data.date }) {
                ListItem(
                    headlineContent = { Text(grade.data.title) },
                    supportingContent = { Text(grade.data.date.toString()) },
                    trailingContent = { Text(grade.data.value, style = MaterialTheme.typography.titleLarge) },
                )
            }
        }
    }
}
