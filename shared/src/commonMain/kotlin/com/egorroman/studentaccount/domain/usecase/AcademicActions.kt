package com.egorroman.studentaccount.domain.usecase

import com.egorroman.studentaccount.domain.model.*
import com.egorroman.studentaccount.domain.policy.*
import com.egorroman.studentaccount.domain.repository.*
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.domain.result.AppResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.datetime.LocalDate

class SignIn(
    private val auth: AuthRepository,
    private val profiles: ProfileRepository,
    private val sessions: SessionStore,
) {
    suspend operator fun invoke(identifier: String, password: String): AppResult<Profile> {
        val fields = CredentialsPolicy.invalidFields(identifier, password)
        if (fields.isNotEmpty()) return AppResult.Failure(AppError.Validation(fields.associateWith { "invalid" }))
        val session = when (val result = auth.login(identifier, password)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        sessions.replace(session)
        return resolveProfile()
    }

    suspend fun resolveProfile(): AppResult<Profile> {
        val result = profiles.get()
        if (result is AppResult.Success && result.value.role == Role.Admin) {
            val session = sessions.read()
            try {
                if (session != null) auth.logout(session.refreshToken)
            } finally {
                sessions.replace(null)
            }
            return AppResult.Failure(AppError.WebPortalRequired)
        }
        return result
    }
}

class LoadSchedule(private val repository: AcademicRepository) {
    suspend operator fun invoke(date: LocalDate, week: Boolean): AppResult<List<Lesson>> =
        when (val result = repository.lessons(SchedulePolicy.range(date, week))) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(result.value.sortedBy { it.startsAt })
        }
}

class CheckIn(private val repository: AttendanceRepository) {
    private val request = Mutex()

    suspend operator fun invoke(profile: Profile, lesson: Lesson): AppResult<Attendance> {
        if (!AttendancePolicy.canCheckIn(profile, lesson)) return AppResult.Failure(AppError.Forbidden)
        if (!request.tryLock()) return AppResult.Failure(AppError.Conflict)
        return try {
            repository.checkIn(lesson.id)
        } finally {
            request.unlock()
        }
    }
}

class CorrectAttendance(private val repository: AttendanceRepository) {
    suspend operator fun invoke(
        profile: Profile, lesson: Lesson, studentId: String, status: AttendanceStatus,
    ): AppResult<Attendance> {
        if (!AttendancePolicy.canCorrect(profile, lesson, status)) return AppResult.Failure(AppError.Forbidden)
        return repository.update(lesson.id, studentId, status)
    }
}

class SaveGrade(private val repository: GradesRepository) {
    suspend operator fun invoke(
        profile: Profile, course: Course, input: GradeInput, students: List<Ref>, existing: Grade?,
    ): AppResult<Grade> {
        if (!GradePolicy.canManage(profile, course)) return AppResult.Failure(AppError.Forbidden)
        if (existing != null && (existing.courseId != course.id || existing.data.studentId != input.studentId)) {
            return AppResult.Failure(AppError.Conflict)
        }
        val invalid = GradePolicy.invalidFields(input, students)
        if (invalid.isNotEmpty()) return AppResult.Failure(AppError.Validation(invalid.associateWith { "invalid" }))
        return if (existing == null) repository.create(course.id, input)
        else repository.update(course.id, existing.id, input)
    }
}

class LoadDiary(private val repository: GradesRepository) {
    suspend operator fun invoke(termId: String): AppResult<Map<Course, List<Grade>>> =
        when (val result = repository.diary(termId)) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val grades = result.value.grades.groupBy(Grade::courseId)
                AppResult.Success(result.value.courses.associateWith { grades[it.id].orEmpty() })
            }
        }
}
