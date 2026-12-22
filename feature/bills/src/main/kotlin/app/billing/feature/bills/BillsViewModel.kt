package app.billing.feature.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.ImportBillsFromSms
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.days

internal data class BillsUiState(
    val bills: List<Bill> = emptyList(),
    val scan: ScanState = ScanState.Idle,
)

internal sealed interface ScanState {
    data object Idle : ScanState
    data object Running : ScanState
    data object PermissionDenied : ScanState
    data object Failed : ScanState
    data class Finished(val newBills: Int) : ScanState
}

internal class BillsViewModel(
    repository: BillRepository,
    private val importBills: ImportBillsFromSms,
) : ViewModel() {
    private val scan = MutableStateFlow<ScanState>(ScanState.Idle)

    val uiState: StateFlow<BillsUiState> =
        combine(repository.observeBills(), scan, ::BillsUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BillsUiState())

    fun onPermissionResult(granted: Boolean) {
        if (granted) scanInbox() else scan.value = ScanState.PermissionDenied
    }

    private fun scanInbox() {
        if (scan.value == ScanState.Running) return
        scan.value = ScanState.Running
        viewModelScope.launch {
            scan.value = try {
                val since = System.currentTimeMillis() - SCAN_WINDOW.inWholeMilliseconds
                ScanState.Finished(importBills(since))
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                ScanState.PermissionDenied
            } catch (e: Exception) {
                ScanState.Failed
            }
        }
    }

    private companion object {
        val SCAN_WINDOW = 90.days
    }
}
