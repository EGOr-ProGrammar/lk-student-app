package com.egorroman.studentaccount

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

@Entity
data class StorageProbe(@PrimaryKey val value: String)

@Dao
interface StorageProbeDao {
    @Insert
    suspend fun insert(probe: StorageProbe)

    @Query("SELECT value FROM StorageProbe")
    suspend fun read(): String
}

@Database(entities = [StorageProbe::class], version = 1, exportSchema = false)
abstract class StorageProbeDatabase : RoomDatabase() {
    abstract fun probes(): StorageProbeDao
}

class StorageSmokeTest {
    @Test
    fun generatedDaoReadsWhatItWrites() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder<StorageProbeDatabase>(context)
            .setDriver(BundledSQLiteDriver())
            .build()
        try {
            database.probes().insert(StorageProbe("week"))
            assertEquals("week", database.probes().read())
        } finally {
            database.close()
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