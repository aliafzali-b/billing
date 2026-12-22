package app.billing.shared.domain

interface SmsSource {
    suspend fun readSince(epochMillis: Long): List<SmsMessage>
}
