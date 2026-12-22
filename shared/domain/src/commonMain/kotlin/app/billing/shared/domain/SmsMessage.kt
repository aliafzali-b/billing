package app.billing.shared.domain

data class SmsMessage(
    val sender: String,
    val body: String,
    val receivedAtEpochMillis: Long,
)
