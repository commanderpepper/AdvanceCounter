package com.commanderpepper.advancecounter.ui

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.commanderpepper.advancecounter.model.database.Counter
import com.commanderpepper.advancecounter.model.ui.AddCounterState
import com.commanderpepper.advancecounter.model.ui.CounterListUIState
import com.commanderpepper.advancecounter.model.ui.editcounter.EditCounterState
import com.commanderpepper.advancecounter.ui.counterdetails.CounterDetailsViewModel
import com.commanderpepper.advancecounter.usecase.ConvertAddCounterStateToCounterRepoUseCase
import com.commanderpepper.advancecounter.usecase.ConvertCounterRepoToCounterItemUIStateUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Reading the route from SavedStateHandle needs Android classes
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class CounterDetailsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val counterDAO = FakeCounterDAO()

    private fun viewModelFor(counterId: Long) = CounterDetailsViewModel(
        repositoryOn(counterDAO),
        SavedStateHandle(mapOf("counterId" to counterId)),
        ConvertCounterRepoToCounterItemUIStateUseCase(),
        ConvertAddCounterStateToCounterRepoUseCase()
    )

    private fun CounterDetailsViewModel.parentShown() = parentCounter.map { "${it.name} ${it.value}" }
    private fun CounterDetailsViewModel.childrenShown() = childCounterListUIState.map { it.summary() }

    private suspend fun insertParent(relationship: Long) = counterDAO.insertCounter(
        Counter(name = "Parent", value = 0, step = 1, threshold = 2, upperThreshold = 2, lowerThreshold = -2, relationship = relationship)
    )

    @Test
    fun `starts as loading, with a blank parent`() = runTest {
        insertParent(relationship = 1)
        val viewModel = viewModelFor(1)

        assertEquals(CounterListUIState.Loading, viewModel.childCounterListUIState.value)
        assertEquals("", viewModel.parentCounter.value.name)
    }

    @Test
    fun `shows the parent, and asks for a child when there are none`() = runTest {
        insertParent(relationship = 1)
        val viewModel = viewModelFor(1)

        viewModel.parentShown().awaitState("Parent 0")
        viewModel.childrenShown().awaitState(listOf("Message: Add a child counter"))
    }

    @Test
    fun `added children belong to this parent only`() = runTest {
        insertParent(relationship = 1)
        insertParent(relationship = 1)

        viewModelFor(2).addCounter(AddCounterState(name = "Wins", value = 5, step = 1, threshold = 2))

        viewModelFor(2).childrenShown().awaitState(listOf("Wins 5 (3 to 7)"))
        viewModelFor(1).childrenShown().awaitState(listOf("Message: Add a child counter"))
        assertEquals(2L, counterDAO.getCounter(3)!!.parentId)
    }

    @Test
    fun `parent reaching its threshold moves the child`() = runTest {
        insertParent(relationship = 1)
        val viewModel = viewModelFor(1)
        viewModel.addCounter(AddCounterState(name = "Wins", value = 0, step = 3, threshold = 10))

        repeat(2) { viewModel.plusButtonOnClick(1) }

        viewModel.parentShown().awaitState("Parent 2")
        viewModel.childrenShown().awaitState(listOf("Wins 3 (-10 to 10)"))
    }

    @Test
    fun `child reaching its threshold moves the parent`() = runTest {
        insertParent(relationship = 2)
        val viewModel = viewModelFor(1)
        viewModel.addCounter(AddCounterState(name = "Part", value = 0, step = 5, threshold = 5, relationship = 2))

        viewModel.minusButtonOnClick(2)

        viewModel.childrenShown().awaitState(listOf("Part -5 (-10 to 0)"))
        viewModel.parentShown().awaitState("Parent -1")
    }

    @Test
    fun `edit and delete change the child`() = runTest {
        insertParent(relationship = 1)
        val viewModel = viewModelFor(1)
        viewModel.addCounter(AddCounterState(name = "Wins", value = 0, step = 1, threshold = 2))

        viewModel.editCounter(EditCounterState(counterId = 2, counterName = "Losses", counterStep = 1, counterValue = 9, counterThreshold = 4))
        viewModel.childrenShown().awaitState(listOf("Losses 9 (5 to 13)"))

        viewModel.deleteCounter(2)
        viewModel.childrenShown().awaitState(listOf("Message: Add a child counter"))
        viewModel.parentShown().awaitState("Parent 0")
    }
}
