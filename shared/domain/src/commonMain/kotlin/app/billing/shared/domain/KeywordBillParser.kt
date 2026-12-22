package app.billing.shared.domain

/**
 * A starting point that recognises English messages containing a billing word and an amount next to
 * a currency code. Replace or extend it with rules based on real messages from your senders.
 */
class KeywordBillParser : BillParser {

    override fun parse(message: SmsMessage): Bill? {
        val body = message.body
        if (OTP_WORDS.containsMatchIn(body) || !BILL_WORDS.containsMatchIn(body)) return null

        val amount = AMOUNT.findAll(body).firstNotNullOfOrNull(::toMoney) ?: return null
        return Bill(
            id = stableId(message),
            sender = message.sender,
            amount = amount,
            receivedAtEpochMillis = message.receivedAtEpochMillis,
        )
    }

    private fun toMoney(match: MatchResult): Money? {
        val (codeBefore, numberAfter, numberBefore, codeAfter) = match.destructured
        val currency = Currency.valueOf(codeBefore.ifEmpty { codeAfter }.uppercase())
        val number = numberAfter.ifEmpty { numberBefore }
        return parseMinorUnits(number, currency.fractionDigits)?.let { Money(it, currency) }
    }

    /** Handles both 1,234.50 and 1.234,50. Returns null when the number is ambiguous or too large. */
    private fun parseMinorUnits(number: String, fractionDigits: Int): Long? {
        val separator = number.indexOfLast { it == '.' || it == ',' }
        val digitsAfter = if (separator < 0) 0 else number.length - separator - 1
        val hasFraction = separator >= 0 && digitsAfter in 1..fractionDigits

        val whole = if (hasFraction) number.substring(0, separator) else number
        val fraction = if (hasFraction) number.substring(separator + 1) else ""
        if (!WHOLE_NUMBER.matches(whole)) return null

        val digits = whole.filter(Char::isDigit) + fraction.padEnd(fractionDigits, '0')
        return digits.toLongOrNull()
    }

    /** 64-bit FNV-1a hash. Unlike hashCode(), it is defined to be the same on every platform. */
    private fun stableId(message: SmsMessage): String {
        val text = "${message.sender}\n${message.receivedAtEpochMillis}\n${message.body}"
        val hash = text.encodeToByteArray().fold(0xcbf29ce484222325uL) { hash, byte ->
            (hash xor byte.toUByte().toULong()) * 0x100000001b3uL
        }
        return hash.toString(16).padStart(16, '0')
    }

    private companion object {
        val CODES = Currency.entries.joinToString("|") { it.name }
        const val NUMBER = """\d(?:[\d.,]*\d)?"""

        // In "Invoice 45 USD 12.50" the code belongs to the number after it, hence the lookahead.
        val AMOUNT = Regex(
            """\b($CODES)\s*($NUMBER)|($NUMBER)\s*($CODES)\b(?!\s*\d)""",
            RegexOption.IGNORE_CASE,
        )
        val WHOLE_NUMBER = Regex("""\d+|\d{1,3}(?:,\d{2,3})*,\d{3}|\d{1,3}(?:\.\d{3})+""")
        val BILL_WORDS = Regex("""\b(bill|invoice|due|paid|payment|debited|charged|purchase)\b""", RegexOption.IGNORE_CASE)
        val OTP_WORDS = Regex("""\b(otp|one[- ]time|verification code|passcode)\b""", RegexOption.IGNORE_CASE)
    }
}
