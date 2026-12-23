package app.billing.shared.domain

/**
 * Ready-made templates for banks whose SMS format is known. They only fill in a new card. The user adds
 * the sender and the account number, and can change everything.
 */
enum class BankPreset(val templates: List<SmsTemplate>) {
    MELLAT(
        listOf(
            SmsTemplate(containsText = "برداشت", type = TransactionType.WITHDRAWAL),
            SmsTemplate(containsText = "واریز", type = TransactionType.DEPOSIT),
        ),
    ),
    SEPAH(
        listOf(
            SmsTemplate(containsText = "برداشت", type = TransactionType.WITHDRAWAL),
            // In a group deposit the amount comes before the word for deposit.
            SmsTemplate(containsText = "واریز گروهی", amountAfter = "مبلغ", type = TransactionType.DEPOSIT),
            SmsTemplate(containsText = "واریز", type = TransactionType.DEPOSIT),
        ),
    ),
    RESALAT(
        listOf(
            SmsTemplate(containsText = "-", type = TransactionType.WITHDRAWAL),
            SmsTemplate(containsText = "+", type = TransactionType.DEPOSIT),
        ),
    ),
}
