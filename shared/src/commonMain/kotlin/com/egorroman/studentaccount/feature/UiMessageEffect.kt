package com.egorroman.studentaccount.feature

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.egorroman.studentaccount.domain.result.AppError

@Composable
internal fun <T : Any> UiMessageEffect(host: SnackbarHostState, id: T, text: String, onShown: (T) -> Unit) {
    val acknowledge by rememberUpdatedState(onShown)
    LaunchedEffect(host, id) {
        host.showSnackbar(text, withDismissAction = true, duration = SnackbarDuration.Long)
        acknowledge(id)
    }
}

@Composable
internal fun ErrorSnackbar(host: SnackbarHostState, message: PendingUiError?, acknowledge: (PendingUiError) -> Unit) {
    if (message == null || message.error == AppError.Unauthenticated) return
    val text = message.context?.let { "$it. ${message.error.message()}" } ?: message.error.message()
    UiMessageEffect(host, message, text, acknowledge)
}
