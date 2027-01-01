package com.commanderpepper.advancecounter.ui

import com.commanderpepper.advancecounter.model.database.Counter
import com.commanderpepper.advancecounter.model.ui.AddCounterState
import com.commanderpepper.advancecounter.model.ui.CounterListUIState
import com.commanderpepper.advancecounter.model.ui.editcounter.EditCounterState
import com.commanderpepper.advancecounter.ui.parentcounters.ParentCountersViewModel
import com.commanderpepper.advancecounter.usecase.ConvertAddCounterStateToCounterRepoUseCase
import com.commanderpepper.advancecounter.usecase.ConvertCounterRepoToCounterItemUIStateUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ParentCountersViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val counterDAO = FakeCounterDAO()

    // Lazy, because viewModelScope needs the main dispatcher that the rule installs
    private val viewModel by lazy {
        ParentCountersViewModel(
            repositoryOn(counterDAO),
            ConvertCounterRepoToCounterItemUIStateUseCase(),
            ConvertAddCounterStateToCounterRepoUseCase()
        )
    }
    private val shown by lazy { viewModel.parentCounterListUIState.map { it.summary() } }

    @Test
    fun `starts as loading`() {
        assertEquals(CounterListUIState.Loading, viewModel.parentCounterListUIState.value)
    }

    @Test
    fun `asks for a counter when there are none`() = runTest {
        shown.awaitState(listOf("Message: Add a counter"))
    }

    @Test
    fun `added counters have no parent and go last`() = runTest {
        viewModel.addNewParentCounter(AddCounterState(name = "Rounds", value = 0, step = 1, threshold = 3))
        viewModel.addNewParentCounter(AddCounterState(name = "Total", value = 10, step = 5, threshold = 10, relationship = 2))

        shown.awaitState(listOf("Rounds 0 (-3 to 3)", "Total 10 (0 to 20)"))
        assertEquals(listOf(null, null), listOf(1L, 2L).map { counterDAO.getCounter(it)!!.parentId })
        assertEquals(listOf(1L, 2L), listOf(1L, 2L).map { counterDAO.getCounter(it)!!.relationship })
    }

    @Test
    fun `child counters are left out`() = runTest {
        counterDAO.insertCounter(Counter(name = "Parent"))
        counterDAO.insertCounter(Counter(name = "Child", parentId = 1))

        shown.awaitState(listOf("Parent 0 (-1 to 1)"))
    }

    @Test
    fun `plus and minus move the counter and its thresholds`() = runTest {
        viewModel.addNewParentCounter(AddCounterState(name = "Rounds", value = 0, step = 2, threshold = 3))

        repeat(2) { viewModel.plusButtonOnClick(1) }
        shown.awaitState(listOf("Rounds 4 (0 to 6)"))

        viewModel.minusButtonOnClick(1)
        shown.awaitState(listOf("Rounds 2 (0 to 6)"))
    }

    @Test
    fun `edit changes the counter`() = runTest {
        viewModel.addNewParentCounter(AddCounterState(name = "Rounds", value = 0, step = 1, threshold = 3))

        viewModel.editCounter(EditCounterState(counterId = 1, counterName = "Rounds 2", counterStep = 4, counterValue = 7, counterThreshold = 2))

        shown.awaitState(listOf("Rounds 2 7 (5 to 9)"))
        assertEquals(4L, counterDAO.getCounter(1)!!.step)
    }

    @Test
    fun `deleting the last counter brings the message back`() = runTest {
        viewModel.addNewParentCounter(AddCounterState(name = "Rounds", value = 0, step = 1, threshold = 3))
        shown.awaitState(listOf("Rounds 0 (-3 to 3)"))

        viewModel.deleteCounter(1)

        shown.awaitState(listOf("Message: Add a counter"))
    }
}
