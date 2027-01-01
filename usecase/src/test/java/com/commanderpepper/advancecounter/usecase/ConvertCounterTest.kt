package com.commanderpepper.advancecounter.usecase

import com.commanderpepper.advancecounter.model.database.Counter
import com.commanderpepper.advancecounter.model.repo.CounterRepo
import com.commanderpepper.advancecounter.model.ui.AddCounterState
import com.commanderpepper.advancecounter.model.ui.CounterItemUIState
import org.junit.Assert.assertEquals
import org.junit.Test

/** Every field has a different value, so a mix-up between two of them fails. */
class ConvertCounterTest {
    private val counter = Counter(
        id = 11, name = "Rounds", value = 12, step = 13, threshold = 14,
        upperThreshold = 15, lowerThreshold = 16, parentId = 17, relationship = 18
    )
    private val counterRepo = CounterRepo(
        id = 11, name = "Rounds", value = 12, step = 13, threshold = 14,
        upperThreshold = 15, lowerThreshold = 16, parentId = 17, relationship = 18
    )

    @Test
    fun `database counter to repository counter`() {
        assertEquals(counterRepo, ConvertCounterToCounterRepoUseCase()(counter))
    }

    @Test
    fun `repository counter to database counter`() {
        assertEquals(counter, ConvertCounterRepoToCounterUseCase()(counterRepo))
    }

    @Test
    fun `repository counter to list item`() {
        assertEquals(
            CounterItemUIState(
                id = 11, name = "Rounds", value = "12", step = "13", lowerThreshold = "16",
                upperThreshold = "15", threshold = "14", relationship = 18
            ),
            ConvertCounterRepoToCounterItemUIStateUseCase()(counterRepo)
        )
    }

    @Test
    fun `new counter gets its thresholds around the starting value`() {
        assertEquals(
            CounterRepo(
                id = 0, name = "New", value = -10, step = 2, threshold = 3,
                upperThreshold = -7, lowerThreshold = -13, parentId = 5, relationship = 2
            ),
            ConvertAddCounterStateToCounterRepoUseCase()(
                AddCounterState(name = "New", value = -10, step = 2, threshold = 3, relationship = 2),
                parentId = 5
            )
        )
    }
}
