package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow

interface InstallmentRepository {
    fun observePlans(): Flow<List<InstallmentPlan>>

    /** Adds the plan when its ID is [InstallmentPlan.NEW_ID], otherwise replaces it with its payments. */
    suspend fun save(plan: InstallmentPlan)

    suspend fun delete(planId: Long)

    /** [billId] is blank when the user marks the installment by hand. */
    suspend fun markPaid(planId: Long, number: Int, billId: String = "")

    /** Remembers that a bill does not belong to the plan, so it is not suggested again. */
    suspend fun rejectPayment(planId: Long, billId: String)
}

/** Reminds the user of unpaid installments once a day. */
interface InstallmentReminders {
    fun schedule()
}
