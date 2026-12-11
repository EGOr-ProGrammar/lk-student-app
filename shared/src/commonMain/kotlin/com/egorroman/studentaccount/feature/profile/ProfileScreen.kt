package com.egorroman.studentaccount.feature.profile

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.egorroman.studentaccount.domain.model.Profile

@Composable
fun ProfileScreen(profile: Profile) {
    Text(profile.fullName, style = MaterialTheme.typography.headlineMedium)
    profile.group?.let { Text("Группа: ${it.name}") }
    profile.year?.let { Text("Курс: $it") }
}
