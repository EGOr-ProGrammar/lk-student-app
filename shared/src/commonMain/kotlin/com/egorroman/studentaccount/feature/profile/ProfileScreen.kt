package com.egorroman.studentaccount.feature.profile

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.egorroman.studentaccount.domain.model.Profile

@Composable
fun ProfileScreen(profile: Profile) {
    Text(profile.fullName, style = MaterialTheme.typography.headlineMedium)
    Text(when (profile.role) {
        com.egorroman.studentaccount.domain.model.Role.Student -> "Студент"
        com.egorroman.studentaccount.domain.model.Role.Staff -> "Преподаватель"
        com.egorroman.studentaccount.domain.model.Role.Admin -> "Администратор"
    }, style = MaterialTheme.typography.titleMedium)
    profile.group?.let { Text("Группа: ${it.name}") }
    profile.year?.let { Text("Курс: $it") }
}
