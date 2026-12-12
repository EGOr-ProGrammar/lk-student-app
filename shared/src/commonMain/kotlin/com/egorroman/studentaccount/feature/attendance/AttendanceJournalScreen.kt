package com.egorroman.studentaccount.feature.attendance

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.result.*
import com.egorroman.studentaccount.domain.usecase.CorrectAttendance
import com.egorroman.studentaccount.feature.*
import com.egorroman.studentaccount.feature.schedule.findLesson
import com.egorroman.studentaccount.feature.schedule.label
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AttendanceJournalState(
    val resource: ResourceState<List<Attendance>> = ResourceState(),
    val pending: Set<String> = emptySet(),
    val failures: Map<String, AppError> = emptyMap(),
)

class AttendanceJournalViewModel(
    private val profile: Profile,
    private val services: FeatureServices,
    private val lessonId: String,
    private val date: String,
) : ViewModel() {
    private val current = MutableStateFlow(AttendanceJournalState())
    val state = current.asStateFlow()
    private val correct = CorrectAttendance(services.attendance)
    private var lesson: Lesson? = null

    init { load() }

    fun load() {
        if (state.value.pending.isNotEmpty()) return
        current.update { it.copy(resource = it.resource.copy(loading = true, error = null)) }
        viewModelScope.launch {
            val result = when (val selected = findLesson(services, lessonId, date)) {
                is AppResult.Failure -> selected
                is AppResult.Success -> {
                    lesson = selected.value
                    services.attendance.list(lessonId)
                }
            }
            current.update {
                it.copy(resource = when (result) {
                    is AppResult.Success -> ResourceState(result.value, false)
                    is AppResult.Failure -> ResourceState(loading = false, error = result.error)
                })
            }
        }
    }

    fun mark(studentId: String, status: AttendanceStatus) {
        val selected = lesson ?: return
        val resource = state.value.resource
        val row = resource.data?.firstOrNull { it.person.id == studentId } ?: return
        if (resource.loading || resource.error != null || row.status == status || studentId in state.value.pending) return
        current.update { it.copy(pending = it.pending + studentId, failures = it.failures - studentId) }
        viewModelScope.launch {
            try {
                when (val result = correct(profile, selected, studentId, status)) {
                    is AppResult.Success -> current.update { state ->
                        val rows = state.resource.data.orEmpty().map { if (it.person.id == studentId) result.value else it }
                        state.copy(resource = state.resource.copy(data = rows))
                    }
                    is AppResult.Failure -> current.update { it.copy(failures = it.failures + (studentId to result.error)) }
                }
            } finally {
                current.update { it.copy(pending = it.pending - studentId) }
            }
        }
    }
}

@Composable
fun AttendanceJournalScreen(
    state: AttendanceJournalState,
    onReload: () -> Unit,
    onStatus: (String, AttendanceStatus) -> Unit,
) {
    ResourceContent(state.resource, onReload) { rows ->
        if (rows.isEmpty()) Text("В журнале пока нет студентов")
        for (row in rows) {
            val id = row.person.id
            OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(com.egorroman.studentaccount.design.Tokens.gap)) {
            Text(row.person.name, style = MaterialTheme.typography.titleMedium)
            if (id in state.pending) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(row.status.label(), style = MaterialTheme.typography.labelMedium)
            val choices = listOf(AttendanceStatus.Present, AttendanceStatus.Absent)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                choices.forEachIndexed { index, status ->
                    SegmentedButton(
                        selected = row.status == status,
                        onClick = { onStatus(id, status) },
                        enabled = !state.resource.loading && id !in state.pending,
                        shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                        label = { Text(status.label()) },
                    )
                }
            }
            state.failures[id]?.let { Text(it.message(), color = MaterialTheme.colorScheme.error) }
            }
            }
        }
    }
}
