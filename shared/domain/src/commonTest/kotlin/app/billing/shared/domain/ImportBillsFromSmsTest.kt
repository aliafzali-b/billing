package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ImportBillsFromSmsTest {

    private class FakeSmsSource(private val messages: List<SmsMessage>) : SmsSource {
        override suspend fun readSince(epochMillis: Long) =
            messages.filter { it.receivedAtEpochMillis >= epochMillis }
    }

    private class FakeBillRepository : BillRepository {
        val stored = MutableStateFlow(emptyList<Bill>())

        override fun observeBills(): Flow<List<Bill>> = stored

        override suspend fun addNew(bills: List<Bill>): Int {
            val new = bills.filter { bill -> stored.value.none { it.id == bill.id } }
            stored.value += new
            return new.size
        }
    }

    @Test
    fun storesOnlyRecentBillsAndIgnoresRepeats() = runTest {
        val repository = FakeBillRepository()
        val import = ImportBillsFromSms(
            smsSource = FakeSmsSource(
                listOf(
                    SmsMessage("ACME", "Bill USD 5", 100),
                    SmsMessage("ACME", "Bill USD 7", 300),
                    SmsMessage("Friend", "Hello", 300),
                ),
            ),
            parser = KeywordBillParser(),
            repository = repository,
        )

        assertEquals(1, import(sinceEpochMillis = 200))
        assertEquals(0, import(sinceEpochMillis = 200))
        assertEquals(listOf(700L), repository.stored.value.map { it.amount.minorUnits })
    }
}
