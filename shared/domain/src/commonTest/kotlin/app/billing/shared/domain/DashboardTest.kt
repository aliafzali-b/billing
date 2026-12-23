package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DashboardTest {
    private val main = Card(1, "Main")
    private val other = Card(2, "Other")
    private val today = SolarDate(1405, 10, 2)

    /** Noon in UTC, so the date is the same in every time zone from -11 to +11. */
    private fun at(date: SolarDate) = date.toEpochDay() * 86_400_000 + 43_200_000

    private fun bill(
        date: SolarDate,
        amount: Long,
        type: TransactionType = TransactionType.WITHDRAWAL,
        details: BillDetails = BillDetails(),
        cardId: Long = 1,
        balance: Long? = null,
    ) = Bill(
        id = "$date $amount",
        cardName = "Main",
        type = type,
        sender = "BANK",
        amount = Money(amount, Currency.IRR),
        receivedAtEpochMillis = at(date),
        details = details,
        cardId = cardId,
        balance = balance?.let { Money(it, Currency.IRR) },
    )

    private fun salary(date: SolarDate, amount: Long, details: BillDetails = BillDetails(SpecialCategory.SALARY)) =
        bill(date, amount, TransactionType.DEPOSIT, details)

    private fun period(vararg bills: Bill) = dashboardOf(listOf(main), bills.toList(), at(today)).period

    @Test
    fun usesTheNewestKnownBalanceOfEachCard() {
        val dashboard = dashboardOf(
            listOf(main, other, Card(3, "Empty")),
            listOf(
                bill(SolarDate(1405, 9, 1), 1, balance = 500),
                bill(SolarDate(1405, 9, 5), 2, balance = 300),
                bill(SolarDate(1405, 9, 6), 3),
                bill(SolarDate(1405, 8, 1), 4, cardId = 2, balance = 40),
            ),
            at(today),
        )
        assertEquals(listOf(300L, 40L, null), dashboard.cards.map { it.balance?.minorUnits })
        assertEquals(340L, dashboard.totalBalance?.minorUnits)
        assertNull(dashboardOf(listOf(main), emptyList(), at(today)).totalBalance)
    }

    @Test
    fun countsFromTheLastSalary() {
        val period = period(
            salary(SolarDate(1405, 8, 25), 900),
            bill(SolarDate(1405, 9, 20), 70),
            salary(SolarDate(1405, 9, 25), 1000),
            bill(SolarDate(1405, 9, 28), 30),
            bill(SolarDate(1405, 10, 1), 20),
            bill(SolarDate(1405, 10, 1), 5, TransactionType.DEPOSIT),
        )
        assertEquals(SolarDate(1405, 9, 25), period.start)
        assertEquals(true, period.startsWithSalary)
        assertEquals(1005L, period.income.minorUnits)
        assertEquals(50L, period.spending.minorUnits)
    }

    @Test
    fun aSecondSalaryPaymentSoonAfterStaysInThePeriod() {
        val period = period(salary(SolarDate(1405, 9, 25), 600), salary(SolarDate(1405, 9, 29), 400))
        assertEquals(SolarDate(1405, 9, 25), period.start)
        assertEquals(1000L, period.income.minorUnits)
    }

    @Test
    fun recognisesSalaryInTagsAndNotesOfDepositsOnly() {
        val date = SolarDate(1405, 9, 25)
        assertEquals(true, salary(date, 1, BillDetails(tags = listOf("حقوق"))).isSalary)
        assertEquals(true, salary(date, 1, BillDetails(note = "حقوق آذر")).isSalary)
        assertEquals(false, salary(date, 1, BillDetails(note = "هدیه")).isSalary)
        assertEquals(false, bill(date, 1, details = BillDetails(SpecialCategory.SALARY)).isSalary)
    }

    @Test
    fun withoutSalaryCountsFromTheStartOfTheMonth() {
        val period = period(bill(SolarDate(1405, 9, 30), 70), bill(SolarDate(1405, 10, 1), 20))
        assertEquals(SolarDate(1405, 10, 1), period.start)
        assertEquals(false, period.startsWithSalary)
        assertEquals(20L, period.spending.minorUnits)
    }

    @Test
    fun ignoresTransfersBetweenOwnCards() {
        val details = BillDetails(SpecialCategory.OWN_TRANSFER)
        val date = SolarDate(1405, 10, 1)
        val period = period(bill(date, 70, details = details), bill(date, 71, TransactionType.DEPOSIT, details))
        assertEquals(0L, period.income.minorUnits)
        assertEquals(0L, period.spending.minorUnits)
    }

    @Test
    fun noticesWhenANewSalaryWasProbablyNotMarked() {
        assertEquals(false, period(salary(SolarDate(1405, 9, 1), 1)).isSalaryOverdue)
        assertEquals(true, period(salary(SolarDate(1405, 8, 20), 1)).isSalaryOverdue)
    }
}
