package com.commanderpepper.advancecounter.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.commanderpepper.advancecounter.database.room.CounterDatabase
import com.commanderpepper.advancecounter.database.room.DATABASE_NAME
import com.commanderpepper.advancecounter.model.database.Counter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Opens a database file written by the last build before the modernization (commit ba3e547), as an
 * update does on a user's phone. If this fails, the update would crash for people who have the app.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ShippedDatabaseTest {

    @Test
    fun opensAVersion1DatabaseAndKeepsItsCounters() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = context.getDatabasePath(DATABASE_NAME)
        file.parentFile!!.mkdirs()
        // Most of the data is still in the write-ahead log
        copyResource("counter", file)
        copyResource("counter-wal", File(file.path + "-wal"))

        val database = Room.databaseBuilder(context, CounterDatabase::class.java, DATABASE_NAME).build()
        try {
            val rounds = Counter(
                id = 1, name = "Rounds 2", value = 7, step = 1, threshold = 3,
                upperThreshold = 10, lowerThreshold = 4, parentId = null, relationship = 1
            )
            val wins = Counter(
                id = 3, name = "Wins", value = 0, step = 2, threshold = 2,
                upperThreshold = 2, lowerThreshold = -2, parentId = 1, relationship = 1
            )
            assertEquals(listOf(rounds, wins), database.counterDao().getCounters().first())

            // It can still be written to
            database.counterDao().updateCounter(rounds.copy(value = 8))
            assertEquals(8L, database.counterDao().getCounter(1)?.value)
        } finally {
            database.close()
        }
    }

    private fun copyResource(name: String, to: File) {
        javaClass.getResourceAsStream("/database-v1/$name")!!.use { input ->
            to.outputStream().use { input.copyTo(it) }
        }
    }
}
