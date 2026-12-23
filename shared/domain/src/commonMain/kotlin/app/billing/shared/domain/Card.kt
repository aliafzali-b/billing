package app.billing.shared.domain

/** An SMS belongs to this card when it comes from [sender] and contains [accountNumber]. */
data class Card(
    val id: Long = NEW_ID,
    val name: String = "",
    /** The number or name the bank's SMS come from. A comma separates several. */
    val sender: String = "",
    /** The account number as the SMS shows it. Blank when the SMS do not contain one. */
    val accountNumber: String = "",
    val currency: Currency = Currency.IRR,
    /** The account balance is the first number after this text. Blank when the SMS do not show it. */
    val balanceAfter: String = "مانده",
    val templates: List<SmsTemplate> = listOf(SmsTemplate()),
) {
    val isComplete: Boolean
        get() = name.isNotBlank() && sender.isNotBlank() && templates.isNotEmpty() &&
            templates.all(SmsTemplate::isComplete)

    companion object {
        const val NEW_ID = 0L
    }
}

/** An SMS of the card that contains [containsText] is a transaction of the given [type]. */
data class SmsTemplate(
    val containsText: String = "",
    /** The amount is the first number after this text. When blank, [containsText] is used instead. */
    val amountAfter: String = "",
    val type: TransactionType = TransactionType.WITHDRAWAL,
    /** Default category for new transactions. Blank when there is none. */
    val category: String = "",
) {
    val isComplete: Boolean
        get() = containsText.isNotBlank()
}
