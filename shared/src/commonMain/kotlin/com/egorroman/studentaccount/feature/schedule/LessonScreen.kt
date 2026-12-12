package com.egorroman.studentaccount.feature.schedule

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.egorroman.studentaccount.design.Tokens
import com.egorroman.studentaccount.design.components.AppButton
import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.policy.AttendancePolicy
import com.egorroman.studentaccount.feature.*

@Composable
fun LessonScreen(
    resource: ResourceState<Lesson>,
    profile: Profile,
    busy: Boolean,
    error: String?,
    onReload: () -> Unit,
    onCheckIn: () -> Unit,
    onJournal: () -> Unit,
) {
    ResourceContent(resource, onReload) { lesson ->
        Text(lesson.course.subject.name, style = MaterialTheme.typography.headlineMedium)
        Text("${campusClock(lesson.startsAt.toString())}–${campusClock(lesson.endsAt.toString())}")
        Text(lesson.place)
        Text(lesson.course.teacher.name)
        when (profile.role) {
            Role.Student -> {
                Text(lesson.myAttendance?.status?.label() ?: "Без отметки")
                if (!resource.loading && resource.error == null && AttendancePolicy.canCheckIn(profile, lesson)) {
                    AppButton("Отметиться", onCheckIn, busy = busy)
                }
            }
            Role.Staff -> AppButton("Журнал пары", onJournal)
            Role.Admin -> Unit
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

fun AttendanceStatus.label(): String = when (this) {
    AttendanceStatus.Present -> "Присутствует"
    AttendanceStatus.Absent -> "Отсутствует"
    AttendanceStatus.Unmarked -> "Без отметки"
}
