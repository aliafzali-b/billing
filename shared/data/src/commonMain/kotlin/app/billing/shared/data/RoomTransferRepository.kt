package app.billing.shared.data

import app.billing.shared.database.BillingDatabase
import app.billing.shared.database.TransferRejectionEntity
import app.billing.shared.domain.TransferKey
import app.billing.shared.domain.TransferRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomTransferRepository(database: BillingDatabase) : TransferRepository {
    private val dao = database.transferDao()

    override fun observeRejected(): Flow<Set<TransferKey>> = dao.observeRejections().map { rejections ->
        rejections.mapTo(mutableSetOf()) { TransferKey(it.withdrawalId, it.depositId) }
    }

    override suspend fun reject(transfer: TransferKey) =
        dao.reject(TransferRejectionEntity(transfer.withdrawalId, transfer.depositId))
}
