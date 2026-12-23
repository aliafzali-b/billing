package app.billing.feature.installments

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.Card
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.InstallmentPlan
import app.billing.shared.domain.InstallmentReminders
import app.billing.shared.domain.InstallmentRepository
import app.billing.shared.domain.SolarDate
import app.billing.shared.domain.SpecialCategory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal enum class PlanType { INSTALLMENT, SALARY, OTHER_INCOME }

internal val InstallmentPlan.type: PlanType
    get() = when {
        isSalary -> PlanType.SALARY
        isIncome -> PlanType.OTHER_INCOME
        else -> PlanType.INSTALLMENT
    }

internal class PlanEditorViewModel(
    private val planId: Long,
    private val repository: InstallmentRepository,
    private val reminders: InstallmentReminders,
    cardRepository: CardRepository,
    billRepository: BillRepository,
) : ViewModel() {
    val today = SolarDate.at(System.currentTimeMillis())

    /** Null while an existing plan is loading. */
    var plan by mutableStateOf(if (planId == InstallmentPlan.NEW_ID) InstallmentPlan(firstDue = today) else null)
        private set

    // Kept as text, so the fields can be empty while the user types.
    var amountText by mutableStateOf("")
        private set
    var countText by mutableStateOf("")
        private set

    val cardNames = cardRepository.observeCards().map { it.map(Card::name) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val usedCategories = billRepository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        val new = plan
        if (new != null) {
            countText = persianDigits(new.count.toString())
        } else {
            viewModelScope.launch {
                val stored = repository.observePlans().first().find { it.id == planId } ?: return@launch
                amountText = persianDigits(stored.amount.minorUnits.toString())
                countText = persianDigits(stored.count.toString())
                plan = stored
            }
        }
    }

    fun edit(change: InstallmentPlan.() -> InstallmentPlan) {
        plan = plan?.change()
    }

    fun setAmount(text: String) {
        amountText = persianDigits(text.take(MAX_AMOUNT_DIGITS))
        edit { copy(amount = amount.copy(minorUnits = numberIn(amountText))) }
    }

    fun setCount(text: String) {
        countText = persianDigits(text.take(MAX_COUNT_DIGITS))
        edit { copy(count = numberIn(countText).toInt()) }
    }

    fun setType(type: PlanType) {
        if (type == plan?.type) return
        edit {
            copy(
                isIncome = type != PlanType.INSTALLMENT,
                category = when {
                    type == PlanType.SALARY -> SpecialCategory.SALARY
                    category == SpecialCategory.SALARY -> ""
                    else -> category
                },
                title = if (type == PlanType.SALARY) title.ifBlank { SpecialCategory.SALARY } else title,
            )
        }
        // Most other income comes once.
        if (planId == InstallmentPlan.NEW_ID) setCount(if (type == PlanType.OTHER_INCOME) "1" else "12")
    }

    fun setPaid(number: Int, isPaid: Boolean) = edit {
        copy(payments = if (isPaid) payments + (number to "") else payments - number)
    }

    fun save(onDone: () -> Unit) {
        val plan = plan?.takeIf(InstallmentPlan::isComplete) ?: return
        viewModelScope.launch {
            repository.save(plan)
            reminders.schedule()
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.delete(planId)
            onDone()
        }
    }

    private companion object {
        const val MAX_AMOUNT_DIGITS = 15
        const val MAX_COUNT_DIGITS = 3
    }
}

/** Keeps only the digits of any script and writes them in Persian. */
private fun persianDigits(text: String): String =
    text.filter(Char::isDigit).map { '۰' + it.digitToInt() }.joinToString("")

private fun numberIn(digits: String): Long = digits.fold(0L) { number, digit -> number * 10 + digit.digitToInt() }
