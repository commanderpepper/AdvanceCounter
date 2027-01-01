package com.commanderpepper.advancecounter.ui

import kotlinx.serialization.Serializable

/** The list of counters that have no parent. The app starts here. */
@Serializable
data object ParentCountersRoute

/** One counter and its children. */
@Serializable
data class CounterDetailsRoute(val counterId: Long)
