package app.billing.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.billing.shared.domain.AutoSend
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.Dashboard
import app.billing.shared.domain.ImportBillsFromSms
import app.billing.shared.domain.ObservePaymentSuggestions
import app.billing.shared.domain.dashboardOf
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
    val paymentSuggestions: Int,
    val needsSmsPermission: Boolean,
)

internal class DashboardViewModel(
    billRepository: BillRepository,
    cardRepository: CardRepository,
    observePaymentSuggestions: ObservePaymentSuggestions,
    private val importBills: ImportBillsFromSms,
    private val autoSend: AutoSend,
) : ViewModel() {
    private val needsSmsPermission = MutableStateFlow(false)
    private var refreshJob: Job? = null

    /** Null while loading. */
    val uiState: StateFlow<DashboardUiState?> = combine(
        cardRepository.observeCards(),
        billRepository.observeBills(),
        observePaymentSuggestions(),
        needsSmsPermission,
    ) { cards, bills, suggestions, needsPermission ->
        DashboardUiState(
            dashboard = dashboardOf(cards, bills, System.currentTimeMillis()),
            paymentSuggestions = suggestions.size,
            needsSmsPermission = needsPermission,
        )
    }.stateIn<DashboardUiState?>(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
