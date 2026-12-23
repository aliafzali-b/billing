package app.billing.shared.domain

/** Money that is expected once a month: a loan or purchase to pay back, or an income such as a salary. */
data class InstallmentPlan(
    val firstDue: SolarDate,
    val id: Long = NEW_ID,
    val title: String = "",
    /** The amount of one installment. */
    val amount: Money = Money(0, Currency.IRR),
    val count: Int = 12,
    /** Reminders start this many days before the due date. */
    val reminderDays: Int = 3,
    /** Only shown to the user. Blank when not chosen. */
    val cardName: String = "",
    /** Given to the transaction that pays an installment, unless it has a category already. */
    val category: String = "",
    /** The paid installment numbers, each with its bill ID. The ID is blank when the user marked it by hand. */
    val payments: Map<Int, String> = emptyMap(),
    /** Bills the user said do not belong to this plan. */
    val rejectedBillIds: Set<String> = emptySet(),
    /** Money that comes in. "Paid" then means received. */
    val isIncome: Boolean = false,
) {
    val isSalary: Boolean
        get() = isIncome && category == SpecialCategory.SALARY

    val isComplete: Boolean
        get() = title.isNotBlank() && amount.minorUnits > 0 && count in 1..MAX_COUNT

    val installments: List<Installment>
        get() = (1..count).map { number -> Installment(this, number, firstDue.plusMonths(number - 1)) }

    val unpaid: List<Installment>
        get() = installments.filterNot(Installment::isPaid)

    companion object {
        const val NEW_ID = 0L
        const val MAX_COUNT = 480
    }
}

/** [number] starts at 1. */
data class Installment(val plan: InstallmentPlan, val number: Int, val due: SolarDate) {
    val isPaid: Boolean get() = number in plan.payments
}

/** Unpaid installments that are due soon enough to remind the user about today. */
fun installmentsToRemind(plans: List<InstallmentPlan>, today: SolarDate): List<Installment> =
    plans.flatMap(InstallmentPlan::unpaid).filter { installment ->
        installment.due.toEpochDay() - today.toEpochDay() in 0..installment.plan.reminderDays
    }
