package com.commanderpepper.advancecounter.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.commanderpepper.advancecounter.data.repository.CounterRepository
import com.commanderpepper.advancecounter.data.repository.CounterRepositoryImpl
import com.commanderpepper.advancecounter.database.room.CounterDAO
import com.commanderpepper.advancecounter.database.room.CounterDatabase
import com.commanderpepper.advancecounter.model.database.Counter
import com.commanderpepper.advancecounter.usecase.ConvertCounterRepoToCounterUseCase
import com.commanderpepper.advancecounter.usecase.ConvertCounterToCounterRepoUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Counters stay in step when the user leaves the screen, uses two screens, or edits and deletes during a count. */
@RunWith(AndroidJUnit4::class)
class InterruptedCountingTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(), CounterDatabase::class.java
    ).build()
    private val counterDAO = database.counterDao()
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun repositoryOn(dao: CounterDAO = counterDAO): CounterRepository = CounterRepositoryImpl(
        dao, ConvertCounterToCounterRepoUseCase(), ConvertCounterRepoToCounterUseCase(),
        { block -> database.withTransaction { block() } }, applicationScope
    )

    @After
    fun closeDatabase() {
        applicationScope.cancel()
        database.close()
    }

    private suspend fun insert(name: String, threshold: Long, parentId: Long? = null) = counterDAO.insertCounter(
        Counter(name = name, value = 0, step = 1, threshold = threshold, upperThreshold = threshold, lowerThreshold = -threshold, parentId = parentId)
    )

    private suspend fun values(vararg ids: Long) = ids.map { counterDAO.getCounter(it)?.value }

    private suspend fun waitForApplicationScope() = applicationScope.coroutineContext.job.children.toList().joinAll()

    @Test
    fun leavingTheScreenDuringACountStillFinishesIt() = runTest {
        insert("Parent", threshold = 1)
        insert("Child A", threshold = 9, parentId = 1)
        insert("Child B", threshold = 9, parentId = 1)
        val screen = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        // The screen goes away as soon as the first child has been written
        val repository = repositoryOn(object : CounterDAO by counterDAO {
            override suspend fun updateCounter(counter: Counter) {
                counterDAO.updateCounter(counter)
                screen.cancel()
            }
        })

        screen.launch { repository.incrementCounter(1) }.join()
        waitForApplicationScope()

        assertEquals(listOf(1L, 1L, 1L), values(1, 2, 3))
    }

    @Test
    fun aCountThatFailsPartWayChangesNothing() = runTest {
        insert("Parent", threshold = 1)
        insert("Child A", threshold = 9, parentId = 1)
        insert("Child B", threshold = 9, parentId = 1)
        val repository = repositoryOn(object : CounterDAO by counterDAO {
            override suspend fun updateCounter(counter: Counter) {
                check(counter.name != "Child B") { "stopped" }
                counterDAO.updateCounter(counter)
            }
        })

        val result = runCatching { repository.incrementCounter(1) }

        assertTrue(result.exceptionOrNull() is IllegalStateException)
        assertEquals(listOf(0L, 0L, 0L), values(1, 2, 3))
    }

    @Test
    fun countsFromTwoRepositoriesAllArrive() = runTest {
        insert("Parent", threshold = 1000)
        val repositories = listOf(repositoryOn(), repositoryOn())

        coroutineScope {
            repeat(200) { repositories.forEach { launch(Dispatchers.Default) { it.incrementCounter(1) } } }
        }

        assertEquals(listOf(400L), values(1))
    }

    @Test
    fun editsDuringACountAreKept() = runTest {
        insert("Parent", threshold = 1000)
        val repository = repositoryOn()

        repeat(50) { round ->
            coroutineScope {
                repeat(2) { launch(Dispatchers.Default) { repository.incrementCounter(1) } }
                launch(Dispatchers.Default) { repository.editCounter(1, "Edit $round", 1, 500, 1000) }
            }
            assertEquals("Edit $round", counterDAO.getCounter(1)!!.name)
        }
    }

    @Test
    fun aDeletedCounterIsLeftAlone() = runTest {
        insert("Deleted", threshold = 1)
        insert("Other", threshold = 1)
        val repository = repositoryOn()
        repository.deleteCounter(1)

        repository.incrementCounter(1)
        repository.decrementCounter(1)
        repository.editCounter(1, "Back", 1, 5, 1)
        repository.deleteCounter(1)

        assertEquals(listOf(null, 0L), values(1, 2))
    }
}
