package app.billing.feature.bills

import app.billing.shared.domain.AutoSend
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillDetails
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.Currency
import app.billing.shared.domain.Money
import app.billing.shared.domain.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BillEditorViewModelTest {
    private val bill = Bill(
        id = "a",
        cardName = "Main",
        type = TransactionType.WITHDRAWAL,
        sender = "BANK",
        amount = Money(5, Currency.IRR),
        receivedAtEpochMillis = 1,
        details = BillDetails(category = "Food", tags = listOf("x", "y")),
    )
    private val saved = mutableListOf<BillDetails>()
    private var sendRequests = 0
    private var closed = 0

    private val repository = object : BillRepository {
        override fun observeBills() = flowOf(listOf(bill))
        override fun observeCategories() = flowOf(listOf("Food"))
        override fun observeUnsentCount() = flowOf(0)
        override suspend fun save(bills: List<Bill>) = 0
        override suspend fun updateDetails(billId: String, details: BillDetails) {
            assertEquals("a", billId)
            saved += details
        }
    }

    private val autoSend = object : AutoSend {
        override val isEnabled = flowOf(true)
        override fun setEnabled(enabled: Boolean) = Unit
        override suspend fun sendSoon() {
            sendRequests++
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun savesCleanedDetailsAndRequestsSending() {
        val viewModel = BillEditorViewModel("a", repository, autoSend)
        assertEquals("x, y", viewModel.tags)
        viewModel.category = " Travel "
        viewModel.tags = "#x، z"
        viewModel.save { closed++ }

        assertEquals(listOf(BillDetails("Travel", listOf("x", "z"))), saved)
        assertEquals(1, sendRequests)
        assertEquals(1, closed)
    }

    @Test
    fun savingWithoutChangesSendsNothing() {
        BillEditorViewModel("a", repository, autoSend).save { closed++ }
        assertEquals(emptyList<BillDetails>(), saved)
        assertEquals(0, sendRequests)
        assertEquals(1, closed)
    }
}
