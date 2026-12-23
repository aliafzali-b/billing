package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ForecastTest {
    private val today = SolarDate(1405, 10, 2)

    private fun plan(id: Long, due: SolarDate, amount: Long, isIncome: Boolean = false, category: String = "") =
        InstallmentPlan(due, id, "Plan", Money(amount, Currency.IRR), 3, category = category, isIncome = isIncome)

    private fun salary(due: SolarDate) = plan(9, due, 5_000, isIncome = true, category = SpecialCategory.SALARY)

    private fun dashboard(balance: Long? = 1_000, lastSalary: SolarDate? = null) = Dashboard(
        cards = emptyList(),
        totalBalance = balance?.let { Money(it, Currency.IRR) },
        period = Period(
            start = lastSalary ?: today.copy(day = 1),
            startsWithSalary = lastSalary != null,
            isSalaryOverdue = false,
            income = Money(0, Currency.IRR),
            spending = Money(0, Currency.IRR),
        ),
        recentBills = emptyList(),
    )

    private fun forecast(
        vararg plans: InstallmentPlan,
        dashboard: Dashboard = dashboard(),
        suggestions: List<PaymentSuggestion> = emptyList(),
    ) = forecastOf(dashboard, plans.toList(), suggestions, today)

    @Test
    fun countsEverythingExpectedBeforeTheNextSalary() {
        val forecast = forecast(
            salary(SolarDate(1405, 10, 22)),
            plan(1, SolarDate(1405, 9, 28), 100), // Overdue once and not due again before the salary.
            plan(2, SolarDate(1405, 10, 22), 200),
            plan(3, SolarDate(1405, 10, 23), 400),
            plan(4, SolarDate(1405, 10, 10), 50, isIncome = true),
            plan(5, SolarDate(1405, 11, 1), 70, isIncome = true),
        )
        assertEquals(SolarDate(1405, 10, 22), forecast?.until)
        assertEquals(listOf(1L, 2L), forecast?.installments?.map { it.plan.id })
        assertEquals(listOf(4L), forecast?.income?.map { it.plan.id })
        assertEquals(750L, forecast?.remaining?.minorUnits)
        assertEquals(37L, forecast?.perDay?.minorUnits)
    }

    @Test
    fun showsAShortage() {
        val forecast = forecast(salary(SolarDate(1405, 10, 22)), plan(1, SolarDate(1405, 10, 5), 1_300))
        assertEquals(-300L, forecast?.remaining?.minorUnits)
        assertNull(forecast?.perDay)
    }

    @Test
    fun doesNotSubtractAPaymentThatAlreadyLeftTheAccount() {
        val loan = plan(1, SolarDate(1405, 10, 1), 100)
        val bill = Bill("a", "Main", TransactionType.WITHDRAWAL, "BANK", loan.amount, 0)
        val suggestions = listOf(PaymentSuggestion(loan.installments[0], bill))
        val forecast = forecast(salary(SolarDate(1405, 10, 22)), loan, suggestions = suggestions)
        assertEquals(1_000L, forecast?.remaining?.minorUnits)
    }

    @Test
    fun waitsForALateSalaryButNotForAnOldOne() {
        assertEquals(today, forecast(salary(SolarDate(1405, 9, 28)))?.until)
        assertEquals(SolarDate(1405, 10, 15), forecast(salary(SolarDate(1405, 9, 15)))?.until)
    }

    @Test
    fun guessesTheDateFromTheLastSalary() {
        val forecast = forecast(dashboard = dashboard(lastSalary = SolarDate(1405, 9, 25)))
        assertEquals(SolarDate(1405, 10, 25), forecast?.until)
        assertEquals(true, forecast?.isDateGuessed)
    }

    @Test
    fun needsABalanceAndASalary() {
        assertNull(forecast())
        assertNull(forecast(salary(SolarDate(1405, 10, 22)), dashboard = dashboard(balance = null)))
    }
}
