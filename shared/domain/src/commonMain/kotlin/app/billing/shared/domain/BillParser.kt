package app.billing.shared.domain

fun interface BillParser {
    /** Returns null when the message is not a bill. */
    fun parse(message: SmsMessage): Bill?
}
