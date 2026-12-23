package app.billing.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.billing.shared.domain.AutoSend
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.ConfirmTransfer
import app.billing.shared.domain.Dashboard
import app.billing.shared.domain.Forecast
import app.billing.shared.domain.ImportBillsFromSms
import app.billing.shared.domain.InstallmentRepository
import app.billing.shared.domain.OwnTransfer
import app.billing.shared.domain.SolarDate
import app.billing.shared.domain.TransferRepository
import app.billing.shared.domain.dashboardOf
import app.billing.shared.domain.forecastOf
import app.billing.shared.domain.suggestPayments
import app.billing.shared.domain.suggestTransfers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class DashboardUiState(
    val dashboard: Dashboard,
    val forecast: Forecast?,
    val paymentSuggestions: Int,
    val transferSuggestions: List<OwnTransfer>,
    val needsSmsPermission: Boolean,
)

internal class DashboardViewModel(
    billRepository: BillRepository,
    cardRepository: CardRepository,
    installmentRepository: InstallmentRepository,
    private val transferRepository: TransferRepository,
    private val confirmTransfer: ConfirmTransfer,
    private val importBills: ImportBillsFromSms,
    private val autoSend: AutoSend,
) : ViewModel() {
    private val needsSmsPermission = MutableStateFlow(false)
    private var refreshJob: Job? = null

    /** Null while loading. */
    val uiState: StateFlow<DashboardUiState?> = combine(
        cardRepository.observeCards(),
        billRepository.observeBills(),
        installmentRepository.observePlans(),
        transferRepository.observeRejected(),
        needsSmsPermission,
    ) { cards, bills, plans, rejectedTransfers, needsPermission ->
        val now = System.currentTimeMillis()
        val dashboard = dashboardOf(cards, bills, now)
        val suggestions = suggestPayments(plans, bills)
        DashboardUiState(
            dashboard = dashboard,
            forecast = forecastOf(dashboard, plans, suggestions, SolarDate.at(now)),
            paymentSuggestions = suggestions.size,
            transferSuggestions = suggestTransfers(bills, rejectedTransfers, since = dashboard.period.start),
            needsSmsPermission = needsPermission,
        )
    }.stateIn<DashboardUiState?>(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun confirm(transfer: OwnTransfer) {
        viewModelScope.launch { confirmTransfer(transfer) }
    }

    fun reject(transfer: OwnTransfer) {
        viewModelScope.launch { transferRepository.reject(transfer.key) }
    }

    /** Reads new SMS each time the screen opens, so the balances are up to date without a button. */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            try {
                val since = System.currentTimeMillis() - ImportBillsFromSms.SCAN_WINDOW.inWholeMilliseconds
                if (importBills(since) > 0) autoSend.sendSoon()
                needsSmsPermission.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                needsSmsPermission.value = true
            } catch (e: Exception) {
                // The stored transactions are still shown, and the next opening tries again.
            }
        }
    }
}
