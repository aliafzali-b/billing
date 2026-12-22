package app.billing.feature.bills

import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.Currency
import app.billing.shared.domain.ImportBillsFromSms
import app.billing.shared.domain.KeywordBillParser
import app.billing.shared.domain.Money
import app.billing.shared.domain.SmsMessage
import app.billing.shared.domain.SmsSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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

    private object EmptyRepository : BillRepository {
        override fun observeBills() = MutableStateFlow(emptyList<Bill>())
        override suspend fun addNew(bills: List<Bill>) = bills.size
    }

    private fun viewModel(source: SmsSource) = BillsViewModel(
        EmptyRepository,
        ImportBillsFromSms(source, KeywordBillParser(), EmptyRepository),
    )

    private suspend fun BillsViewModel.finishedScan() =
        uiState.first { it.scan != ScanState.Idle && it.scan != ScanState.Running }.scan

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeSmsSource(private val read: () -> List<SmsMessage>) : SmsSource {
        override suspend fun readSince(epochMillis: Long) = read()
    }

    @Test
    fun reportsNumberOfNewBills() = runTest {
        val viewModel = viewModel(FakeSmsSource { listOf(SmsMessage("ACME", "Bill USD 5", 1)) })
        viewModel.onPermissionResult(granted = true)
        assertEquals(ScanState.Finished(1), viewModel.finishedScan())
    }

    @Test
    fun reportsDeniedPermission() = runTest {
        val viewModel = viewModel(FakeSmsSource { emptyList() })
        viewModel.onPermissionResult(granted = false)
        assertEquals(ScanState.PermissionDenied, viewModel.finishedScan())
    }

    @Test
    fun reportsPermissionRevokedDuringScan() = runTest {
        val viewModel = viewModel(FakeSmsSource { throw SecurityException() })
        viewModel.onPermissionResult(granted = true)
        assertEquals(ScanState.PermissionDenied, viewModel.finishedScan())
    }

    @Test
    fun formatsMoneyWithoutRounding() {
        assertEquals("12.50 USD", Money(1250, Currency.USD).formatted())
        assertEquals("1500000 IRR", Money(1_500_000, Currency.IRR).formatted())
    }
}
