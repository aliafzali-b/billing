package app.billing.shared.data

import app.billing.shared.database.BillEntity
import app.billing.shared.database.BillingDatabase
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.Currency
import app.billing.shared.domain.Money
import app.billing.shared.domain.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomBillRepository(database: BillingDatabase) : BillRepository {
    private val dao = database.billDao()

    override fun observeBills(): Flow<List<Bill>> =
        dao.observeAll().map { bills -> bills.map(BillEntity::toDomain) }

    override fun observeUnsentCount(): Flow<Int> = dao.observeUnsentCount()

    override suspend fun save(bills: List<Bill>): Int = dao.save(bills.map(Bill::toEntity))
}

internal fun BillEntity.toDomain() = Bill(
    id = id,
    cardName = cardName,
    type = TransactionType.valueOf(type),
    sender = sender,
    amount = Money(amountMinorUnits, Currency.valueOf(currencyCode)),
    receivedAtEpochMillis = receivedAtEpochMillis,
)

private fun Bill.toEntity() = BillEntity(
    id = id,
    cardName = cardName,
    type = type.name,
    sender = sender,
    amountMinorUnits = amount.minorUnits,
    currencyCode = amount.currency.name,
    receivedAtEpochMillis = receivedAtEpochMillis,
)
