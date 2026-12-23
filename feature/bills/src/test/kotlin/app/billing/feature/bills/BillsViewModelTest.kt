package app.billing.feature.bills

import app.billing.core.googleauth.SheetAccess
import app.billing.shared.domain.AutoSend
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillDetails
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.BillSheet
import app.billing.shared.domain.Card
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.ImportBillsFromSms
import app.billing.shared.domain.InstallmentPlan
import app.billing.shared.domain.InstallmentRepository
import app.billing.shared.domain.ObservePaymentSuggestions
import app.billing.shared.domain.SendResult
import app.billing.shared.domain.SmsMessage
import app.billing.shared.domain.SmsSource
import app.billing.shared.domain.SmsTemplate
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
class BillsViewModelTest {

    private object Bills : BillRepository {
        override fun observeBills() = flowOf(emptyList<Bill>())
        override fun observeCategories() = flowOf(emptyList<String>())
        override suspend fun updateDetails(billId: String, details: BillDetails) = Unit
        override fun observeUnsentCount() = flowOf(0)
        override suspend fun save(bills: List<Bill>) = bills.size
    }

    private object Cards : CardRepository {
        override fun observeCards() =
            flowOf(listOf(Card(1, "Main", "BANK", templates = listOf(SmsTemplate("paid")))))

        override suspend fun save(card: Card) = Unit
        override suspend fun delete(cardId: Long) = Unit
    }

    private object Plans : InstallmentRepository {
        override fun observePlans() = flowOf(emptyList<InstallmentPlan>())
        override suspend fun save(plan: InstallmentPlan) = Unit
        override suspend fun delete(planId: Long) = Unit
        override suspend fun markPaid(planId: Long, number: Int, billId: String) = Unit
        override suspend fun rejectPayment(planId: Long, billId: String) = Unit
    }

    private val autoSend = object : AutoSend {
        override val isEnabled = MutableStateFlow(false)
        override fun setEnabled(enabled: Boolean) {
            isEnabled.value = enabled
        }

        override suspend fun sendSoon() = Unit
    }

    private fun viewModel(
        readSms: () -> List<SmsMessage> = { emptyList() },
        send: () -> SendResult = { SendResult.Failed },
    ): BillsViewModel {
        val source = object : SmsSource {
            override suspend fun readSince(epochMillis: Long) = readSms()
        }
        val sheet = object : BillSheet {
            override suspend fun sendChanges() = send()
        }
        return BillsViewModel(
            Bills,
            Cards,
            ImportBillsFromSms(source, Cards, Bills),
            sheet,
            autoSend,
            ObservePaymentSuggestions(Plans, Bills),
        )
    }

    private suspend fun BillsViewModel.finalStatus() =
        uiState.first { it.status != Status.Idle && !it.status.isBusy }.status

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun reportsNumberOfNewBills() = runTest {
        val viewModel = viewModel(readSms = { listOf(SmsMessage("BANK", "paid 5", 1)) })
        viewModel.onSmsPermissionResult(granted = true)
        assertEquals(Status.Scanned(1), viewModel.finalStatus())
    }

    @Test
    fun reportsDeniedOrRevokedSmsPermission() = runTest {
        val denied = viewModel()
        denied.onSmsPermissionResult(granted = false)
        assertEquals(Status.SmsPermissionDenied, denied.finalStatus())

        val revoked = viewModel(readSms = { throw SecurityException() })
        revoked.onSmsPermissionResult(granted = true)
        assertEquals(Status.SmsPermissionDenied, revoked.finalStatus())
    }

    @Test
    fun sendsOnlyAfterAccessIsGranted() = runTest {
        val denied = viewModel(send = { error("must not send") })
        denied.onSheetAccessResult(SheetAccess.DENIED)
        assertEquals(Status.GoogleSignInNeeded, denied.finalStatus())

        val granted = viewModel(send = { SendResult.Success(2, "url") })
        granted.onSheetAccessResult(SheetAccess.GRANTED)
        assertEquals(Status.Sent(2, "url"), granted.finalStatus())
    }

    @Test
    fun autoSendTurnsOnOnlyWithGoogleAccess() = runTest {
        val viewModel = viewModel()
        viewModel.onAutoSendAccessResult(SheetAccess.DENIED)
        assertEquals(false, autoSend.isEnabled.value)
        viewModel.onAutoSendAccessResult(SheetAccess.GRANTED)
        assertEquals(true, viewModel.uiState.first { it.autoSend }.autoSend)
        viewModel.turnOffAutoSend()
        assertEquals(false, autoSend.isEnabled.value)
    }

    @Test
    fun unexpectedErrorsBecomeAFailedStatus() = runTest {
        val viewModel = viewModel(send = { error("boom") })
        viewModel.onSheetAccessResult(SheetAccess.GRANTED)
        assertEquals(Status.SendFailed, viewModel.finalStatus())
    }
}
