package com.egorroman.studentaccount.navigation

import androidx.navigation3.runtime.NavKey
import com.egorroman.studentaccount.domain.model.Role
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {
    @Serializable data object Login : Route
    @Serializable data object Schedule : Route
    @Serializable data object Profile : Route
    @Serializable data object Diary : Route
    @Serializable data object Courses : Route
    @Serializable data class Lesson(val id: String, val date: String) : Route
    @Serializable data class AttendanceJournal(val lessonId: String, val date: String) : Route
    @Serializable data class DiaryCourse(val courseId: String, val termId: String) : Route
    @Serializable data class Gradebook(val courseId: String, val termId: String? = null) : Route
    @Serializable data class GradeEditor(val courseId: String, val gradeId: String? = null, val termId: String? = null) : Route
}

fun roleTabs(role: Role?): List<Route> = when (role) {
    Role.Student -> listOf(Route.Schedule, Route.Diary, Route.Profile)
    Role.Staff -> listOf(Route.Schedule, Route.Courses, Route.Profile)
    else -> emptyList()
}

fun canOpen(role: Role?, route: Route): Boolean = when (route) {
    Route.Login -> roleTabs(role).isEmpty()
    Route.Schedule, Route.Profile, is Route.Lesson -> roleTabs(role).isNotEmpty()
    Route.Diary, is Route.DiaryCourse -> role == Role.Student
    Route.Courses, is Route.Gradebook, is Route.GradeEditor, is Route.AttendanceJournal -> role == Role.Staff
}
