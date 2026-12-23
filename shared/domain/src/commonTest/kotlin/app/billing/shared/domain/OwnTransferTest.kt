package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class OwnTransferTest {
    private val today = SolarDate(1405, 10, 2)
    private val noon = today.toEpochDay() * 86_400_000 + 43_200_000
    private val minute = 60_000L
    private val day = 1_440 * minute

    private fun bill(id: String, cardId: Long, type: TransactionType, rials: Long, at: Long, category: String = "") =
        Bill(
            id = id,
            cardName = "Card $cardId",
            type = type,
            sender = "BANK",
            amount = Money(rials, Currency.IRR),
            receivedAtEpochMillis = at,
            details = BillDetails(category),
            cardId = cardId,
        )

    private fun out(rials: Long, at: Long = noon, cardId: Long = 1, id: String = "out", category: String = "") =
        bill(id, cardId, TransactionType.WITHDRAWAL, rials, at, category)

    private fun into(rials: Long, at: Long = noon, cardId: Long = 2, id: String = "in", category: String = "") =
        bill(id, cardId, TransactionType.DEPOSIT, rials, at, category)

    private fun suggested(vararg bills: Bill, rejected: Set<TransferKey> = emptySet()) =
        suggestTransfers(bills.toList(), rejected, today.copy(day = 1)).map { it.withdrawal.id to it.deposit.id }

    @Test
    fun findsATransferWithAChangingFee() {
        val found = listOf("out" to "in")
        assertEquals(found, suggested(out(10_009_000), into(10_000_000, noon + minute)))
        assertEquals(found, suggested(out(10_072_000), into(10_000_000, noon + minute)))
        assertEquals(found, suggested(out(10_000_000), into(10_000_000, noon - minute)))
        assertEquals(found, suggested(out(50_000), into(40_000)))
    }

    @Test
    fun ignoresUnrelatedTransactions() {
        assertEquals(emptyList(), suggested(out(10_000_000), into(10_009_000))) // More came in than went out.
        assertEquals(emptyList(), suggested(out(10_000_000), into(8_000_000)))
        assertEquals(emptyList(), suggested(out(10_000_000), into(10_000_000, cardId = 1)))
        assertEquals(emptyList(), suggested(out(10_000_000), into(10_000_000, cardId = 0)))
        assertEquals(emptyList(), suggested(out(15_000), into(1_000)))
        assertEquals(emptyList(), suggested(out(10_000_000), into(10_000_000, category = SpecialCategory.SALARY)))
    }

    @Test
    fun allowsASlowTransferOnlyWithACloseAmount() {
        val nextDay = noon + day
        assertEquals(listOf("out" to "in"), suggested(out(10_009_000), into(10_000_000, nextDay)))
        assertEquals(emptyList(), suggested(out(10_300_000), into(10_000_000, nextDay)))
        assertEquals(emptyList(), suggested(out(10_009_000), into(10_000_000, noon - day / 2)))
        assertEquals(emptyList(), suggested(out(10_009_000), into(10_000_000, noon + 4 * day)))
    }

    @Test
    fun usesEachTransactionOnceAndPrefersTheClosest() {
        val bills = arrayOf(
            out(10_009_000, id = "a"),
            out(10_100_000, noon + minute, id = "b"),
            into(10_000_000, noon + minute, id = "c"),
        )
        assertEquals(listOf("a" to "c"), suggested(*bills))
        assertEquals(listOf("b" to "c"), suggested(*bills, rejected = setOf(TransferKey("a", "c"))))
    }

    @Test
    fun asksOnlyUntilBothSidesAreMarked() {
        val own = SpecialCategory.OWN_TRANSFER
        assertEquals(listOf("out" to "in"), suggested(out(500_000, category = own), into(500_000)))
        assertEquals(emptyList(), suggested(out(500_000, category = own), into(500_000, category = own)))
    }

    @Test
    fun countsOnlyTheFeeAsSpending() {
        val own = SpecialCategory.OWN_TRANSFER
        val bills = listOf(
            out(10_009_000, category = own),
            into(10_000_000, noon + minute, category = own),
            out(700, id = "shop"),
        )
        val period = dashboardOf(emptyList(), bills, noon).period
        assertEquals(9_700L, period.spending.minorUnits)
        assertEquals(0L, period.income.minorUnits)
    }

    @Test
    fun confirmingMarksBothSidesAndKeepsNotes() = runTest {
        val updates = mutableMapOf<String, BillDetails>()
        var sendRequests = 0
        val bills = object : BillRepository {
            override fun observeBills(): Flow<List<Bill>> = emptyFlow()
            override fun observeCategories() = emptyFlow<List<String>>()
            override fun observeUnsentCount() = emptyFlow<Int>()
            override suspend fun save(bills: List<Bill>) = 0
            override suspend fun updateDetails(billId: String, details: BillDetails) {
                updates[billId] = details
            }
        }
        val autoSend = object : AutoSend {
            override val isEnabled = flowOf(true)
            override fun setEnabled(enabled: Boolean) = Unit
            override suspend fun sendSoon() {
                sendRequests++
            }
        }
        val withdrawal = out(100).copy(details = BillDetails(note = "Savings"))
        ConfirmTransfer(bills, autoSend)(OwnTransfer(withdrawal, into(100)))

        val own = SpecialCategory.OWN_TRANSFER
        assertEquals(mapOf("out" to BillDetails(own, note = "Savings"), "in" to BillDetails(own)), updates.toMap())
        assertEquals(1, sendRequests)
    }
}
