package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.math.abs

/** A transaction that looks like the payment of an installment. Only the user can confirm it. */
data class PaymentSuggestion(val installment: Installment, val bill: Bill)

private const val MAX_DAYS_FROM_DUE = 10

/** Matches outgoing bills with the same amount to the unpaid installment with the nearest due date. */
fun suggestPayments(plans: List<InstallmentPlan>, bills: List<Bill>): List<PaymentSuggestion> {
    val usedBillIds = plans.flatMapTo(mutableSetOf()) { it.payments.values }
    val available = plans.flatMapTo(mutableListOf()) { it.unpaid }

    return bills.filter { it.type != TransactionType.DEPOSIT && it.id !in usedBillIds }
        .sortedBy(Bill::receivedAtEpochMillis)
        .mapNotNull { bill ->
            val candidates = available.filter { (plan) ->
                plan.amount.inRial() == bill.amount.inRial() && bill.id !in plan.rejectedBillIds
            }
            if (candidates.isEmpty()) return@mapNotNull null

            val paidOn = SolarDate.at(bill.receivedAtEpochMillis).toEpochDay()
            val nearest = candidates.minBy { abs(it.due.toEpochDay() - paidOn) }
            if (abs(nearest.due.toEpochDay() - paidOn) > MAX_DAYS_FROM_DUE) return@mapNotNull null
            available -= nearest
            PaymentSuggestion(nearest, bill)
        }
}

class ObservePaymentSuggestions(
    private val installmentRepository: InstallmentRepository,
    private val billRepository: BillRepository,
) {
    operator fun invoke(): Flow<List<PaymentSuggestion>> =
        combine(installmentRepository.observePlans(), billRepository.observeBills(), ::suggestPayments)
}

class ConfirmPayment(
    private val installmentRepository: InstallmentRepository,
    private val billRepository: BillRepository,
    private val autoSend: AutoSend,
) {
    suspend operator fun invoke(suggestion: PaymentSuggestion) {
        val (installment, bill) = suggestion
        installmentRepository.markPaid(installment.plan.id, installment.number, bill.id)

        val category = installment.plan.category
        if (category.isNotEmpty() && bill.details.category.isEmpty()) {
            billRepository.updateDetails(bill.id, bill.details.copy(category = category))
            autoSend.sendSoon()
        }
    }
}
