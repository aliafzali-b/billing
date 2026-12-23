package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow

interface BillRepository {
    fun observeBills(): Flow<List<Bill>>

    /** Every category in use, on a bill or as a template's default. */
    fun observeCategories(): Flow<List<String>>

    /** How many bills are missing from the Google Sheet or were edited since they were sent. */
    fun observeUnsentCount(): Flow<Int>

    /**
     * Stores bills and returns how many were new. A stored bill is updated until it has been sent, so
     * correcting a template and scanning again fixes earlier results. Details the user edited are kept.
     */
    suspend fun save(bills: List<Bill>): Int

    suspend fun updateDetails(billId: String, details: BillDetails)
}
