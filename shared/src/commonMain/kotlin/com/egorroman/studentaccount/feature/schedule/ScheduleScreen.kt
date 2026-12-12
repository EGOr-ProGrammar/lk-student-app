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
import kotlin.time.Clock
import kotlinx.coroutines.delay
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
    currentTime: () -> Instant = { Clock.System.now() },
    onLesson: (ScheduleLessonEntity) -> Unit,
) {
    var showDate by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(currentTime()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = currentTime()
            delay(15_000)
        }
    }
    val today = now.toLocalDateTime(TimeZone.of("Europe/Moscow")).date
    val featured = if (state.date == today && state.mode == ScheduleMode.Day) {
        state.rows.filter { Instant.parse(it.endsAt) > now }.minByOrNull { Instant.parse(it.startsAt) }
    } else null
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
        TextButton(onClick = { showDate = true }) { Text(state.date.readableDate(), modifier = Modifier.padding(horizontal = com.egorroman.studentaccount.design.Tokens.small)) }
        AppIconAction(Res.drawable.symbol_arrow_forward, "Следующий период", { onShift(1) })
    }
    Row {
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
        lessons.sortedBy { Instant.parse(it.startsAt) }.forEach { row ->
            if (row == featured) {
                Text(if (Instant.parse(row.startsAt) <= now) "Сейчас" else "Следующая",
                    style = MaterialTheme.typography.labelLarge)
            }
            LessonCard(
                row.subject, "${campusClock(row.startsAt)}–${campusClock(row.endsAt)}", row.place, row.teacher,
                featured = row == featured,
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

internal fun LocalDate.readableDate(): String {
    val months = listOf("января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря")
    return "$day ${months[month.ordinal]}"
}
