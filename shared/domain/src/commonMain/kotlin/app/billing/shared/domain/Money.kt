package app.billing.shared.domain

/** An exact amount in the currency's smallest unit, for example 1250 for USD 12.50. */
data class Money(
    val minorUnits: Long,
    val currency: Currency,
) {
    /** The exact amount as text, for example "12.50". */
    fun toDecimalString(): String {
        val fractionDigits = currency.fractionDigits
        if (fractionDigits == 0) return minorUnits.toString()
        val digits = minorUnits.toString().padStart(fractionDigits + 1, '0')
        return digits.dropLast(fractionDigits) + "." + digits.takeLast(fractionDigits)
    }
}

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

    /** Iranian toman. Not an ISO code, but the unit many people use. */
    IRT(0),
}
