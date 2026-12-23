package app.billing.feature.installments

import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillDetails
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.Card
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.InstallmentPlan
import app.billing.shared.domain.InstallmentReminders
import app.billing.shared.domain.InstallmentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlanEditorViewModelTest {
    private val saved = mutableListOf<InstallmentPlan>()
    private var scheduled = 0

    private val plans = object : InstallmentRepository {
        override fun observePlans() = flowOf(emptyList<InstallmentPlan>())
        override suspend fun delete(planId: Long) = Unit
        override suspend fun markPaid(planId: Long, number: Int, billId: String) = Unit
        override suspend fun rejectPayment(planId: Long, billId: String) = Unit
        override suspend fun save(plan: InstallmentPlan) {
            saved += plan
        }
    }
    private val reminders = object : InstallmentReminders {
        override fun schedule() {
            scheduled++
        }
    }
    private val cards = object : CardRepository {
        override fun observeCards() = flowOf(emptyList<Card>())
        override suspend fun save(card: Card) = Unit
        override suspend fun delete(cardId: Long) = Unit
    }
    private val bills = object : BillRepository {
        override fun observeBills() = flowOf(emptyList<Bill>())
        override fun observeCategories() = flowOf(emptyList<String>())
        override fun observeUnsentCount() = flowOf(0)
        override suspend fun save(bills: List<Bill>) = 0
        override suspend fun updateDetails(billId: String, details: BillDetails) = Unit
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun aSalaryNeedsOnlyAnAmount() {
        val viewModel = PlanEditorViewModel(InstallmentPlan.NEW_ID, plans, reminders, cards, bills)
        viewModel.setType(PlanType.SALARY)
        viewModel.setAmount("900")
        viewModel.save {}
        assertEquals(true, saved.single().isSalary)
        assertEquals(12, saved.single().count)

        viewModel.setType(PlanType.OTHER_INCOME)
        assertEquals(PlanType.OTHER_INCOME, viewModel.plan?.type)
        assertEquals(1, viewModel.plan?.count)
    }

    @Test
    fun readsLatinAndPersianDigitsAndSchedulesReminders() {
        val viewModel = PlanEditorViewModel(InstallmentPlan.NEW_ID, plans, reminders, cards, bills)
        viewModel.save {}
        assertEquals(0, saved.size)

        viewModel.edit { copy(title = "Loan") }
        viewModel.setAmount("1,5۰۰")
        viewModel.setCount("24")
        viewModel.save {}

        assertEquals("۱۵۰۰", viewModel.amountText)
        assertEquals(1500L, saved.single().amount.minorUnits)
        assertEquals(24, saved.single().count)
        assertEquals(1, scheduled)
    }
}
