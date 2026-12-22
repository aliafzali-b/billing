package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyTest {
    @Test
    fun formatsExactAmounts() {
        assertEquals("12.50", Money(1250, Currency.USD).toDecimalString())
        assertEquals("0.05", Money(5, Currency.USD).toDecimalString())
        assertEquals("1500000", Money(1_500_000, Currency.IRR).toDecimalString())
    }
}
