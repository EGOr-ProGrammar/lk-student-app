package com.egorroman.studentaccount.feature

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

@Composable
internal fun UiMessageEffect(host: SnackbarHostState, id: Long, text: String, onShown: (Long) -> Unit) {
    val acknowledge by rememberUpdatedState(onShown)
    LaunchedEffect(host, id) {
        host.showSnackbar(text)
        acknowledge(id)
    }
}
