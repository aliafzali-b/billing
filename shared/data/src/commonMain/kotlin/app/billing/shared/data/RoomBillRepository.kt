package app.billing.shared.data

import app.billing.shared.database.BillEntity
import app.billing.shared.database.BillingDatabase
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.Currency
import app.billing.shared.domain.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomBillRepository(database: BillingDatabase) : BillRepository {
    private val dao = database.billDao()

    override fun observeBills(): Flow<List<Bill>> =
        dao.observeAll().map { bills -> bills.map(BillEntity::toDomain) }

    override suspend fun addNew(bills: List<Bill>): Int =
        dao.insertNew(bills.map(Bill::toEntity)).count { rowId -> rowId != -1L }
}

private fun BillEntity.toDomain() = Bill(
    id = id,
    sender = sender,
    amount = Money(amountMinorUnits, Currency.valueOf(currencyCode)),
    receivedAtEpochMillis = receivedAtEpochMillis,
)

private fun Bill.toEntity() = BillEntity(
    id = id,
    sender = sender,
    amountMinorUnits = amount.minorUnits,
    currencyCode = amount.currency.name,
    receivedAtEpochMillis = receivedAtEpochMillis,
)
