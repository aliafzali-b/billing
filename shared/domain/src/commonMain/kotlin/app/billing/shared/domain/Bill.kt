package app.billing.shared.domain

/** [id] is stable for a given SMS, so importing the same message twice cannot create two bills. */
data class Bill(
    val id: String,
    val sender: String,
    val amount: Money,
    val receivedAtEpochMillis: Long,
)
