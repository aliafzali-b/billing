package app.billing.shared.domain

/** An exact amount in the currency's smallest unit, for example 1250 for USD 12.50. */
data class Money(
    val minorUnits: Long,
    val currency: Currency,
)

enum class Currency(val fractionDigits: Int) {
    USD(2),
    EUR(2),
    GBP(2),
    AED(2),
    SAR(2),
    INR(2),
    PKR(2),
    TRY(2),
    IRR(0),
}
