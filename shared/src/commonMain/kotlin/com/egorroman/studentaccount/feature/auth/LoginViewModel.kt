package com.egorroman.studentaccount.feature.auth

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.egorroman.studentaccount.feature.FeatureServices
import com.egorroman.studentaccount.domain.model.Profile
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.domain.result.AppResult
import com.egorroman.studentaccount.domain.usecase.SignIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LoginUiState(
    val profile: Profile? = null,
    val busy: Boolean = true,
    val retryProfile: Boolean = false,
    val error: AppError? = null,
    val messageId: Long? = null,
)

class LoginViewModel(private val services: FeatureServices) : ViewModel() {
    val identifier = TextFieldState()
    val password = TextFieldState()
    private var busy by mutableStateOf(true)
    private var retryProfile by mutableStateOf(false)
    private val result = MutableStateFlow<AppResult<Profile>?>(null)
    private val signIn = SignIn(services.auth, services.profiles, services.sessions)
    private var nextMessageId = 0L
    private var messageId by mutableStateOf<Long?>(null)
    val state = combine(result, snapshotFlow { Triple(busy, retryProfile, messageId) }) { value, flags ->
        LoginUiState(
            profile = (value as? AppResult.Success)?.value,
            busy = flags.first,
            retryProfile = flags.second,
            error = (value as? AppResult.Failure)?.error,
            messageId = flags.third,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LoginUiState())

    init {
        viewModelScope.launch {
            try {
                if (services.sessions.read() != null) resolve()
            } finally {
                busy = false
            }
        }
    }

    fun submit() {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                result.value = if (retryProfile) signIn.resolveProfile() else {
                    signIn(identifier.text.toString(), password.text.toString())
                }
                finishResolution()
            } finally {
                busy = false
            }
        }
    }

    fun messageShown(id: Long) {
        if (messageId == id) messageId = null
    }

    fun logout() {
        if (busy) return
        busy = true
        viewModelScope.launch {
            val profile = (result.value as? AppResult.Success)?.value
            try {
                val session = services.sessions.read()
                if (session != null) services.auth.logout(session.refreshToken)
            } finally {
                try {
                    services.sessions.replace(null)
                    profile?.let {
                        services.scheduleCache.clear(it.id)
                        services.preferences.clear(it.id)
                    }
                } finally {
                    retryProfile = false
                    password.clearText()
                    messageId = null
                    result.value = null
                    busy = false
                }
            }
        }
    }

    private suspend fun resolve() {
        result.value = signIn.resolveProfile()
        finishResolution()
    }

    private suspend fun finishResolution() {
        val error = (result.value as? AppResult.Failure)?.error
        messageId = if (error != null && error !is AppError.Validation) ++nextMessageId else null
        if (error == AppError.Unauthenticated) services.sessions.replace(null)
        retryProfile = error != null && services.sessions.read() != null
        if (retryProfile || result.value is AppResult.Success) password.clearText()
    }
}
