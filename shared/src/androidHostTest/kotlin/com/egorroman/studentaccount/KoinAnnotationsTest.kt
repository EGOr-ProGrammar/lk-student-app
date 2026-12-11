package com.egorroman.studentaccount

import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.context.stopKoin
import org.koin.plugin.module.dsl.startKoin
import kotlin.test.Test
import kotlin.test.assertEquals

data class TestBinding(val value: String)

@Module
class TestModule {
    @Single
    fun binding(): TestBinding = TestBinding("wired")
}

@KoinApplication(modules = [TestModule::class])
class TestGraph

class KoinAnnotationsTest {
    @Test
    fun resolvesBinding() {
        val application = startKoin<TestGraph>()
        try {
            assertEquals("wired", application.koin.get<TestBinding>().value)
        } finally {
            stopKoin()
        }
    }
}