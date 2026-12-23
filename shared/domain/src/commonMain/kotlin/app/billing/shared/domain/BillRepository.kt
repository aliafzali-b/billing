package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow

interface BillRepository {
    fun observeBills(): Flow<List<Bill>>

    /** How many bills are not in the Google Sheet yet. */
    fun observeUnsentCount(): Flow<Int>

    /**
     * Stores bills and returns how many were new. A stored bill is updated until it has been sent, so
     * correcting a template and scanning again fixes earlier results.
     */
    suspend fun save(bills: List<Bill>): Int
}
