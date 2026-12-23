package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ImportBillsFromSmsTest {
    private val messages = listOf(
        SmsMessage("BANK", "paid 5", 100),
        SmsMessage("BANK", "paid 7", 300),
        SmsMessage("Friend", "Hello", 300),
    )
    private val saved = mutableListOf<Bill>()

    private val source = object : SmsSource {
        override suspend fun readSince(epochMillis: Long) =
            messages.filter { it.receivedAtEpochMillis >= epochMillis }
    }

    private val cards = object : CardRepository {
        override fun observeCards(): Flow<List<Card>> =
            flowOf(listOf(Card(1, "Main", "BANK", templates = listOf(SmsTemplate("paid")))))

        override suspend fun save(card: Card) = Unit
        override suspend fun delete(cardId: Long) = Unit
    }

    private val bills = object : BillRepository {
        override fun observeBills(): Flow<List<Bill>> = emptyFlow()
        override fun observeCategories() = emptyFlow<List<String>>()
        override suspend fun updateDetails(billId: String, details: BillDetails) = Unit
        override fun observeUnsentCount() = emptyFlow<Int>()
        override suspend fun save(bills: List<Bill>): Int {
            saved += bills
            return bills.size
        }
    }

    @Test
    fun savesRecentMessagesThatMatchATemplate() = runTest {
        assertEquals(1, ImportBillsFromSms(source, cards, bills)(sinceEpochMillis = 200))
        assertEquals(listOf(7L), saved.map { it.amount.minorUnits })
    }
}
