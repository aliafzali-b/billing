package app.billing.shared.domain

/** Finds the first template, in card order, that matches an SMS and reads the amount from it. */
class TemplateBillParser(private val cards: List<Card>) {

    /** Returns null when no template matches or the amount cannot be read reliably. */
    fun parse(message: SmsMessage): Bill? {
        val body = normalize(message.body)
        for (card in cards) {
            if (!body.contains(normalize(card.matchText), ignoreCase = true)) continue
            for (template in card.templates) {
                val amount = amountFor(template, message.sender, body, card.currency) ?: continue
                return Bill(
                    id = stableId(message),
                    cardName = card.name,
                    type = template.type,
                    sender = message.sender,
                    amount = amount,
                    receivedAtEpochMillis = message.receivedAtEpochMillis,
                    details = BillDetails(category = template.category),
                )
            }
        }
        return null
    }

    private fun amountFor(template: SmsTemplate, sender: String, body: String, currency: Currency): Money? {
        if (!template.isComplete || senderKey(template.sender) != senderKey(sender)) return null
        val containsText = normalize(template.containsText)
        if (!body.contains(containsText, ignoreCase = true)) return null

        val anchor = normalize(template.amountAfter).ifEmpty { containsText }
        val anchorStart = body.indexOf(anchor, ignoreCase = true)
        if (anchorStart < 0) return null
        val number = NUMBER.find(body, startIndex = anchorStart + anchor.length)?.value ?: return null
        return parseMinorUnits(number, currency.fractionDigits)?.let { Money(it, currency) }
    }

    /** Makes +98 2000, 0098 2000, 0 2000 and 2000 equal, and ignores spaces and letter case. */
    private fun senderKey(sender: String): String {
        val key = normalize(sender).replace(" ", "").lowercase()
        return if (PHONE_NUMBER.matches(key)) key.replace(PHONE_PREFIX, "") else key
    }

    /** Handles both 1,234.50 and 1.234,50. Returns null when the number is ambiguous or too large. */
    private fun parseMinorUnits(number: String, fractionDigits: Int): Long? {
        val separator = number.indexOfLast { it == '.' || it == ',' }
        val digitsAfter = if (separator < 0) 0 else number.length - separator - 1
        val hasFraction = separator >= 0 && digitsAfter in 1..fractionDigits

        val whole = if (hasFraction) number.substring(0, separator) else number
        val fraction = if (hasFraction) number.substring(separator + 1) else ""
        if (!WHOLE_NUMBER.matches(whole)) return null

        val digits = whole.filter { it in '0'..'9' } + fraction.padEnd(fractionDigits, '0')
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
        val NUMBER = Regex("""[0-9](?:[0-9.,]*[0-9])?""")
        val WHOLE_NUMBER = Regex("""[0-9]+|[0-9]{1,3}(?:,[0-9]{2,3})*,[0-9]{3}|[0-9]{1,3}(?:\.[0-9]{3})+""")
        val PHONE_NUMBER = Regex("""\+?[0-9]+""")
        val PHONE_PREFIX = Regex("""^(?:\+98|0098|98(?=[0-9]{4})|0)""")
    }
}

/**
 * Banks mix Persian, Arabic and Latin digits, two forms of the letters ye and kaf, and invisible
 * direction marks. This maps them to one form so that templates match what the user sees.
 */
internal fun normalize(text: String): String = buildString {
    for (char in text) {
        when (char) {
            in '\u06F0'..'\u06F9' -> append('0' + (char - '\u06F0'))
            in '\u0660'..'\u0669' -> append('0' + (char - '\u0660'))
            '\u066C' -> append(',')
            '\u066B' -> append('.')
            '\u064A', '\u0649' -> append('\u06CC')
            '\u0643' -> append('\u06A9')
            in '\u200B'..'\u200F', in '\u202A'..'\u202E', in '\u2066'..'\u2069', '\uFEFF' -> Unit
            else -> if (!char.isWhitespace()) append(char) else if (isNotEmpty() && last() != ' ') append(' ')
        }
    }
}.trim()
