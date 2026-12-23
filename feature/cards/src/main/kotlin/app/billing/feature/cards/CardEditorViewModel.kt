package app.billing.feature.cards

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.billing.shared.domain.BankPreset
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.Card
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.Currency
import app.billing.shared.domain.SmsMessage
import app.billing.shared.domain.SmsTemplate
import app.billing.shared.domain.TemplateBillParser
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class CardEditorViewModel(
    private val cardId: Long,
    private val repository: CardRepository,
    billRepository: BillRepository,
) : ViewModel() {
    val usedCategories = billRepository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Null while an existing card is loading. */
    var card by mutableStateOf(if (cardId == Card.NEW_ID) Card() else null)
        private set

    /** A pasted SMS for trying out the templates. It is never stored. */
    var sampleSms by mutableStateOf("")

    val sampleResult: Bill? by derivedStateOf {
        card?.withFilledSenders()?.let { card ->
            val parser = TemplateBillParser(listOf(card))
            card.templates.firstNotNullOfOrNull { parser.parse(SmsMessage(it.sender, sampleSms, 0)) }
        }
    }

    private var presetName = ""

    init {
        if (cardId != Card.NEW_ID) {
            viewModelScope.launch {
                card = repository.observeCards().first().find { it.id == cardId } ?: Card()
            }
        }
    }

    fun edit(change: Card.() -> Card) {
        card = card?.change()
    }

    /** Keeps a name the user typed, but replaces one that came from another preset. */
    fun applyPreset(preset: BankPreset, bankName: String) {
        edit {
            copy(
                name = if (name.isBlank() || name == presetName) bankName else name,
                currency = Currency.IRR,
                templates = preset.templates,
            )
        }
        presetName = bankName
    }

    fun editTemplate(index: Int, change: SmsTemplate.() -> SmsTemplate) = edit {
        copy(templates = templates.mapIndexed { i, template -> if (i == index) template.change() else template })
    }

    fun save(onDone: () -> Unit) {
        val card = card?.takeIf(Card::isComplete) ?: return
        viewModelScope.launch {
            repository.save(card.withFilledSenders())
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.delete(cardId)
            onDone()
        }
    }
}
