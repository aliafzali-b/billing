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
)

enum class TransactionType { DEPOSIT, WITHDRAWAL, PURCHASE, TRANSFER, BILL_PAYMENT, OTHER }
