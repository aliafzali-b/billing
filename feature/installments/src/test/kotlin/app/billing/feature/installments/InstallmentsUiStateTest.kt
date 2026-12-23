package app.billing.feature.installments

import app.billing.shared.domain.Currency
import app.billing.shared.domain.InstallmentPlan
import app.billing.shared.domain.Money
import app.billing.shared.domain.SolarDate
import org.junit.Assert.assertEquals
import org.junit.Test

class InstallmentsUiStateTest {
    private fun plan(id: Long, day: Int, amount: Long) =
        InstallmentPlan(SolarDate(1405, 9, day), id, "Plan $id", Money(amount, Currency.IRR), count = 12)

    @Test
    fun separatesOverdueAndAddsUpEachMonth() {
        val plans = listOf(plan(1, day = 20, amount = 100), plan(2, day = 5, amount = 30))
        val state = installmentsUiState(plans, emptyList(), today = SolarDate(1405, 9, 10))

        assertEquals(listOf(2L), state.overdue.map { it.plan.id })
        assertEquals(6, state.months.size)
        assertEquals(SolarDate(1405, 9, 1), state.months[0].firstDay)
        assertEquals(100L, state.months[0].toPay?.minorUnits)
        assertEquals(null, state.months[0].toReceive)
        assertEquals(listOf(2L, 1L), state.months[1].installments.map { it.plan.id })
        assertEquals(130L, state.months[1].toPay?.minorUnits)
    }

    @Test
    fun keepsIncomeApartFromInstallments() {
        val plans = listOf(plan(1, day = 20, amount = 100), plan(2, day = 25, amount = 900).copy(isIncome = true))
        val month = installmentsUiState(plans, emptyList(), today = SolarDate(1405, 9, 10)).months.first()
        assertEquals(100L, month.toPay?.minorUnits)
        assertEquals(900L, month.toReceive?.minorUnits)
    }

    @Test
    fun anInstallmentDueTodayIsNotOverdue() {
        val state = installmentsUiState(listOf(plan(1, day = 10, amount = 1)), emptyList(), SolarDate(1405, 9, 10))
        assertEquals(0, state.overdue.size)
    }
}
