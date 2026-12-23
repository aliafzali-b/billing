package app.billing.shared.data

import app.billing.shared.database.BillEntity
import app.billing.shared.database.BillingDatabase
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillDetails
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.Currency
import app.billing.shared.domain.Money
import app.billing.shared.domain.TransactionType
import app.billing.shared.domain.parseTags
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomBillRepository(database: BillingDatabase) : BillRepository {
    private val dao = database.billDao()

    override fun observeBills(): Flow<List<Bill>> =
        dao.observeAll().map { bills -> bills.map(BillEntity::toDomain) }

    override fun observeCategories(): Flow<List<String>> = dao.observeCategories()

    override fun observeUnsentCount(): Flow<Int> = dao.observeUnsentCount()

    override suspend fun save(bills: List<Bill>): Int = dao.save(bills.map(Bill::toEntity))

    override suspend fun updateDetails(billId: String, details: BillDetails) =
        dao.updateDetails(billId, details.category, details.tags.joinToString(), details.note)
}

private fun BillEntity.toDomain() = Bill(
    id = id,
    cardName = cardName,
    type = TransactionType.valueOf(type),
    sender = sender,
    amount = Money(amountMinorUnits, Currency.valueOf(currencyCode)),
    receivedAtEpochMillis = receivedAtEpochMillis,
    details = BillDetails(category, parseTags(tags), note),
    cardId = cardId,
    balance = balanceMinorUnits?.let { Money(it, Currency.valueOf(currencyCode)) },
)

private fun Bill.toEntity() = BillEntity(
    id = id,
    cardName = cardName,
    type = type.name,
    sender = sender,
    amountMinorUnits = amount.minorUnits,
    currencyCode = amount.currency.name,
    receivedAtEpochMillis = receivedAtEpochMillis,
    category = details.category,
    tags = details.tags.joinToString(),
    note = details.note,
    cardId = cardId,
    balanceMinorUnits = balance?.minorUnits,
)
