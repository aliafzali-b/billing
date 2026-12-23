package app.billing.feature.installments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.billing.shared.domain.ConfirmPayment
import app.billing.shared.domain.Installment
import app.billing.shared.domain.InstallmentPlan
import app.billing.shared.domain.InstallmentRepository
import app.billing.shared.domain.Money
import app.billing.shared.domain.ObservePaymentSuggestions
import app.billing.shared.domain.PaymentSuggestion
import app.billing.shared.domain.SolarDate
import app.billing.shared.domain.total
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val SHOWN_MONTHS = 6

internal data class InstallmentsUiState(
    val plans: List<InstallmentPlan>,
    val suggestions: List<PaymentSuggestion>,
    val overdue: List<Installment>,
    val months: List<Month>,
) {
    /** The unpaid installments of one month that are not overdue. */
    data class Month(val firstDay: SolarDate, val installments: List<Installment>) {
        /** Null when there is nothing to pay. */
        val toPay: Money? get() = totalOf(isIncome = false)

        /** Null when no income is expected. */
        val toReceive: Money? get() = totalOf(isIncome = true)

        private fun totalOf(isIncome: Boolean): Money? =
            installments.filter { it.plan.isIncome == isIncome }.map { it.plan.amount }.ifEmpty { null }?.total()
    }
}

internal fun installmentsUiState(
    plans: List<InstallmentPlan>,
    suggestions: List<PaymentSuggestion>,
    today: SolarDate,
): InstallmentsUiState {
    val unpaid = plans.flatMap(InstallmentPlan::unpaid).sortedBy(Installment::due)
    val (overdue, upcoming) = unpaid.partition { it.due < today }
    val end = today.copy(day = 1).plusMonths(SHOWN_MONTHS)
    return InstallmentsUiState(
        plans = plans,
        suggestions = suggestions,
        overdue = overdue,
        months = upcoming.filter { it.due < end }
            .groupBy { it.due.copy(day = 1) }
            .map { (firstDay, installments) -> InstallmentsUiState.Month(firstDay, installments) },
    )
}

internal class InstallmentsViewModel(
    private val repository: InstallmentRepository,
    observeSuggestions: ObservePaymentSuggestions,
    private val confirmPayment: ConfirmPayment,
) : ViewModel() {
    /** Null while loading. */
    val uiState: StateFlow<InstallmentsUiState?> =
        combine(repository.observePlans(), observeSuggestions()) { plans, suggestions ->
            installmentsUiState(plans, suggestions, SolarDate.at(System.currentTimeMillis()))
        }.stateIn<InstallmentsUiState?>(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun confirm(suggestion: PaymentSuggestion) {
        viewModelScope.launch { confirmPayment(suggestion) }
    }

    fun reject(suggestion: PaymentSuggestion) {
        viewModelScope.launch {
            repository.rejectPayment(suggestion.installment.plan.id, suggestion.bill.id)
        }
    }

    fun markPaid(installment: Installment) {
        viewModelScope.launch { repository.markPaid(installment.plan.id, installment.number) }
    }
}
