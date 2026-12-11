package com.egorroman.studentaccount.feature.schedule

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.egorroman.studentaccount.data.local.ScheduleLessonEntity
import com.egorroman.studentaccount.data.local.ScheduleMode
import com.egorroman.studentaccount.design.components.AppIconAction
import com.egorroman.studentaccount.design.components.LessonCard
import com.egorroman.studentaccount.feature.ResourceContent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import studentaccount.shared.generated.resources.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    state: ScheduleUiState,
    onMode: (ScheduleMode) -> Unit,
    onShift: (Int) -> Unit,
    onDate: (LocalDate) -> Unit,
    onToday: () -> Unit,
    onRefresh: () -> Unit,
    onLesson: (ScheduleLessonEntity) -> Unit,
) {
    var showDate by remember { mutableStateOf(false) }
    val modes = ScheduleMode.entries
    SingleChoiceSegmentedButtonRow {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == state.mode,
                onClick = { onMode(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                label = { Text(if (mode == ScheduleMode.Day) "День" else "Неделя") },
            )
        }
    }
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        AppIconAction(Res.drawable.symbol_arrow_back, "Предыдущий период", { onShift(-1) })
        TextButton(onClick = { showDate = true }) { Text(state.date.toString()) }
        AppIconAction(Res.drawable.symbol_arrow_forward, "Следующий период", { onShift(1) })
        AppIconAction(Res.drawable.symbol_today, "Сегодня", onToday)
        AppIconAction(Res.drawable.symbol_refresh, "Обновить расписание", onRefresh, !state.request.loading)
    }
    if (showDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = state.date.toEpochDays().toLong() * 86_400_000)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { onDate(LocalDate.fromEpochDays((it / 86_400_000).toInt())) }
                    showDate = false
                }) { Text("Выбрать") }
            },
        ) { DatePicker(picker) }
    }
    ResourceContent(state.request, onRefresh) {}
    if (state.request.error != null && state.fetchedAt != null) {
        val time = Instant.fromEpochMilliseconds(state.fetchedAt).toLocalDateTime(TimeZone.of("Europe/Moscow"))
        Text("Последнее обновление: ${time.date} ${clockTime(time.hour, time.minute)}")
    }
    if (state.rows.isEmpty() && state.request.data != null) Text("Занятий нет")
    for ((day, lessons) in state.rows.groupBy { it.campusDate }.toSortedMap()) {
        if (state.mode == ScheduleMode.Week) Text(day, style = MaterialTheme.typography.titleLarge)
        lessons.sortedBy { Instant.parse(it.startsAt) }.forEachIndexed { index, row ->
            LessonCard(
                row.subject, "${campusClock(row.startsAt)}–${campusClock(row.endsAt)}", row.place, row.teacher,
                featured = state.mode == ScheduleMode.Day && index == 0,
            ) { onLesson(row) }
        }
    }
}

internal fun campusClock(timestamp: String): String {
    val time = Instant.parse(timestamp).toLocalDateTime(TimeZone.of("Europe/Moscow"))
    return clockTime(time.hour, time.minute)
}

private fun clockTime(hour: Int, minute: Int): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
