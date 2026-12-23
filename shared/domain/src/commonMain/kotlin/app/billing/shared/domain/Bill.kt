package app.billing.shared.domain

/**
 * A transaction found in a bank SMS. [id] is stable for a given SMS, so importing the same message
 * twice cannot create two bills.
 */
data class Bill(
    val id: String,
    val cardName: String,
    val type: TransactionType,
    val sender: String,
    val amount: Money,
    val receivedAtEpochMillis: Long,
    val details: BillDetails = BillDetails(),
    val cardId: Long = Card.NEW_ID,
    /** The account balance after this transaction, or null when the SMS does not show it clearly. */
    val balance: Money? = null,
)

/** What the user adds to a transaction. The category may start as the template's default. */
data class BillDetails(
    val category: String = "",
    val tags: List<String> = emptyList(),
    val note: String = "",
)

/** Reads tags separated by Latin or Persian commas. A leading # is optional. */
fun parseTags(text: String): List<String> =
    text.split(',', '،', '\n').map { it.trim().removePrefix("#").trim() }.filter(String::isNotEmpty).distinct()

enum class TransactionType { DEPOSIT, WITHDRAWAL, PURCHASE, TRANSFER, BILL_PAYMENT, OTHER }
