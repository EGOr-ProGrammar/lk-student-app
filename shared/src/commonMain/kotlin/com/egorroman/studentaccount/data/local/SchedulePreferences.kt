package com.egorroman.studentaccount.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.map

enum class ScheduleMode { Day, Week }

class SchedulePreferences(private val store: DataStore<Preferences>) {
    fun observe(owner: String) = store.data.map { preferences ->
        if (preferences[key(owner)] == "week") ScheduleMode.Week else ScheduleMode.Day
    }

    suspend fun set(owner: String, mode: ScheduleMode) {
        store.edit { it[key(owner)] = if (mode == ScheduleMode.Week) "week" else "day" }
    }

    suspend fun clear(owner: String) {
        store.edit { it.remove(key(owner)) }
    }

    private fun key(owner: String) = stringPreferencesKey("schedule_mode/$owner")
}
