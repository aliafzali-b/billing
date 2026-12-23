package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The layouts are real, but every account number and amount is made up. */
class BankPresetTest {
    private fun parse(preset: BankPreset, account: String, body: String): Pair<TransactionType, Long>? {
        val templates = preset.templates.mapIndexed { index, template ->
            if (index == 0) template.copy(sender = "BANK") else template
        }
        val card = Card(1, "Main", matchText = account, templates = templates).withFilledSenders()
        return TemplateBillParser(listOf(card)).parse(SmsMessage("BANK", body, 1))
            ?.let { it.type to it.amount.minorUnits }
    }

    @Test
    fun mellat() {
        val withdrawal = "حساب111222333\nبرداشت123,450\nمانده9,876,543\n05/01/02-11:30"
        val deposit = "حساب111222333\nواریز1,234,567\nمانده9,876,543\n05/01/02-18:57"
        assertEquals(TransactionType.WITHDRAWAL to 123_450L, parse(BankPreset.MELLAT, "111222333", withdrawal))
        assertEquals(TransactionType.DEPOSIT to 1_234_567L, parse(BankPreset.MELLAT, "111222333", deposit))
        assertNull(parse(BankPreset.MELLAT, "999", deposit))
    }

    @Test
    fun sepah() {
        val account = "1112223334445"
        val withdrawal = "بانک سپه\nبرداشت:1,025,000\nحساب : 1112223334445 \nمانده:9,876,543\n1/1-18:43\nانتقال از اينترنت"
        val deposit = "بانک سپه\nواريز:2,000,000ريال\nحساب:1112223334445\nمانده:9,876,543\n1/5-10:33"
        val groupDeposit = "بانک سپه\nپرداخت گروهي\nحساب: 1112223334445 \nمبلغ:3,456,789\n" +
            "مانده:9,876,543\nزمان:1405/1/8\n واريز گروهي ،"
        assertEquals(TransactionType.WITHDRAWAL to 1_025_000L, parse(BankPreset.SEPAH, account, withdrawal))
        assertEquals(TransactionType.DEPOSIT to 2_000_000L, parse(BankPreset.SEPAH, account, deposit))
        assertEquals(TransactionType.DEPOSIT to 3_456_789L, parse(BankPreset.SEPAH, account, groupDeposit))
    }

    @Test
    fun resalat() {
        val account = "10.1112223.1"
        val withdrawal = "10.1112223.1\n-70,000 \n01/29_19:53\nمانده: 9,876,543"
        val deposit = "10.1112223.1\n+4,567,890 \n01/11_18:53\nمانده: 9,876,543"
        assertEquals(TransactionType.WITHDRAWAL to 70_000L, parse(BankPreset.RESALAT, account, withdrawal))
        assertEquals(TransactionType.DEPOSIT to 4_567_890L, parse(BankPreset.RESALAT, account, deposit))
        assertNull(parse(BankPreset.RESALAT, account, "کد ورود - 123456"))
    }

    @Test
    fun emptySenderMeansSameAsAbove() {
        val templates = listOf(SmsTemplate("A", "x"), SmsTemplate("", "y"), SmsTemplate("B", "z"), SmsTemplate("", "w"))
        val card = Card(1, "Main", templates = templates)
        assertEquals(listOf("A", "A", "B", "B"), card.withFilledSenders().templates.map { it.sender })
        assertEquals(true, card.isComplete)
        assertEquals(false, card.copy(templates = templates.drop(1)).isComplete)
        assertNotNull(TemplateBillParser(listOf(card.withFilledSenders())).parse(SmsMessage("A", "y 5", 1)))
    }
}
