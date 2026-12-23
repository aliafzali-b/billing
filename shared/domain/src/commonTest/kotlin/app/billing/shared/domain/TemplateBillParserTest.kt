package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TemplateBillParserTest {
    private val deposit = SmsTemplate("20001", "واریز", type = TransactionType.DEPOSIT)
    private val withdrawal = SmsTemplate("20001", "برداشت", type = TransactionType.WITHDRAWAL)
    private val card = Card(1, "Main", templates = listOf(deposit, withdrawal))

    private fun parse(body: String, vararg cards: Card = arrayOf(card), sender: String = "20001", at: Long = 1) =
        TemplateBillParser(cards.toList()).parse(SmsMessage(sender, body, at))

    private fun usd(body: String) =
        parse(body, card.copy(currency = Currency.USD, templates = listOf(SmsTemplate("20001", "paid"))))?.amount

    @Test
    fun templateDecidesTheType() {
        val first = assertNotNull(parse("حساب 1234\nواریز: 1,500,000\nمانده: 9,000,000"))
        assertEquals(TransactionType.DEPOSIT, first.type)
        assertEquals("Main", first.cardName)
        assertEquals(Money(1_500_000, Currency.IRR), first.amount)
        assertEquals(TransactionType.WITHDRAWAL, parse("برداشت 200,000 ریال")?.type)
    }

    @Test
    fun templateSetsTheDefaultCategory() {
        val salary = card.copy(templates = listOf(deposit.copy(category = "حقوق"), withdrawal))
        assertEquals("حقوق", parse("واریز 5,000", salary)?.details?.category)
        assertEquals(BillDetails(), parse("برداشت 5,000", salary)?.details)
        assertNull(parse("موجودی 5,000", salary))
    }

    @Test
    fun readsPersianDigitsAndArabicLetters() {
        assertEquals(1_500_000, parse("واريز: ۱٬۵۰۰٬۰۰۰")?.amount?.minorUnits)
        assertEquals(2500, parse("واریز \u200F٢٥٠٠")?.amount?.minorUnits)
    }

    @Test
    fun amountCanFollowAnotherText() {
        val template = withdrawal.copy(amountAfter = "مبلغ")
        val body = "برداشت از کارت 6037 مبلغ: 350,000 ریال"
        assertEquals(350_000, parse(body, card.copy(templates = listOf(template)))?.amount?.minorUnits)
    }

    @Test
    fun matchTextSeparatesCardsOfTheSameBank() {
        val first = card.copy(name = "First", matchText = "1111")
        val second = card.copy(name = "Second", matchText = "۲۲۲۲")
        assertEquals("Second", parse("کارت 2222 واریز 5,000", first, second)?.cardName)
        assertNull(parse("کارت 3333 واریز 5,000", first, second))
    }

    @Test
    fun senderIgnoresCountryPrefixAndCase() {
        assertNotNull(parse("واریز 5,000", sender = "+9820001"))
        assertNotNull(parse("واریز 5,000", card.copy(templates = listOf(deposit.copy(sender = "My Bank"))), sender = "MYBANK"))
        assertNull(parse("واریز 5,000", sender = "20002"))
    }

    @Test
    fun ignoresMessagesWithoutTextOrAmount() {
        assertNull(parse("رمز پویا 123456"))
        assertNull(parse("واریز انجام شد"))
        assertNull(parse("واریز 5,000", card.copy(templates = listOf(deposit.copy(containsText = "")))))
    }

    @Test
    fun readsFractionsAndRejectsUnclearNumbers() {
        assertEquals(1250, usd("paid 12.50")?.minorUnits)
        assertEquals(1250, usd("paid 12.5")?.minorUnits)
        assertEquals(123450, usd("paid 1,234.50.")?.minorUnits)
        assertEquals(123450, usd("paid 1.234,50")?.minorUnits)
        assertEquals(100000, usd("paid 1,000")?.minorUnits)
        assertNull(usd("paid 1.2.3.4"))
        assertNull(usd("paid 99999999999999999999"))
    }

    @Test
    fun idIsStableAndDistinct() {
        val id = assertNotNull(parse("واریز 5,000")).id
        assertEquals(id, parse("واریز 5,000", card.copy(name = "Renamed"))?.id)
        assertNotEquals(id, parse("واریز 5,000", at = 2)?.id)
    }
}
