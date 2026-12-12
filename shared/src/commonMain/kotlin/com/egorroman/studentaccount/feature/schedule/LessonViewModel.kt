package com.egorroman.studentaccount.feature.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.result.*
import com.egorroman.studentaccount.domain.usecase.CheckIn
import com.egorroman.studentaccount.feature.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

suspend fun findLesson(services: FeatureServices, id: String, date: String): AppResult<Lesson> {
    val day = LocalDate.parse(date)
    return when (val result = services.academic.lessons(DateRange(day, day))) {
        is AppResult.Failure -> result
        is AppResult.Success -> result.value.firstOrNull { it.id == id }?.let { AppResult.Success(it) }
            ?: AppResult.Failure(AppError.NotFound)
    }
}

data class LessonUiState(
    val resource: ResourceState<Lesson> = ResourceState(),
    val saving: Boolean = false,
    val writeError: AppError? = null,
    val writeMessage: PendingUiError? = null,
)

class LessonViewModel(
    private val profile: Profile,
    private val services: FeatureServices,
    private val id: String,
    private val date: String,
) : ViewModel() {
    private val current = MutableStateFlow(LessonUiState())
    val state = current.asStateFlow()
    private val checkIn = CheckIn(services.attendance)

    init { load() }

    fun acknowledge(message: PendingUiError) {
        current.update {
            it.copy(resource = it.resource.acknowledge(message), writeMessage = it.writeMessage.takeUnless { pending -> pending === message })
        }
    }

    fun load() {
        if (state.value.saving) return
        current.update { it.copy(resource = it.resource.copy(loading = true, error = null)) }
        viewModelScope.launch { fetch() }
    }

    private suspend fun fetch() {
        when (val result = findLesson(services, id, date)) {
            is AppResult.Success -> current.update { it.copy(resource = ResourceState(result.value, loading = false)) }
            is AppResult.Failure -> current.update { it.copy(resource = ResourceState(loading = false, error = result.error)) }
        }
    }

    fun checkIn() {
        val lesson = state.value.resource.data ?: return
        if (state.value.saving || state.value.resource.loading || state.value.resource.error != null) return
        current.update { it.copy(saving = true, writeError = null, writeMessage = null) }
        viewModelScope.launch {
            try {
                when (val result = checkIn(profile, lesson)) {
                    is AppResult.Success -> current.update {
                        it.copy(resource = ResourceState(lesson.copy(myAttendance = result.value, canCheckIn = false), false))
                    }
                    is AppResult.Failure -> {
                        current.update { it.copy(writeError = result.error, writeMessage = PendingUiError(result.error)) }
                        if (result.error == AppError.CheckInClosed || result.error == AppError.Conflict) fetch()
                    }
                }
            } finally {
                current.update { it.copy(saving = false) }
            }
        }
    }
}
