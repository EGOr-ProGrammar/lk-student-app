package com.egorroman.studentaccount

import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.domain.result.AppResult
import com.egorroman.studentaccount.feature.ResourceState
import com.egorroman.studentaccount.feature.ResourceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.*
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ResourceViewModelTest {
    @Test
    fun keepsLoadedRowsDuringFailedRefreshAndAllowsRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var next: AppResult<List<String>> = AppResult.Success(listOf("Первый"))
            val model = ResourceViewModel { next }
            runCurrent()
            assertEquals(ResourceState(listOf("Первый"), false), model.state.value)

            next = AppResult.Failure(AppError.Offline)
            model.reload()
            assertEquals(ResourceState(listOf("Первый"), true), model.state.value)
            runCurrent()
            val first = requireNotNull(model.state.value.pendingError)
            assertEquals(ResourceState(listOf("Первый"), false, AppError.Offline, first), model.state.value)
            model.reload()
            runCurrent()
            val second = requireNotNull(model.state.value.pendingError)
            kotlin.test.assertNotSame(first, second)
            model.acknowledge(first)
            kotlin.test.assertSame(second, model.state.value.pendingError)
            model.acknowledge(second)
            assertEquals(ResourceState(listOf("Первый"), false, AppError.Offline, null), model.state.value)

            next = AppResult.Success(emptyList())
            model.reload()
            runCurrent()
            assertEquals(ResourceState(emptyList(), false), model.state.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun lateResponseCannotReplaceNewerRefresh() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var loads = 0
            val model = ResourceViewModel {
                if (++loads == 1) {
                    delay(1_000)
                    AppResult.Success("старый ответ")
                } else {
                    AppResult.Success("новый ответ")
                }
            }
            runCurrent()
            model.reload()
            advanceUntilIdle()
            assertEquals(ResourceState("новый ответ", false), model.state.value)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
