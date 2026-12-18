package com.egorroman.studentaccount

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.feature.ErrorSnackbar
import com.egorroman.studentaccount.feature.PendingUiError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

@OptIn(ExperimentalTestApi::class)
class SnackbarStateTest {
    @Test
    fun identicalFailuresAreAcknowledgedIndividually() = runComposeUiTest {
        val first = PendingUiError(AppError.Offline)
        val second = PendingUiError(AppError.Offline)
        val host = SnackbarHostState()
        val acknowledged = mutableListOf<PendingUiError>()
        var queue by mutableStateOf(listOf(first, second))
        var screenTitle by mutableStateOf("Расписание")
        setContent {
            Text(screenTitle)
            SnackbarHost(host)
            ErrorSnackbar(host, queue.firstOrNull()) { message ->
                acknowledged += message
                queue = queue - message
            }
        }

        val text = "Нет связи с сервером"
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(text).assertIsDisplayed()
        val current = runOnIdle {
            val showing = requireNotNull(host.currentSnackbarData)
            screenTitle = "Занятие"
            showing
        }
        onNodeWithText("Занятие").assertIsDisplayed()
        runOnIdle {
            assertSame(current, host.currentSnackbarData)
            requireNotNull(host.currentSnackbarData).dismiss()
        }
        waitUntil(timeoutMillis = 5_000) { runOnIdle { acknowledged.size == 1 } }
        waitUntil(timeoutMillis = 5_000) { runOnIdle { host.currentSnackbarData != null } }
        runOnIdle {
            assertSame(first, acknowledged.single())
            assertSame(second, queue.single())
            host.currentSnackbarData?.dismiss()
        }
        waitUntil(timeoutMillis = 5_000) { runOnIdle { queue.isEmpty() } }
        runOnIdle { assertEquals(listOf(first, second), acknowledged) }
    }
}
