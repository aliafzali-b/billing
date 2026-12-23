package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TemplateBillParserTest {
    private val deposit = SmsTemplate("واریز", type = TransactionType.DEPOSIT)
    private val withdrawal = SmsTemplate("برداشت", type = TransactionType.WITHDRAWAL)
    private val card = Card(1, "Main", "20001", templates = listOf(deposit, withdrawal))

    private fun parse(body: String, vararg cards: Card = arrayOf(card), sender: String = "20001", at: Long = 1) =
        TemplateBillParser(cards.toList()).parse(SmsMessage(sender, body, at))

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
    fun accountNumberSeparatesCardsOfTheSameBank() {
        val first = card.copy(name = "First", accountNumber = "1111")
        val second = card.copy(name = "Second", accountNumber = "۲۲۲۲")
        assertEquals("Second", parse("کارت 2222 واریز 5,000", first, second)?.cardName)
        assertNull(parse("کارت 3333 واریز 5,000", first, second))
    }

    @Test
    fun senderIgnoresCountryPrefixAndCase() {
        assertNotNull(parse("واریز 5,000", sender = "+9820001"))
        assertNotNull(parse("واریز 5,000", card.copy(sender = "My Bank"), sender = "MYBANK"))
        assertNotNull(parse("واریز 5,000", card.copy(sender = "Bank Mellat"), sender = "BANK-MELLAT"))
        assertNull(parse("واریز 5,000", card.copy(sender = "Bank Mellat"), sender = "BankMelli"))
        assertNotNull(parse("واریز 5,000", card.copy(sender = "30003، 20001")))
        assertNull(parse("واریز 5,000", sender = "20002"))
        assertNull(parse("واریز 5,000", card.copy(sender = ""), sender = ""))
    }

    @Test
    fun ignoresMessagesWithoutTextOrAmount() {
        assertNull(parse("رمز پویا 123456"))
        assertNull(parse("واریز انجام شد"))
        assertNull(parse("واریز 5,000", card.copy(templates = listOf(deposit.copy(containsText = "")))))
    }

    @Test
    fun accountNumberIsNeverTheAmountOrTheType() {
        val withAccount = card.copy(accountNumber = "12-345", templates = listOf(withdrawal.copy(containsText = "-"), deposit))
        assertEquals(5000, parse("واریز به حساب 12-345 مبلغ 5,000", withAccount)?.amount?.minorUnits)
        assertEquals(TransactionType.DEPOSIT, parse("حساب 12-345 واریز 5,000", withAccount)?.type)
        assertNull(parse("واریز به حساب 12-345", withAccount))
        // The same digits inside a longer number are not the account number.
        assertEquals(1234567, parse("حساب 123 واریز 1234567", card.copy(accountNumber = "123"))?.amount?.minorUnits)
    }

    @Test
    fun readsTheBalanceOnlyWhenItIsClear() {
        fun balance(end: String, card: Card = this.card) = parse("واریز 5,000 $end", card)?.balance?.minorUnits
        assertEquals(9_876_543, balance("مانده9,876,543 05/01/02"))
        assertEquals(700, balance("موجودی: 700", card.copy(balanceAfter = "موجودی")))
        assertNull(balance("05/01/02-11:30"))
        assertNull(balance("مانده -700"))
        assertNull(balance("مانده در این پیامک اعلام نمی‌شود 05/01/02"))
        assertNull(balance("مانده 700", card.copy(balanceAfter = "")))
        assertEquals(1, parse("واریز 5,000")?.cardId)
    }

    @Test
    fun rejectsUnclearNumbers() {
        assertEquals(1000, parse("واریز 1,000.")?.amount?.minorUnits)
        assertEquals(1234567, parse("واریز 1.234.567")?.amount?.minorUnits)
        assertNull(parse("واریز 12.50"))
        assertNull(parse("واریز 1.2.3.4"))
        assertNull(parse("واریز 99999999999999999999"))
    }

    @Test
    fun idIsStableAndDistinct() {
        val id = assertNotNull(parse("واریز 5,000")).id
        assertEquals(id, parse("واریز 5,000", card.copy(name = "Renamed"))?.id)
        assertNotEquals(id, parse("واریز 5,000", at = 2)?.id)
    }
}
