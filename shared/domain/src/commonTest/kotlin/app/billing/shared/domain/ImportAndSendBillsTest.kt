package app.billing.shared.domain

import app.billing.shared.domain.ImportAndSendBills.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ImportAndSendBillsTest {
    private var unsent = 0
    private var sendCalls = 0

    private suspend fun run(result: SendResult, readSms: () -> List<SmsMessage> = { emptyList() }): Outcome {
        val source = object : SmsSource {
            override suspend fun readSince(epochMillis: Long) = readSms()
        }
        val cards = object : CardRepository {
            override fun observeCards() =
                flowOf(listOf(Card(1, "Main", templates = listOf(SmsTemplate("BANK", "paid")))))

            override suspend fun save(card: Card) = Unit
            override suspend fun delete(cardId: Long) = Unit
        }
        val bills = object : BillRepository {
            override fun observeBills(): Flow<List<Bill>> = emptyFlow()
            override fun observeCategories(): Flow<List<String>> = emptyFlow()
            override suspend fun updateDetails(billId: String, details: BillDetails) = Unit
            override fun observeUnsentCount() = flowOf(unsent)
            override suspend fun save(bills: List<Bill>): Int {
                unsent += bills.size
                return bills.size
            }
        }
        val sheet = object : BillSheet {
            override suspend fun sendChanges(): SendResult {
                sendCalls++
                return result
            }
        }
        return ImportAndSendBills(ImportBillsFromSms(source, cards, bills), bills, sheet)(0)
    }

    @Test
    fun sendsNewTransactions() = runTest {
        val outcome = run(SendResult.Success(1, "url")) { listOf(SmsMessage("BANK", "paid 5", 1)) }
        assertEquals(Outcome.DONE, outcome)
        assertEquals(1, sendCalls)
    }

    @Test
    fun doesNotContactGoogleWhenThereIsNothingToSend() = runTest {
        assertEquals(Outcome.DONE, run(SendResult.Offline))
        assertEquals(0, sendCalls)
    }

    @Test
    fun sendsStoredTransactionsEvenWhenSmsCannotBeRead() = runTest {
        unsent = 1
        assertEquals(Outcome.DONE, run(SendResult.Success(1, "url")) { error("no permission") })
    }

    @Test
    fun retriesOnlyWhatCanWorkLater() = runTest {
        unsent = 1
        assertEquals(Outcome.RETRY, run(SendResult.Offline))
        assertEquals(Outcome.RETRY, run(SendResult.Failed))
        assertEquals(Outcome.USER_ACTION_NEEDED, run(SendResult.SignInRequired))
    }
}
