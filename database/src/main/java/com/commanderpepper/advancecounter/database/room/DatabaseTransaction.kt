package com.commanderpepper.advancecounter.database.room

/** Runs the block's database calls as one unit: all of them are saved, or none are. Blocks run one at a time. */
fun interface DatabaseTransaction {
    suspend operator fun invoke(block: suspend () -> Unit)
}
