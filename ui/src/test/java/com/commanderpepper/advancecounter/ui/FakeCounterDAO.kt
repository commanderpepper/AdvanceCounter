package com.commanderpepper.advancecounter.ui

import com.commanderpepper.advancecounter.database.room.CounterDAO
import com.commanderpepper.advancecounter.model.database.Counter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Keeps counters in memory the way Room does: ids count up from 1, and lists are ordered by id. */
class FakeCounterDAO : CounterDAO {
    private data class Table(val rows: List<Counter> = emptyList(), val lastId: Long = 0)

    private val table = MutableStateFlow(Table())

    override fun getCounters(): Flow<List<Counter>> = table.map { it.rows }

    override fun getParentCounters(): Flow<List<Counter>> =
        table.map { it.rows.filter { row -> row.parentId == null } }

    override fun getChildCounters(parentCounterId: Long): Flow<List<Counter>> =
        table.map { it.rows.filter { row -> row.parentId == parentCounterId } }

    // Like the shipped query, this emits null when there's no such counter, whatever its type says
    @Suppress("UNCHECKED_CAST")
    override fun getCounterFlow(counterId: Long): Flow<Counter> =
        table.map { it.rows.find { row -> row.id == counterId } } as Flow<Counter>

    override suspend fun getChildCounterList(parentCounterId: Long): List<Counter> =
        table.value.rows.filter { it.parentId == parentCounterId }

    override suspend fun insertCounter(counter: Counter) = table.update {
        val id = if (counter.id == 0L) it.lastId + 1 else counter.id
        Table((it.rows + counter.copy(id = id)).sortedBy(Counter::id), maxOf(it.lastId, id))
    }

    override suspend fun getCounter(counterId: Long): Counter? = table.value.rows.find { it.id == counterId }

    override suspend fun updateCounter(counter: Counter) = table.update {
        it.copy(rows = it.rows.map { row -> if (row.id == counter.id) counter else row })
    }

    override suspend fun deleteCounter(counter: Counter) = table.update {
        it.copy(rows = it.rows.filterNot { row -> row.id == counter.id })
    }
}
