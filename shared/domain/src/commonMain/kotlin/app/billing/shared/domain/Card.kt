package app.billing.shared.domain

data class Card(
    val id: Long = NEW_ID,
    val name: String = "",
    /** Text every SMS about this card contains, such as its last digits. Blank when not needed. */
    val matchText: String = "",
    val currency: Currency = Currency.IRR,
    val templates: List<SmsTemplate> = listOf(SmsTemplate()),
) {
    val isComplete: Boolean
        get() = name.isNotBlank() && templates.isNotEmpty() &&
            withFilledSenders().templates.all(SmsTemplate::isComplete)

    /** In the editor, an empty sender means "same as the template above". Call this before saving. */
    fun withFilledSenders(): Card {
        var sender = ""
        return copy(
            templates = templates.map { template ->
                if (template.sender.isNotBlank()) sender = template.sender
                template.copy(sender = sender)
            },
        )
    }

    companion object {
        const val NEW_ID = 0L
    }
}

/** An SMS from [sender] that contains [containsText] is a transaction of the given [type]. */
data class SmsTemplate(
    val sender: String = "",
    val containsText: String = "",
    /** The amount is the first number after this text. When blank, [containsText] is used instead. */
    val amountAfter: String = "",
    val type: TransactionType = TransactionType.WITHDRAWAL,
    /** Default category for new transactions. Blank when there is none. */
    val category: String = "",
) {
    val isComplete: Boolean
        get() = sender.isNotBlank() && containsText.isNotBlank()
}
