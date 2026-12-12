package com.egorroman.studentaccount.feature.schedule

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.egorroman.studentaccount.data.local.ScheduleLessonEntity
import com.egorroman.studentaccount.data.local.ScheduleMode
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.policy.SchedulePolicy
import com.egorroman.studentaccount.domain.result.AppResult
import com.egorroman.studentaccount.feature.FeatureServices
import com.egorroman.studentaccount.feature.ResourceState
import com.egorroman.studentaccount.feature.PendingUiError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.*

private data class ScheduleSelection(val date: LocalDate, val mode: ScheduleMode, val revision: Int)

data class ScheduleUiState(
    val date: LocalDate,
    val mode: ScheduleMode = ScheduleMode.Day,
    val rows: List<ScheduleLessonEntity> = emptyList(),
    val fetchedAt: Long? = null,
    val request: ResourceState<Unit> = ResourceState(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModel(private val profile: Profile, private val services: FeatureServices) : ViewModel() {
    private var date by mutableStateOf(services.time.today())
    private var revision by mutableIntStateOf(0)
    private var previousSelection: ScheduleSelection? = null
    private var modeOverride by mutableStateOf<ScheduleMode?>(null)
    private val selection = combine(
        snapshotFlow { Triple(date, revision, modeOverride) },
        services.preferences.observe(profile.id),
    ) { (day, reload, override), stored -> ScheduleSelection(day, override ?: stored, reload) }

    private val acknowledged = MutableStateFlow<PendingUiError?>(null)
    val state = selection.flatMapLatest { selected ->
        val range = SchedulePolicy.range(selected.date, selected.mode == ScheduleMode.Week)
        val from = range.from.toString()
        val to = range.to.toString()
        channelFlow {
            send(ScheduleUiState(selected.date, selected.mode))
            val request = MutableStateFlow(ResourceState<Unit>())
            launch {
                combine(
                    services.schedule.observeLessons(profile.id, from, to),
                    services.schedule.observeDays(profile.id, from, to),
                    request,
                    acknowledged,
                ) { lessons, days, result, handled ->
                    ScheduleUiState(selected.date, selected.mode, lessons, days.minOfOrNull { it.lastFetchedAt },
                        if (handled == null) result else result.acknowledge(handled))
                }.collect { send(it) }
            }
            val days = services.schedule.observeDays(profile.id, from, to).first()
            val previous = previousSelection
            previousSelection = selected
            val shouldForce = previous == null || previous == selected || previous.revision != selected.revision
            if (!shouldForce && services.scheduleCache.isFresh(days, range)) {
                request.value = ResourceState(Unit, loading = false)
                return@channelFlow
            }
            val ticket = services.scheduleCache.begin(profile.id, range)
            when (val result = services.academic.lessons(range)) {
                is AppResult.Success -> {
                    services.scheduleCache.save(ticket, result.value)
                    request.value = ResourceState(Unit, loading = false)
                }
                is AppResult.Failure -> request.value = ResourceState(loading = false, error = result.error)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScheduleUiState(date))

    fun selectDate(value: LocalDate) { date = value }
    fun today() { date = services.time.today() }
    fun shift(direction: Int) {
        date = date.plus(direction * if (state.value.mode == ScheduleMode.Week) 7 else 1, DateTimeUnit.DAY)
    }
    fun acknowledge(message: PendingUiError) {
        acknowledged.value = message
    }

    fun reload() { revision++ }
    fun setMode(value: ScheduleMode) {
        modeOverride = value
        viewModelScope.launch { services.preferences.set(profile.id, value) }
    }
}
