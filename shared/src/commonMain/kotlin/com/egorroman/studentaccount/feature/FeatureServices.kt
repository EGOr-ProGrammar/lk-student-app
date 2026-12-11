package com.egorroman.studentaccount.feature

import com.egorroman.studentaccount.data.local.ScheduleCache
import com.egorroman.studentaccount.data.local.ScheduleDao
import com.egorroman.studentaccount.data.local.SchedulePreferences
import com.egorroman.studentaccount.domain.repository.*
import com.egorroman.studentaccount.platform.CampusTime

class FeatureServices(
    val auth: AuthRepository,
    val profiles: ProfileRepository,
    val academic: AcademicRepository,
    val attendance: AttendanceRepository,
    val grades: GradesRepository,
    val sessions: SessionStore,
    val schedule: ScheduleDao,
    val scheduleCache: ScheduleCache,
    val preferences: SchedulePreferences,
    val time: CampusTime,
)
