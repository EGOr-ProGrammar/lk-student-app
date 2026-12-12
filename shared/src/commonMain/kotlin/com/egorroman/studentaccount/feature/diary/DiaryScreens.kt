package com.egorroman.studentaccount.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.egorroman.studentaccount.design.Tokens
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.feature.ResourceContent
import com.egorroman.studentaccount.feature.ResourceState
import kotlinx.datetime.LocalDate
import com.egorroman.studentaccount.design.components.PickerField
import studentaccount.shared.generated.resources.*
import com.egorroman.studentaccount.feature.schedule.readableDate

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
            Box {
                PickerField("Семестр", term?.name ?: "Выбрать семестр", Res.drawable.symbol_arrow_forward,
                    onClick = { expanded = true })
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    for (choice in terms) {
                        DropdownMenuItem(text = { Text(choice.name) }, onClick = {
                            selectedId = choice.id
                            expanded = false
                        })
                    }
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
        LazyColumn {
            items(courses.entries.toList(), key = { it.key.id }) { (course, grades) ->
                ListItem(
                    headlineContent = { Text(course.subject.name) },
                    supportingContent = { Text(if (grades.isEmpty()) "Пока без оценок" else "Оценок: ${grades.size}") },
                    modifier = Modifier.clickable { open(course) },
                )
            }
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
            LazyColumn {
                items(entry.value.sortedByDescending { it.data.date }, key = { it.id }) { grade ->
                    ListItem(
                        headlineContent = { Text(grade.data.title) },
                        supportingContent = { Text(grade.data.date.readableDate()) },
                        trailingContent = { Text(grade.data.value, style = MaterialTheme.typography.titleLarge) },
                    )
                }
        }
        }
    }
}
