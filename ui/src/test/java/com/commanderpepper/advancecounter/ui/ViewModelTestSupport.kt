package com.commanderpepper.advancecounter.ui

import com.commanderpepper.advancecounter.data.repository.CounterRepositoryImpl
import com.commanderpepper.advancecounter.model.ui.CounterListUIState
import com.commanderpepper.advancecounter.usecase.ConvertCounterRepoToCounterUseCase
import com.commanderpepper.advancecounter.usecase.ConvertCounterToCounterRepoUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** viewModelScope runs on the main dispatcher, which plain JVM tests don't have. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())
    override fun finished(description: Description) = Dispatchers.resetMain()
}

fun repositoryOn(counterDAO: FakeCounterDAO): CounterRepositoryImpl {
    val oneAtATime = Mutex()
    return CounterRepositoryImpl(
        counterDAO, ConvertCounterToCounterRepoUseCase(), ConvertCounterRepoToCounterUseCase(),
        { block -> oneAtATime.withLock { block() } }, CoroutineScope(Dispatchers.Default)
    )
}

/** Counting runs on a background thread, so this waits in real time for the expected state. */
suspend fun <T> Flow<T>.awaitState(expected: T) {
    var last: T? = null
    val reached = withContext(Dispatchers.Default) {
        withTimeoutOrNull(5_000) { first { last = it; it == expected } }
    }
    if (reached == null) throw AssertionError("Expected $expected\nbut the last state was $last")
}

/** Name, value, lower threshold and upper threshold of each counter, or the message shown in place of the list. */
fun CounterListUIState.summary(): List<String> = when (this) {
    is CounterListUIState.Loading -> listOf("Loading")
    is CounterListUIState.Error -> listOf("Message: $message")
    is CounterListUIState.Success -> list.map { "${it.name} ${it.value} (${it.lowerThreshold} to ${it.upperThreshold})" }
}
