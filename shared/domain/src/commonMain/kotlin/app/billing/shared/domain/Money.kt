package app.billing.shared.domain

/** An exact amount. Rial and toman have no smaller unit in use, so [minorUnits] is the amount itself. */
data class Money(
    val minorUnits: Long,
    val currency: Currency,
)

enum class Currency {
    IRR,

    /** Iranian toman. Not an ISO code, but the unit many people use. */
    IRT,
}

/** One toman is ten rials. */
fun Money.inRial(): Long = if (currency == Currency.IRT) minorUnits * 10 else minorUnits

/** Adds amounts exactly. The result is in toman only when every amount is. */
fun List<Money>.total(): Money = if (isNotEmpty() && all { it.currency == Currency.IRT }) {
    Money(sumOf(Money::minorUnits), Currency.IRT)
} else {
    Money(sumOf(Money::inRial), Currency.IRR)
}
