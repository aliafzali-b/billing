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
