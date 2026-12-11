package com.egorroman.studentaccount

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class StorageSmokeTest {
    @Test
    fun bundledDriverReadsWhatItWrites() {
        BundledSQLiteDriver().open(":memory:").use { connection ->
            connection.prepare("CREATE TABLE probe (value TEXT NOT NULL)").use { it.step() }
            connection.prepare("INSERT INTO probe VALUES ('week')").use { it.step() }
            connection.prepare("SELECT value FROM probe").use { statement ->
                statement.step()
                assertEquals("week", statement.getText(0))
            }
        }
    }

    @Test
    fun preferencesReadWhatTheyWrite() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = java.nio.file.Files.createTempDirectory(context.cacheDir.toPath(), "preferences").toFile()
        val key = stringPreferencesKey("schedule_mode")
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(directory, "test.preferences_pb")
        }

        store.edit { it[key] = "week" }

        assertEquals("week", store.data.first()[key])
    }
}