package com.egorroman.studentaccount.feature

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.domain.result.AppResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ResourceState<T>(val data: T? = null, val loading: Boolean = true, val error: AppError? = null)

class ResourceViewModel<T>(private val fetch: suspend () -> AppResult<T>) : ViewModel() {
    private val current = MutableStateFlow(ResourceState<T>())
    val state = current.asStateFlow()
    private var request: Job? = null

    init { reload() }

    fun reload() {
        request?.cancel()
        current.update { it.copy(loading = true, error = null) }
        request = viewModelScope.launch {
            when (val result = fetch()) {
                is AppResult.Success -> current.value = ResourceState(result.value, loading = false)
                is AppResult.Failure -> current.update { it.copy(loading = false, error = result.error) }
            }
        }
    }

    fun edit(transform: (T) -> T) {
        current.update { previous -> previous.copy(data = previous.data?.let(transform)) }
    }
}

fun AppError.message(): String = when (this) {
    AppError.Offline -> "Нет связи с сервером"
    AppError.Timeout -> "Сервер отвечает слишком долго"
    AppError.Unauthenticated -> "Войдите снова или проверьте логин и пароль"
    AppError.WebPortalRequired -> "Войдите в веб-панель администратора"
    AppError.Forbidden -> "У аккаунта нет доступа к этому действию"
    AppError.NotFound -> "Данные больше недоступны"
    AppError.CheckInClosed -> "Окно отметки закрыто"
    AppError.Conflict -> "Данные изменились. Обновите экран"
    AppError.InvalidResponse -> "Сервер вернул данные в неизвестном формате"
    is AppError.Validation -> "Проверьте введённые данные"
    is AppError.Server -> "Сервер недоступен ($status)"
}
