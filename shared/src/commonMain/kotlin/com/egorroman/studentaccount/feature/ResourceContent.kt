package com.egorroman.studentaccount.feature

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import com.egorroman.studentaccount.design.components.AppIconAction
import studentaccount.shared.generated.resources.Res
import studentaccount.shared.generated.resources.symbol_refresh

@Composable
fun <T> ResourceContent(
    state: ResourceState<T>,
    reload: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    if (state.loading) LinearProgressIndicator()
    state.error?.let { error ->
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(error.message(), color = MaterialTheme.colorScheme.error)
            AppIconAction(Res.drawable.symbol_refresh, "Повторить загрузку", reload)
        }
    }
    state.data?.let { content(it) }
}
