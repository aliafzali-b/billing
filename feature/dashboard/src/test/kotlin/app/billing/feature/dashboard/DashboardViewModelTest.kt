package app.billing.feature.dashboard

import app.billing.shared.domain.AutoSend
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillDetails
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.Card
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.ConfirmTransfer
import app.billing.shared.domain.Currency
import app.billing.shared.domain.ImportBillsFromSms
import app.billing.shared.domain.InstallmentPlan
import app.billing.shared.domain.InstallmentRepository
import app.billing.shared.domain.Money
import app.billing.shared.domain.SmsMessage
import app.billing.shared.domain.SmsSource
import app.billing.shared.domain.SmsTemplate
import app.billing.shared.domain.TransactionType
import app.billing.shared.domain.TransferKey
import app.billing.shared.domain.TransferRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    private val stored = MutableStateFlow(emptyList<Bill>())
    private var sendRequests = 0
    private var readSms: () -> List<SmsMessage> = { emptyList() }

    private val bills = object : BillRepository {
        override fun observeBills() = stored
        override fun observeCategories() = flowOf(emptyList<String>())
        override fun observeUnsentCount() = flowOf(0)
        override suspend fun updateDetails(billId: String, details: BillDetails) = Unit
        override suspend fun save(bills: List<Bill>): Int {
            stored.value = bills
            return bills.size
        }
    }
    private val cards = object : CardRepository {
        private val card = Card(1, "Main", "BANK", templates = listOf(SmsTemplate(containsText = "paid")))
        override fun observeCards() = flowOf(listOf(card))
        override suspend fun save(card: Card) = Unit
        override suspend fun delete(cardId: Long) = Unit
    }
    private val plans = object : InstallmentRepository {
        override fun observePlans() = flowOf(emptyList<InstallmentPlan>())
        override suspend fun save(plan: InstallmentPlan) = Unit
        override suspend fun delete(planId: Long) = Unit
        override suspend fun markPaid(planId: Long, number: Int, billId: String) = Unit
        override suspend fun rejectPayment(planId: Long, billId: String) = Unit
    }
    private val transfers = object : TransferRepository {
        private val rejected = MutableStateFlow(emptySet<TransferKey>())
        override fun observeRejected() = rejected
        override suspend fun reject(transfer: TransferKey) {
            rejected.value += transfer
        }
    }
    private val autoSend = object : AutoSend {
        override val isEnabled = flowOf(true)
        override fun setEnabled(enabled: Boolean) = Unit
        override suspend fun sendSoon() {
            sendRequests++
        }
    }

    private fun viewModel(): DashboardViewModel {
        val source = object : SmsSource {
            override suspend fun readSince(epochMillis: Long) = readSms()
        }
        return DashboardViewModel(
            bills,
            cards,
            plans,
            transfers,
            ConfirmTransfer(bills, autoSend),
            ImportBillsFromSms(source, cards, bills),
            autoSend,
        )
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun openingReadsTheNewestBalance() = runTest {
        readSms = { listOf(SmsMessage("BANK", "paid 5 مانده 700", 1)) }
        val viewModel = viewModel()
        viewModel.refresh()

        val state = viewModel.uiState.first { it?.dashboard?.totalBalance != null }
        assertEquals(700L, state?.dashboard?.totalBalance?.minorUnits)
        assertEquals(1, sendRequests)
    }

    @Test
    fun aRejectedTransferIsNotSuggestedAgain() = runTest {
        val now = System.currentTimeMillis()
        val withdrawal = Bill(
            id = "out",
            cardName = "Main",
            type = TransactionType.WITHDRAWAL,
            sender = "BANK",
            amount = Money(500_000, Currency.IRR),
            receivedAtEpochMillis = now,
            cardId = 1,
        )
        stored.value = listOf(withdrawal, withdrawal.copy(id = "in", type = TransactionType.DEPOSIT, cardId = 2))
        val viewModel = viewModel()

        val state = viewModel.uiState.first { it != null }
        viewModel.reject(state!!.transferSuggestions.single())
        assertEquals(0, viewModel.uiState.first { it?.transferSuggestions?.isEmpty() == true }?.transferSuggestions?.size)
    }

    @Test
    fun asksForPermissionUntilItIsGranted() = runTest {
        readSms = { throw SecurityException() }
        val viewModel = viewModel()
        viewModel.refresh()
        assertEquals(true, viewModel.uiState.first { it != null }?.needsSmsPermission)

        readSms = { emptyList() }
        viewModel.refresh()
        assertEquals(false, viewModel.uiState.first { it?.needsSmsPermission == false }?.needsSmsPermission)
    }
}
