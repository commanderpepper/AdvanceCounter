package com.commanderpepper.advancecounter.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.commanderpepper.advancecounter.data.repository.CounterRepository
import com.commanderpepper.advancecounter.data.repository.CounterRepositoryImpl
import com.commanderpepper.advancecounter.database.room.CounterDAO
import com.commanderpepper.advancecounter.database.room.CounterDatabase
import com.commanderpepper.advancecounter.model.repo.CounterRepo
import com.commanderpepper.advancecounter.usecase.ConvertCounterRepoToCounterUseCase
import com.commanderpepper.advancecounter.usecase.ConvertCounterToCounterRepoUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class CounterRepositoryWithRoomTest {
    private lateinit var counterDAO: CounterDAO
    private lateinit var database: CounterDatabase
    private lateinit var counterRepository: CounterRepository

    @Before
    fun createResources() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            CounterDatabase::class.java
        ).build()
        counterDAO = database.counterDao()
        counterRepository = CounterRepositoryImpl(counterDAO, ConvertCounterToCounterRepoUseCase(), ConvertCounterRepoToCounterUseCase(),
            { block -> database.withTransaction { block() } }, CoroutineScope(Dispatchers.Default))
    }

    @After
    @Throws(IOException::class)
    fun closeResources() {
        database.close()
    }

    // Starts the counts at the same time, as quick taps do, and returns when all of them have finished
    private suspend fun waitForCounting(block: CoroutineScope.() -> Unit) = coroutineScope { block() }

    @Test
    fun insertMultipleCountersGetFlowCheckFlow() = runTest {
        val counterRepoList = List<CounterRepo>(3){
            CounterRepo(
                id = 0,
                name = "Counter Repo $it",
                value = 0,
                step = 1,
                threshold = 2,
                upperThreshold = 1,
                lowerThreshold = 1,
                null,
                relationship = 1
            )
        }
        counterRepoList.forEach {
            counterRepository.insertCounter(it)
        }
        val parents = counterRepository.getParentCounters()
        parents.test {
            Assert.assertEquals(3, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun insertCounterEditCounterCheckCounter() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Counter Repo",
                value = 0,
                step = 1,
                threshold = 2,
                upperThreshold = 1,
                lowerThreshold = 1,
                null,
                relationship = 1
            )
        )
        counterRepository.editCounter(1L, "Test", 1, 1, 2)
        val updatedCounter = counterRepository.getCounter(1L)
        Assert.assertEquals("Test", updatedCounter.name)
    }

    @Test
    fun insertCountersDeleteOneCounterCheckForOneCounter() = runTest {
        repeat(2){
            counterRepository.insertCounter(
                CounterRepo(
                    id = 0,
                    name = "Counter Repo",
                    value = 0,
                    step = 1,
                    threshold = 2,
                    upperThreshold = 1,
                    lowerThreshold = 1,
                    null,
                    relationship = 1
                )
            )
        }
        val beforeCounterList = counterRepository.getParentCounters()
        beforeCounterList.test {
            Assert.assertEquals(2, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
        counterRepository.deleteCounter(1L)
        val afterCounterList = counterRepository.getParentCounters()
        afterCounterList.test {
            Assert.assertEquals(1, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun insertCountersWithChildDeleteOneParentCheckForNoCounters() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Counter Repo",
                value = 0,
                step = 1,
                threshold = 2,
                upperThreshold = 1,
                lowerThreshold = 1,
                null,
                relationship = 1
            )
        )

        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Counter Repo",
                value = 0,
                step = 1,
                threshold = 2,
                upperThreshold = 1,
                lowerThreshold = 1,
                1,
                relationship = 1
            )
        )

        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Counter Repo",
                value = 0,
                step = 1,
                threshold = 2,
                upperThreshold = 1,
                lowerThreshold = 1,
                1,
                relationship = 1
            )
        )

        val beforeCounterParentList = counterRepository.getParentCounters()
        beforeCounterParentList.test {
            Assert.assertEquals(1, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
        val beforeChildrenList = counterRepository.getChildCounters(1L)
        beforeChildrenList.test {
            Assert.assertEquals(2, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }

        counterRepository.deleteCounter(1L)

        val afterCounterParentList = counterRepository.getParentCounters()
        afterCounterParentList.test {
            Assert.assertTrue(awaitItem().isNullOrEmpty())
            cancelAndIgnoreRemainingEvents()
        }
        val afterChildrenList = counterRepository.getChildCounters(1L)
        afterChildrenList.test {
            Assert.assertTrue(awaitItem().isNullOrEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun insertOneCounterGetCounterRepoFlow() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Counter Repo",
                value = 0,
                step = 1,
                threshold = 2,
                upperThreshold = 1,
                lowerThreshold = 1,
                null,
                relationship = 1
            )
        )
        val returnedCounter = counterRepository.getCounterFlow(1)
        returnedCounter.test {
            Assert.assertEquals("Counter Repo", awaitItem().name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun insertCounterAssertCounterFromRoomIsTheSame() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0L,
                name = "Test",
                value = 1L,
                parentId = null,
                step = 1,
                threshold = 10L,
                upperThreshold = 10L,
                lowerThreshold = -10L,
                relationship = 1
            )
        )
        val counterRepo = counterRepository.getCounter(1L)
        Assert.assertEquals("Test", counterRepo.name)
    }

    @Test
    fun insertCounterIncrementTenTimeCheckValueIsCorrect() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0L,
                name = "Test",
                value = 0L,
                parentId = null,
                step = 1,
                threshold = 10L,
                upperThreshold = 10L,
                lowerThreshold = -10L,
                relationship = 1
            )
        )
        waitForCounting {
            repeat(10) { launch { counterRepository.incrementCounter(1L) } }
        }

        Assert.assertEquals(10L, counterRepository.getCounter(1L).value)
    }

    @Test
    fun insertCounterWhereStepIsLargerThanThresholdIncrementThenCheckThreshold() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0L,
                name = "Test",
                value = 0L,
                parentId = null,
                step = 5,
                threshold = 2L,
                upperThreshold = 2L,
                lowerThreshold = -2L,
                relationship = 1
            )
        )
        waitForCounting { launch { counterRepository.incrementCounter(1L) } }
        Assert.assertEquals(6L, counterRepository.getCounter(1L).upperThreshold)
        Assert.assertEquals(2L, counterRepository.getCounter(1L).lowerThreshold)
    }

    @Test
    fun insertCounterWhereStepIsLargerThanThresholdDecrementThenCheckThreshold() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0L,
                name = "Test",
                value = 0L,
                parentId = null,
                step = 5,
                threshold = 2L,
                upperThreshold = 2L,
                lowerThreshold = -2L,
                relationship = 1
            )
        )
        waitForCounting { launch { counterRepository.decrementCounter(1L) } }
        Assert.assertEquals(-6L, counterRepository.getCounter(1L).lowerThreshold)
        Assert.assertEquals(-2L, counterRepository.getCounter(1L).upperThreshold)
    }

    @Test
    fun insertCounterWhereStepIsSmallerThanThresholdThenIncrementThenCheckThreshold() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0L,
                name = "Test",
                value = 0L,
                parentId = null,
                step = 1,
                threshold = 2L,
                upperThreshold = 2L,
                lowerThreshold = -2L,
                relationship = 1
            )
        )
        waitForCounting { launch { counterRepository.incrementCounter(1L) } }
        Assert.assertEquals(2L, counterRepository.getCounter(1L).upperThreshold)
        Assert.assertEquals(-2L, counterRepository.getCounter(1L).lowerThreshold)
    }

    @Test
    fun insertCounterWhereStepIsSmallerThanThresholdThenDecrementThenCheckThreshold() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0L,
                name = "Test",
                value = 0L,
                parentId = null,
                step = 1,
                threshold = 2L,
                upperThreshold = 2L,
                lowerThreshold = -2L,
                relationship = 1
            )
        )
        waitForCounting { launch { counterRepository.decrementCounter(1L) } }
        Assert.assertEquals(2L, counterRepository.getCounter(1L).upperThreshold)
        Assert.assertEquals(-2L, counterRepository.getCounter(1L).lowerThreshold)
    }

    @Test
    fun insertCounterWhereStepIsSmallerThanThresholdThenIncrementFiveTimesCheckThreshold() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0L,
                name = "Test",
                value = 0L,
                parentId = null,
                step = 1,
                threshold = 5L,
                upperThreshold = 5L,
                lowerThreshold = -5L,
                relationship = 1
            )
        )
        waitForCounting {
            repeat(5) { launch { counterRepository.incrementCounter(1L) } }
        }
        Assert.assertEquals(10L, counterRepository.getCounter(1L).upperThreshold)
        Assert.assertEquals(0L, counterRepository.getCounter(1L).lowerThreshold)
    }

    @Test
    fun insertCounterWhereStepIsSmallerThanThresholdThenDecrementFiveTimesCheckThreshold() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0L,
                name = "Test",
                value = 0L,
                parentId = null,
                step = 1,
                threshold = 5L,
                upperThreshold = 5L,
                lowerThreshold = -5L,
                relationship = 1
            )
        )
        waitForCounting {
            repeat(5) { launch { counterRepository.decrementCounter(1L) } }
        }
        Assert.assertEquals(0L, counterRepository.getCounter(1L).upperThreshold)
        Assert.assertEquals(-10L, counterRepository.getCounter(1L).lowerThreshold)
    }

    @Test
    fun insertNoCountersGetCountersCheckForNoCounters() = runTest {
        val counterFlow = counterRepository.getParentCounters()
        counterFlow.test {
            Assert.assertEquals(0, awaitItem().size)
        }
    }

    @Test
    fun insertParentCounterAndChildCounterThenIncrementParentViaChildCheckForCorrectValue() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Parent Counter Repo",
                value = 0,
                step = 2,
                threshold = 1,
                upperThreshold = 1,
                lowerThreshold = -1,
                null,
                relationship = 1
            )
        )
        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Counter Repo",
                value = 0,
                step = 2,
                threshold = 1,
                upperThreshold = 1,
                lowerThreshold = -1,
                parentId = 1,
                relationship = 2
            )
        )

        waitForCounting { launch { counterRepository.incrementCounter(2) } }

        val childCounter = counterRepository.getCounter(2L)
        val parentCounter = counterRepository.getCounter(1L)


        Assert.assertEquals(2, childCounter.value)
        Assert.assertEquals(4, parentCounter.value)
    }

    @Test
    fun insertMultipleCountersThenIncrementLeafChildCheckParentsHaveCorrectValues() = runTest {
        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Parent Counter Repo",
                value = 0,
                step = 2,
                threshold = 1,
                upperThreshold = 1,
                lowerThreshold = -1,
                null,
                relationship = 1
            )
        )
        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Child Counter",
                value = 0,
                step = 2,
                threshold = 1,
                upperThreshold = 1,
                lowerThreshold = -1,
                parentId = 1,
                relationship = 2
            )
        )
        counterRepository.insertCounter(
            CounterRepo(
                id = 0,
                name = "Child Counter Leaf",
                value = 0,
                step = 2,
                threshold = 1,
                upperThreshold = 1,
                lowerThreshold = -1,
                parentId = 2,
                relationship = 2
            )
        )

        waitForCounting { launch { counterRepository.incrementCounter(3L) } }

        val parentCounter = counterRepository.getCounter(1L)
        val childCounterMiddle = counterRepository.getCounter(2L)
        val childCounterLeaf = counterRepository.getCounter(3L)

        Assert.assertEquals(2, childCounterLeaf.value)
        Assert.assertEquals(4, childCounterMiddle.value)
        Assert.assertEquals(8, parentCounter.value)
    }

    private suspend fun insert(name: String, step: Long, threshold: Long, parentId: Long? = null, relationship: Long = 1) =
        counterRepository.insertCounter(
            CounterRepo(
                id = 0, name = name, value = 0, step = step, threshold = threshold,
                upperThreshold = threshold, lowerThreshold = -threshold, parentId = parentId, relationship = relationship
            )
        )

    private suspend fun value(id: Long) = counterRepository.getCounter(id).value

    @Test
    fun parentMovesEveryChildOnceForEachThresholdItCrosses() = runTest {
        insert("Parent", step = 5, threshold = 2)
        insert("Child A", step = 1, threshold = 10, parentId = 1)
        insert("Child B", step = 3, threshold = 10, parentId = 1)

        waitForCounting { launch { counterRepository.incrementCounter(1L) } }

        // 5 crosses 2 and 4, so each child moves twice
        Assert.assertEquals(listOf(5L, 2L, 6L), listOf(value(1), value(2), value(3)))

        waitForCounting { launch { counterRepository.decrementCounter(1L) } }

        // From 5 back to 0 reaches the lower thresholds 2 and 0
        Assert.assertEquals(listOf(0L, 0L, 0L), listOf(value(1), value(2), value(3)))
    }

    @Test
    fun parentMovesGrandchildrenThroughItsChildren() = runTest {
        insert("Parent", step = 1, threshold = 1)
        insert("Child", step = 1, threshold = 1, parentId = 1)
        insert("Grandchild", step = 1, threshold = 1, parentId = 2)

        waitForCounting { repeat(3) { launch { counterRepository.incrementCounter(1L) } } }

        Assert.assertEquals(listOf(3L, 3L, 3L), listOf(value(1), value(2), value(3)))
    }

    @Test
    fun parentLeavesChildrenAloneBelowTheThreshold() = runTest {
        insert("Parent", step = 1, threshold = 3)
        insert("Child", step = 1, threshold = 1, parentId = 1)

        waitForCounting { repeat(2) { launch { counterRepository.incrementCounter(1L) } } }

        Assert.assertEquals(listOf(2L, 0L), listOf(value(1), value(2)))
    }

    @Test
    fun childMovesParentDownAndLeavesItsSiblingAlone() = runTest {
        insert("Parent", step = 10, threshold = 100, relationship = 2)
        insert("Child", step = 5, threshold = 5, parentId = 1, relationship = 2)
        insert("Sibling", step = 5, threshold = 5, parentId = 1, relationship = 2)

        waitForCounting { launch { counterRepository.decrementCounter(2L) } }

        Assert.assertEquals(listOf(-10L, -5L, 0L), listOf(value(1), value(2), value(3)))
    }

    @Test
    fun editReplacesTheValuesAndMovesTheThresholdsAroundTheNewValue() = runTest {
        insert("Parent", step = 1, threshold = 1)
        insert("Counter", step = 1, threshold = 3, parentId = 1, relationship = 2)

        counterRepository.editCounter(2L, newCounterName = "Edited", newCounterStep = 4, newCounterValue = 7, newCounterThreshold = 5)

        Assert.assertEquals(
            CounterRepo(
                id = 2, name = "Edited", value = 7, step = 4, threshold = 5,
                upperThreshold = 12, lowerThreshold = 2, parentId = 1, relationship = 2
            ),
            counterRepository.getCounter(2L)
        )
    }

    @Test
    fun deleteAlsoDeletesGrandchildrenAndKeepsOtherCounters() = runTest {
        insert("Parent", step = 1, threshold = 1)
        insert("Child", step = 1, threshold = 1, parentId = 1)
        insert("Grandchild", step = 1, threshold = 1, parentId = 2)
        insert("Other parent", step = 1, threshold = 1)

        counterRepository.deleteCounter(1L)

        Assert.assertEquals(listOf<Long?>(null, null, null, 4L), (1L..4L).map { counterDAO.getCounter(it)?.id })
    }
}
