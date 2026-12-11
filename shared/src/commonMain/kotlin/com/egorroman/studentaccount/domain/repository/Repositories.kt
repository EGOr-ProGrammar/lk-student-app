package com.egorroman.studentaccount.domain.repository

import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.result.AppResult

interface AuthRepository {
    suspend fun login(identifier: String, password: String): AppResult<Session>
    suspend fun refresh(refreshToken: String): AppResult<Session>
    suspend fun logout(refreshToken: String): AppResult<Unit>
}

interface ProfileRepository {
    suspend fun get(): AppResult<Profile>
}

interface AcademicRepository {
    suspend fun terms(): AppResult<List<Term>>
    suspend fun courses(termId: String): AppResult<List<Course>>
    suspend fun lessons(range: DateRange): AppResult<List<Lesson>>
}

interface AttendanceRepository {
    suspend fun checkIn(lessonId: String): AppResult<Attendance>
    suspend fun list(lessonId: String): AppResult<List<Attendance>>
    suspend fun update(lessonId: String, studentId: String, status: AttendanceStatus): AppResult<Attendance>
}

interface GradesRepository {
    suspend fun students(courseId: String): AppResult<List<Ref>>
    suspend fun list(courseId: String): AppResult<List<Grade>>
    suspend fun create(courseId: String, input: GradeInput): AppResult<Grade>
    suspend fun update(courseId: String, gradeId: String, input: GradeInput): AppResult<Grade>
    suspend fun diary(termId: String): AppResult<Diary>
}

interface SessionStore {
    suspend fun read(): Session?
    suspend fun replace(session: Session?)
    suspend fun compareAndReplace(expected: Session, replacement: Session?): Boolean
}
