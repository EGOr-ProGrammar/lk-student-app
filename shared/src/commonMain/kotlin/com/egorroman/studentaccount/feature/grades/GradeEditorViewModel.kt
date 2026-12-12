package com.egorroman.studentaccount.feature.grades

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.result.*
import com.egorroman.studentaccount.domain.usecase.SaveGrade
import com.egorroman.studentaccount.feature.FeatureServices
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

import com.egorroman.studentaccount.feature.PendingUiError

data class GradeEditorState(
    val students: List<Ref> = emptyList(),
    val studentId: String? = null,
    val date: LocalDate,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val uncertain: Boolean = false,
    val ready: Boolean = false,
    val error: AppError? = null,
    val pendingError: PendingUiError? = null,
    val saved: Grade? = null,
)

class GradeEditorViewModel(
    private val profile: Profile,
    private val services: FeatureServices,
    private val courseId: String,
    private val termId: String,
    private val gradeId: String?,
) : ViewModel() {
    val title = TextFieldState()
    val value = TextFieldState()
    private var studentId by mutableStateOf<String?>(null)
    private val initialDate = services.time.today()
    private var date by mutableStateOf(initialDate)
    private var original: Grade? = null
    private var course: Course? = null
    private val current = MutableStateFlow(GradeEditorState(date = date))
    val state = combine(current, snapshotFlow { studentId to date }) { model, input ->
        model.copy(studentId = input.first, date = input.second)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, current.value)

    init { load() }

    fun selectStudent(id: String) {
        if (gradeId == null && !current.value.saving) studentId = id
    }

    fun selectDate(value: LocalDate) { if (!current.value.saving) date = value }

    fun acknowledge(message: PendingUiError) {
        current.update { if (it.pendingError === message) it.copy(pendingError = null) else it }
    }

    fun load() {
        if (current.value.saving || current.value.ready) return
        current.update { it.copy(loading = true, error = null, pendingError = null) }
        viewModelScope.launch {
            when (val result = loadEditorData()) {
                is AppResult.Failure -> current.update { it.copy(loading = false, error = result.error, pendingError = PendingUiError(result.error)) }
                is AppResult.Success -> current.update { it.copy(loading = false, ready = true, students = result.value) }
            }
        }
    }

    private suspend fun loadEditorData(): AppResult<List<Ref>> {
        course = when (val result = services.academic.courses(termId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value.firstOrNull { it.id == courseId }
                ?: return AppResult.Failure(AppError.NotFound)
        }
        if (gradeId != null) {
            val existing = when (val result = services.grades.list(courseId)) {
                is AppResult.Failure -> return result
                is AppResult.Success -> result.value.firstOrNull { it.id == gradeId }
                    ?: return AppResult.Failure(AppError.NotFound)
            }
            original = existing
            studentId = existing.data.studentId
            date = existing.data.date
            title.edit { replace(0, length, existing.data.title) }
            value.edit { replace(0, length, existing.data.value) }
        }
        return services.grades.students(courseId)
    }

    fun hasChanges(): Boolean {
        val existing = original?.data
        return title.text.toString() != existing?.title.orEmpty() ||
            value.text.toString() != existing?.value.orEmpty() ||
            studentId != existing?.studentId || date != (existing?.date ?: initialDate)
    }

    fun save() {
        val assignment = course ?: return
        val before = current.value
        if (!before.ready || before.saving || before.uncertain || before.saved != null) return
        val input = GradeInput(studentId.orEmpty(), title.text.toString(), value.text.toString(), date)
        current.update { it.copy(saving = true, error = null, pendingError = null) }
        viewModelScope.launch {
            when (val result = SaveGrade(services.grades)(profile, assignment, input, before.students, original)) {
                is AppResult.Success -> current.update { it.copy(saving = false, saved = result.value) }
                is AppResult.Failure -> current.update {
                    it.copy(
                        saving = false,
                        error = result.error,
                        pendingError = result.error.takeUnless { it is AppError.Validation }?.let(::PendingUiError),
                        uncertain = original == null && (result.error == AppError.Timeout || result.error == AppError.Offline),
                    )
                }
            }
        }
    }
}
