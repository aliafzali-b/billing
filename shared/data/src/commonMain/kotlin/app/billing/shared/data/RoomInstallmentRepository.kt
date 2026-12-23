package app.billing.shared.data

import app.billing.shared.database.BillingDatabase
import app.billing.shared.database.InstallmentPaymentEntity
import app.billing.shared.database.InstallmentPlanEntity
import app.billing.shared.database.InstallmentPlanWithPayments
import app.billing.shared.database.InstallmentRejectionEntity
import app.billing.shared.domain.Currency
import app.billing.shared.domain.InstallmentPlan
import app.billing.shared.domain.InstallmentRepository
import app.billing.shared.domain.Money
import app.billing.shared.domain.SolarDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomInstallmentRepository(database: BillingDatabase) : InstallmentRepository {
    private val dao = database.installmentDao()

    override fun observePlans(): Flow<List<InstallmentPlan>> =
        dao.observeAll().map { plans -> plans.map(InstallmentPlanWithPayments::toDomain) }

    override suspend fun save(plan: InstallmentPlan) = dao.save(
        plan = InstallmentPlanEntity(
            id = plan.id,
            title = plan.title.trim(),
            amountMinorUnits = plan.amount.minorUnits,
            currencyCode = plan.amount.currency.name,
            firstDueEpochDay = plan.firstDue.toEpochDay(),
            count = plan.count,
            reminderDays = plan.reminderDays,
            cardName = plan.cardName,
            category = plan.category.trim(),
            isIncome = plan.isIncome,
        ),
        // The number of installments may have become smaller.
        payments = plan.payments.filterKeys { it <= plan.count }
            .map { (number, billId) -> InstallmentPaymentEntity(plan.id, number, billId) },
    )

    override suspend fun delete(planId: Long) = dao.delete(planId)

    override suspend fun markPaid(planId: Long, number: Int, billId: String) =
        dao.markPaid(InstallmentPaymentEntity(planId, number, billId))

    override suspend fun rejectPayment(planId: Long, billId: String) =
        dao.reject(InstallmentRejectionEntity(planId, billId))
}

private fun InstallmentPlanWithPayments.toDomain() = InstallmentPlan(
    firstDue = SolarDate.fromEpochDay(plan.firstDueEpochDay),
    id = plan.id,
    title = plan.title,
    amount = Money(plan.amountMinorUnits, Currency.valueOf(plan.currencyCode)),
    count = plan.count,
    reminderDays = plan.reminderDays,
    cardName = plan.cardName,
    category = plan.category,
    payments = payments.associate { it.number to it.billId },
    rejectedBillIds = rejections.mapTo(mutableSetOf()) { it.billId },
    isIncome = plan.isIncome,
)
