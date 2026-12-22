package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class KeywordBillParserTest {
    private val parser = KeywordBillParser()

    private fun sms(body: String, at: Long = 1_000) = SmsMessage("ACME", body, at)

    private fun amountOf(body: String) = parser.parse(sms(body))?.amount

    @Test
    fun readsAmountWithCodeBeforeOrAfter() {
        assertEquals(Money(1250, Currency.USD), amountOf("Your bill is USD 12.50"))
        assertEquals(Money(1250, Currency.USD), amountOf("Payment of 12.50 usd received"))
    }

    @Test
    fun doesNotMistakeInvoiceNumberForAmount() {
        assertEquals(Money(1250, Currency.USD), amountOf("Invoice 45 USD 12.50 is due"))
    }

    @Test
    fun readsGroupedAmounts() {
        assertEquals(Money(123450, Currency.USD), amountOf("Invoice USD 1,234.50 is due"))
        assertEquals(Money(123450, Currency.EUR), amountOf("Invoice EUR 1.234,50 is due"))
        assertEquals(Money(12345600, Currency.INR), amountOf("INR 1,23,456 debited"))
        assertEquals(Money(100000, Currency.USD), amountOf("Bill: USD 1,000"))
    }

    @Test
    fun currencyWithoutFractionKeepsWholeUnits() {
        assertEquals(Money(1500000, Currency.IRR), amountOf("Bill 1,500,000 IRR"))
    }

    @Test
    fun padsSingleFractionDigit() {
        assertEquals(Money(1250, Currency.USD), amountOf("Paid USD 12.5"))
    }

    @Test
    fun ignoresSentencePunctuationAfterAmount() {
        assertEquals(Money(4000, Currency.USD), amountOf("You paid USD 40. Thank you"))
    }

    @Test
    fun ignoresMessagesThatAreNotBills() {
        assertNull(parser.parse(sms("See you at 5")))
        assertNull(parser.parse(sms("Win USD 500 today!")))
        assertNull(parser.parse(sms("OTP 1234 for your payment of USD 50")))
        assertNull(parser.parse(sms("Your bill is ready")))
    }

    @Test
    fun rejectsMalformedAndOverflowingAmounts() {
        assertNull(amountOf("Bill USD 1.2.3.4"))
        assertNull(amountOf("Bill USD 99999999999999999999"))
    }

    @Test
    fun idIsStableAndDistinct() {
        val first = assertNotNull(parser.parse(sms("Bill USD 5")))
        assertEquals(first.id, parser.parse(sms("Bill USD 5"))?.id)
        assertNotEquals(first.id, parser.parse(sms("Bill USD 5", at = 2_000))?.id)
    }
}
