package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class InstallmentsTest {
    private val plan = InstallmentPlan(
        firstDue = SolarDate(1405, 1, 15),
        id = 1,
        title = "Loan",
        amount = Money(200, Currency.IRT),
        count = 3,
        category = "Loans",
    )

    /** Noon in UTC, so the date is the same in every time zone from -11 to +11. */
    private fun bill(id: String, day: SolarDate, rials: Long = 2000, type: TransactionType = TransactionType.WITHDRAWAL) =
        Bill(id, "Main", type, "BANK", Money(rials, Currency.IRR), day.toEpochDay() * 86_400_000 + 43_200_000)

    private fun suggestions(plan: InstallmentPlan, vararg bills: Bill) =
        suggestPayments(listOf(plan), bills.toList()).map { it.bill.id to it.installment.number }

    @Test
    fun createsOneInstallmentPerMonth() {
        assertEquals(listOf(1, 2, 3), plan.installments.map { it.due.month })
        assertEquals(listOf(1, 3), plan.copy(payments = mapOf(2 to "")).unpaid.map { it.number })
    }

    @Test
    fun suggestsTheNearestUnpaidInstallment() {
        val inFirstMonth = bill("a", SolarDate(1405, 1, 17))
        val inSecondMonth = bill("b", SolarDate(1405, 2, 13))
        assertEquals(listOf("a" to 1, "b" to 2), suggestions(plan, inSecondMonth, inFirstMonth))
    }

    @Test
    fun ignoresOtherAmountsDepositsAndFarDates() {
        val day = SolarDate(1405, 1, 15)
        assertEquals(emptyList(), suggestions(plan, bill("a", day, rials = 200)))
        assertEquals(emptyList(), suggestions(plan, bill("a", day, type = TransactionType.DEPOSIT)))
        assertEquals(emptyList(), suggestions(plan, bill("a", SolarDate(1405, 1, 30))))
    }

    @Test
    fun matchesExpectedIncomeWithDeposits() {
        val day = SolarDate(1405, 1, 15)
        val income = plan.copy(isIncome = true)
        val salary = income.copy(category = SpecialCategory.SALARY)
        val deposit = bill("a", day, type = TransactionType.DEPOSIT)
        val raisedSalary = bill("b", day, rials = 9000, type = TransactionType.DEPOSIT)
            .copy(details = BillDetails(SpecialCategory.SALARY))

        assertEquals(listOf("a" to 1), suggestions(income, deposit))
        assertEquals(emptyList(), suggestions(income, bill("a", day)))
        assertEquals(emptyList(), suggestions(income, raisedSalary))
        assertEquals(listOf("b" to 1), suggestions(salary, raisedSalary))
    }

    @Test
    fun ignoresUsedAndRejectedBills() {
        val bill = bill("a", SolarDate(1405, 1, 15))
        assertEquals(emptyList(), suggestions(plan.copy(payments = mapOf(1 to "a")), bill))
        assertEquals(emptyList(), suggestions(plan.copy(rejectedBillIds = setOf("a")), bill))
    }

    @Test
    fun remindsFromTheChosenDayUntilTheDueDate() {
        fun numbers(day: Int, plan: InstallmentPlan = this.plan) =
            installmentsToRemind(listOf(plan), SolarDate(1405, 1, day)).map { it.number }

        assertEquals(emptyList(), numbers(day = 11))
        assertEquals(listOf(1), numbers(day = 12))
        assertEquals(listOf(1), numbers(day = 15))
        assertEquals(emptyList(), numbers(day = 16))
        assertEquals(emptyList(), numbers(day = 15, plan.copy(payments = mapOf(1 to ""))))
    }

    @Test
    fun totalConvertsMixedCurrencies() {
        val toman = Money(5, Currency.IRT)
        assertEquals(Money(10, Currency.IRT), listOf(toman, toman).total())
        assertEquals(Money(53, Currency.IRR), listOf(toman, Money(3, Currency.IRR)).total())
    }

    @Test
    fun confirmingMarksTheInstallmentAndFillsAnEmptyCategory() = runTest {
        val calls = mutableListOf<String>()
        val plans = object : InstallmentRepository {
            override fun observePlans() = flowOf(listOf(plan))
            override suspend fun save(plan: InstallmentPlan) = Unit
            override suspend fun delete(planId: Long) = Unit
            override suspend fun rejectPayment(planId: Long, billId: String) = Unit
            override suspend fun markPaid(planId: Long, number: Int, billId: String) {
                calls += "paid $planId $number $billId"
            }
        }
        val bills = object : BillRepository {
            override fun observeBills(): Flow<List<Bill>> = emptyFlow()
            override fun observeCategories() = emptyFlow<List<String>>()
            override fun observeUnsentCount() = emptyFlow<Int>()
            override suspend fun save(bills: List<Bill>) = 0
            override suspend fun updateDetails(billId: String, details: BillDetails) {
                calls += "category ${details.category}"
            }
        }
        val autoSend = object : AutoSend {
            override val isEnabled = flowOf(true)
            override fun setEnabled(enabled: Boolean) = Unit
            override suspend fun sendSoon() {
                calls += "send"
            }
        }
        val confirm = ConfirmPayment(plans, bills, autoSend)
        val bill = bill("a", SolarDate(1405, 1, 15))

        confirm(PaymentSuggestion(plan.installments[0], bill))
        assertEquals(listOf("paid 1 1 a", "category Loans", "send"), calls)

        calls.clear()
        confirm(PaymentSuggestion(plan.installments[1], bill.copy(details = BillDetails(category = "Mine"))))
        assertEquals(listOf("paid 1 2 a"), calls)
    }
}
