package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow

interface TransferRepository {
    /** Pairs the user said are not a transfer between their own cards. */
    fun observeRejected(): Flow<Set<TransferKey>>

    suspend fun reject(transfer: TransferKey)
}

data class TransferKey(val withdrawalId: String, val depositId: String)
