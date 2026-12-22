package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow

interface BillRepository {
    fun observeBills(): Flow<List<Bill>>

    /** Stores bills that are not stored yet and returns how many were new. */
    suspend fun addNew(bills: List<Bill>): Int
}
