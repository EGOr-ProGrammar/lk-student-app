package com.egorroman.studentaccount.data.local

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

fun openStudentDatabase(context: Context): StudentDatabase =
    Room.databaseBuilder<StudentDatabase>(context, context.getDatabasePath("student-account.db").absolutePath)
        .setDriver(BundledSQLiteDriver())
        .build()

fun openSchedulePreferences(context: Context): SchedulePreferences =
    SchedulePreferences(PreferenceDataStoreFactory.create { context.filesDir.resolve("schedule.preferences_pb") })
