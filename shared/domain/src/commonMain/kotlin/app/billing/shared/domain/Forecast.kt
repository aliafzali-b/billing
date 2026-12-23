package app.billing.shared.domain

/** What is left of the current balance when the next salary arrives, before everyday spending. */
data class Forecast(
    val until: SolarDate,
    /** True when no salary is planned, and the date is one month after the last one. */
    val isDateGuessed: Boolean,
    val daysLeft: Int,
    val balance: Money,
    /** Planned income before the salary, without the salary itself. */
    val income: List<Installment>,
    /** Includes unpaid installments from before today. */
    val installments: List<Installment>,
) {
    /** Negative when the money is not enough. */
    val remaining: Money
        get() = (listOf(balance) + income.map { it.plan.amount } +
            installments.map { with(it.plan.amount) { copy(minorUnits = -minorUnits) } }).total()

    /** How much can be spent each day, or null when nothing is left or the salary is due today. */
    val perDay: Money?
        get() = remaining.takeIf { it.minorUnits > 0 && daysLeft > 0 }
            ?.let { it.copy(minorUnits = it.minorUnits / daysLeft) }
}

/** A planned salary that is this late was probably received and not marked. */
private const val MAX_SALARY_DELAY_DAYS = 10

/** Returns null when the balance or the date of the next salary is unknown. */
fun forecastOf(
    dashboard: Dashboard,
    plans: List<InstallmentPlan>,
    suggestions: List<PaymentSuggestion>,
    today: SolarDate,
): Forecast? {
    val balance = dashboard.totalBalance ?: return null
    // The money of a suggested payment has already moved, so the balance includes it.
    val alreadyMoved = suggestions.mapTo(mutableSetOf(), PaymentSuggestion::installment)
    val expected = plans.flatMap(InstallmentPlan::unpaid).filter { it !in alreadyMoved }.sortedBy(Installment::due)

    val planned = expected.firstOrNull {
        it.plan.isSalary && today.toEpochDay() - it.due.toEpochDay() <= MAX_SALARY_DELAY_DAYS
    }?.due
    val guessed = dashboard.period.takeIf(Period::startsWithSalary)?.start?.plusMonths(1)?.takeIf { it > today }
    val until = maxOf(planned ?: guessed ?: return null, today)

    return Forecast(
        until = until,
        isDateGuessed = planned == null,
        daysLeft = (until.toEpochDay() - today.toEpochDay()).toInt(),
        balance = balance,
        // An income from before today is either in the balance already or uncertain.
        income = expected.filter { it.plan.isIncome && !it.plan.isSalary && it.due >= today && it.due < until },
        installments = expected.filter { !it.plan.isIncome && it.due <= until },
    )
}
