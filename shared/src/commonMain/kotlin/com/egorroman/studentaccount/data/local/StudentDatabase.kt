package com.egorroman.studentaccount.data.local

import androidx.room3.*
import kotlinx.coroutines.flow.Flow

@Entity(primaryKeys = ["profileId", "campusDate"])
data class ScheduleDayEntity(val profileId: String, val campusDate: String, val lastFetchedAt: Long)

@Entity(
    primaryKeys = ["profileId", "lessonId"],
    indices = [Index("profileId", "campusDate")],
)
data class ScheduleLessonEntity(
    val profileId: String,
    val lessonId: String,
    val campusDate: String,
    val courseId: String,
    val subject: String,
    val teacher: String,
    val groupName: String,
    val startsAt: String,
    val endsAt: String,
    val place: String,
)

@Dao
abstract class ScheduleDao {
    @Query("SELECT * FROM ScheduleLessonEntity WHERE profileId = :owner AND campusDate BETWEEN :from AND :to ORDER BY startsAt")
    abstract fun observeLessons(owner: String, from: String, to: String): Flow<List<ScheduleLessonEntity>>

    @Query("SELECT * FROM ScheduleDayEntity WHERE profileId = :owner AND campusDate BETWEEN :from AND :to")
    abstract fun observeDays(owner: String, from: String, to: String): Flow<List<ScheduleDayEntity>>

    @Query("DELETE FROM ScheduleLessonEntity WHERE profileId = :owner AND campusDate BETWEEN :from AND :to")
    protected abstract suspend fun deleteLessons(owner: String, from: String, to: String)

    @Query("DELETE FROM ScheduleDayEntity WHERE profileId = :owner")
    protected abstract suspend fun deleteDays(owner: String)

    @Query("SELECT * FROM ScheduleDayEntity WHERE profileId = :owner")
    abstract suspend fun days(owner: String): List<ScheduleDayEntity>

    @Query("DELETE FROM ScheduleDayEntity WHERE profileId = :owner AND campusDate = :date")
    protected abstract suspend fun deleteDayRow(owner: String, date: String)

    @Transaction
    open suspend fun deleteDay(owner: String, date: String) {
        deleteLessons(owner, date, date)
        deleteDayRow(owner, date)
    }

    @Upsert protected abstract suspend fun upsertDays(rows: List<ScheduleDayEntity>)
    @Upsert protected abstract suspend fun upsertLessons(rows: List<ScheduleLessonEntity>)

    @Transaction
    open suspend fun replaceRange(
        owner: String, days: List<ScheduleDayEntity>, lessons: List<ScheduleLessonEntity>,
    ) {
        require(days.isNotEmpty() && days.all { it.profileId == owner })
        val dates = days.map { it.campusDate }.toSet()
        require(lessons.all { it.profileId == owner && it.campusDate in dates })
        for (date in dates) deleteLessons(owner, date, date)
        upsertDays(days)
        upsertLessons(lessons)
    }

    @Transaction
    open suspend fun clear(owner: String) {
        deleteLessons(owner, "0000-01-01", "9999-12-31")
        deleteDays(owner)
    }
}

@Database(entities = [ScheduleDayEntity::class, ScheduleLessonEntity::class], version = 1)
@ConstructedBy(StudentDatabaseConstructor::class)
abstract class StudentDatabase : RoomDatabase() {
    abstract fun schedule(): ScheduleDao
}

@Suppress("KotlinNoActualForExpect")
expect object StudentDatabaseConstructor : RoomDatabaseConstructor<StudentDatabase>
