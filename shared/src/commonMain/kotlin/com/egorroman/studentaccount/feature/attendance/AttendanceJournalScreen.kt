package com.egorroman.studentaccount.feature.attendance

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.egorroman.studentaccount.design.Tokens
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
    val messages: List<PendingUiError> = emptyList(),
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

    fun acknowledge(message: PendingUiError) {
        current.update { it.copy(resource = it.resource.acknowledge(message), messages = it.messages - message) }
    }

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
                    is AppResult.Failure -> current.update { it.copy(
                        failures = it.failures + (studentId to result.error),
                        messages = it.messages + PendingUiError(result.error, row.person.name),
                    ) }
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
        LazyColumn(verticalArrangement = Arrangement.spacedBy(Tokens.small)) {
            items(rows, key = { it.person.id }) { row ->
                val id = row.person.id
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(Tokens.gap),
                        verticalArrangement = Arrangement.spacedBy(Tokens.small),
                    ) {
                        Text(row.person.name, style = MaterialTheme.typography.titleMedium)
                        Text(row.status.label(), style = MaterialTheme.typography.labelMedium)
                        if (id in state.pending) LinearProgressIndicator(Modifier.fillMaxWidth())
                        val choices = listOf(AttendanceStatus.Present, AttendanceStatus.Absent)
                        val enabled = !state.resource.loading && id !in state.pending
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            if (maxWidth < 400.dp && LocalDensity.current.fontScale >= 1.6f) {
                                Column {
                                    choices.forEach { status ->
                                        FilterChip(
                                            selected = row.status == status,
                                            onClick = { onStatus(id, status) },
                                            enabled = enabled,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = Tokens.touch),
                                            label = { Text(status.label()) },
                                        )
                                    }
                                }
                            } else {
                                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                    choices.forEachIndexed { index, status ->
                                        SegmentedButton(
                                            selected = row.status == status,
                                            onClick = { onStatus(id, status) },
                                            enabled = enabled,
                                            shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                                            label = { Text(status.label()) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
