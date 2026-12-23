package app.billing.shared.domain

/** Categories that change how the dashboard counts a transaction. */
object SpecialCategory {
    const val SALARY = "حقوق"

    /** Money moved between the user's own cards is neither income nor spending. */
    const val OWN_TRANSFER = "انتقال داخلی"
}

data class Dashboard(
    val cards: List<CardBalance>,
    /** The sum of the known balances, or null when none is known. */
    val totalBalance: Money?,
    val period: Period,
    val recentBills: List<Bill>,
)

/** [bill] is the newest transaction whose SMS showed a balance. */
data class CardBalance(
    val card: Card,
    val bill: Bill?,
    /** Where the transactions do not explain the balance, or null when there is too little to compare. */
    val gaps: List<BalanceGap>? = null,
) {
    val balance: Money? get() = bill?.balance
}

/** From the last salary until now, or from the start of the month when no salary is marked. */
data class Period(
    val start: SolarDate,
    val startsWithSalary: Boolean,
    /** True when the last marked salary is so old that a newer one was probably not marked. */
    val isSalaryOverdue: Boolean,
    val income: Money,
    val spending: Money,
)

private const val RECENT_BILLS = 5

/** A second salary payment within this many days belongs to the same period. */
private const val MIN_PERIOD_DAYS = 20
private const val MAX_PERIOD_DAYS = 35

fun dashboardOf(cards: List<Card>, bills: List<Bill>, nowEpochMillis: Long): Dashboard {
    val newestFirst = bills.sortedByDescending(Bill::receivedAtEpochMillis)
    val balances = cards.map { card ->
        val cardBills = newestFirst.filter { it.cardId == card.id }
        CardBalance(card, cardBills.firstOrNull { it.balance != null }, findBalanceGaps(cardBills))
    }
    return Dashboard(
        cards = balances,
        totalBalance = balances.mapNotNull(CardBalance::balance).ifEmpty { null }?.total(),
        period = periodOf(newestFirst, SolarDate.at(nowEpochMillis)),
        recentBills = newestFirst.take(RECENT_BILLS),
    )
}

private fun periodOf(bills: List<Bill>, today: SolarDate): Period {
    val salary = lastPeriodStart(bills.filter(Bill::isSalary).sortedBy(Bill::receivedAtEpochMillis))
    val start = salary?.let { SolarDate.at(it.receivedAtEpochMillis) } ?: today.copy(day = 1)
    val (income, spending) = bills
        .filter {
            if (salary != null) {
                it.receivedAtEpochMillis >= salary.receivedAtEpochMillis
            } else {
                SolarDate.at(it.receivedAtEpochMillis) >= start
            }
        }
        .filter { it.details.category != SpecialCategory.OWN_TRANSFER }
        .partition { it.type == TransactionType.DEPOSIT }
    return Period(
        start = start,
        startsWithSalary = salary != null,
        isSalaryOverdue = today.toEpochDay() - start.toEpochDay() > MAX_PERIOD_DAYS,
        income = income.map(Bill::amount).total(),
        spending = spending.map(Bill::amount).total(),
    )
}

private fun lastPeriodStart(salaries: List<Bill>): Bill? = salaries.fold(null as Bill?) { start, salary ->
    val isSamePeriod = start != null && daysBetween(start, salary) < MIN_PERIOD_DAYS
    if (isSamePeriod) start else salary
}

private fun daysBetween(first: Bill, second: Bill): Long =
    SolarDate.at(second.receivedAtEpochMillis).toEpochDay() - SolarDate.at(first.receivedAtEpochMillis).toEpochDay()

/** The user can mark a salary with the category, a tag, or just by writing the word in the note. */
val Bill.isSalary: Boolean
    get() = type == TransactionType.DEPOSIT && details.category != SpecialCategory.OWN_TRANSFER &&
        (details.category == SpecialCategory.SALARY || SpecialCategory.SALARY in details.tags ||
            SpecialCategory.SALARY in details.note.split(' ', '\n', '،', ',', '.', ':'))
