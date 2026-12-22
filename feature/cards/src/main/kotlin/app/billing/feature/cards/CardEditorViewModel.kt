package app.billing.feature.cards

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.billing.shared.domain.Bill
import app.billing.shared.domain.Card
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.SmsMessage
import app.billing.shared.domain.SmsTemplate
import app.billing.shared.domain.TemplateBillParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class CardEditorViewModel(
    private val cardId: Long,
    private val repository: CardRepository,
) : ViewModel() {
    /** Null while an existing card is loading. */
    var card by mutableStateOf(if (cardId == Card.NEW_ID) Card() else null)
        private set

    /** A pasted SMS for trying out the templates. It is never stored. */
    var sampleSms by mutableStateOf("")

    val sampleResult: Bill? by derivedStateOf {
        card?.let { card ->
            val parser = TemplateBillParser(listOf(card))
            card.templates.firstNotNullOfOrNull { parser.parse(SmsMessage(it.sender, sampleSms, 0)) }
        }
    }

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

    fun editTemplate(index: Int, change: SmsTemplate.() -> SmsTemplate) = edit {
        copy(templates = templates.mapIndexed { i, template -> if (i == index) template.change() else template })
    }

    fun save(onDone: () -> Unit) {
        val card = card?.takeIf(Card::isComplete) ?: return
        viewModelScope.launch {
            repository.save(card)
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
