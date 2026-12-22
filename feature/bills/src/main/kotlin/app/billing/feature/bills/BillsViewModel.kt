package app.billing.feature.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.billing.core.googleauth.SheetAccess
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.BillSheet
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.ImportBillsFromSms
import app.billing.shared.domain.SendResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.days

internal data class BillsUiState(
    val bills: List<Bill> = emptyList(),
    val hasCards: Boolean = true,
    val status: Status = Status.Idle,
)

internal sealed interface Status {
    data object Idle : Status
    data object Scanning : Status
    data object Sending : Status
    data object SmsPermissionDenied : Status
    data object ScanFailed : Status
    data class Scanned(val newBills: Int) : Status
    data object GoogleSignInNeeded : Status
    data object GoogleSignInFailed : Status
    data object Offline : Status
    data object SendFailed : Status
    data class Sent(val bills: Int, val sheetUrl: String) : Status

    val isBusy: Boolean get() = this == Scanning || this == Sending
}

internal class BillsViewModel(
    billRepository: BillRepository,
    cardRepository: CardRepository,
    private val importBills: ImportBillsFromSms,
    private val billSheet: BillSheet,
) : ViewModel() {
    private val status = MutableStateFlow<Status>(Status.Idle)

    val uiState: StateFlow<BillsUiState> = combine(
        billRepository.observeBills(),
        cardRepository.observeCards().map { it.isNotEmpty() },
        status,
        ::BillsUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BillsUiState())

    fun onSmsPermissionResult(granted: Boolean) {
        if (!granted) {
            status.value = Status.SmsPermissionDenied
            return
        }
        run(busy = Status.Scanning, failed = Status.ScanFailed) {
            try {
                val since = System.currentTimeMillis() - SCAN_WINDOW.inWholeMilliseconds
                Status.Scanned(importBills(since))
            } catch (e: SecurityException) {
                Status.SmsPermissionDenied
            }
        }
    }

    fun onSheetAccessResult(access: SheetAccess) {
        when (access) {
            SheetAccess.DENIED -> status.value = Status.GoogleSignInNeeded
            SheetAccess.FAILED -> status.value = Status.GoogleSignInFailed
            SheetAccess.GRANTED -> run(busy = Status.Sending, failed = Status.SendFailed) {
                when (val result = billSheet.sendNew()) {
                    is SendResult.Success -> Status.Sent(result.sentBills, result.sheetUrl)
                    SendResult.SignInRequired -> Status.GoogleSignInNeeded
                    SendResult.Offline -> Status.Offline
                    SendResult.Failed -> Status.SendFailed
                }
            }
        }
    }

    private fun run(busy: Status, failed: Status, action: suspend () -> Status) {
        if (status.value.isBusy) return
        status.value = busy
        viewModelScope.launch {
            status.value = try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed
            }
        }
    }

    private companion object {
        val SCAN_WINDOW = 90.days
    }
}
