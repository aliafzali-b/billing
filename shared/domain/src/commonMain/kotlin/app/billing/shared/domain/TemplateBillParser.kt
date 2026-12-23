package app.billing.shared.domain

/** Finds the first template, in card order, that matches an SMS and reads the amount from it. */
class TemplateBillParser(private val cards: List<Card>) {

    /** Returns null when no template matches or the amount cannot be read reliably. */
    fun parse(message: SmsMessage): Bill? {
        val body = normalize(message.body)
        for (card in cards) {
            if (card.sender.split(',', '،').none { isSameSender(it, message.sender) }) continue
            val account = normalize(card.accountNumber)
            if (!body.contains(account, ignoreCase = true)) continue
            // Without the account number, its digits and signs cannot be mistaken for the amount or type.
            val text = if (account.isEmpty()) body else body.replace(wholeNumber(account), " ")
            for (template in card.templates) {
                val amount = amountFor(template, text) ?: continue
                return Bill(
                    id = stableId(message),
                    cardName = card.name,
                    type = template.type,
                    sender = message.sender,
                    amount = Money(amount, card.currency),
                    receivedAtEpochMillis = message.receivedAtEpochMillis,
                    details = BillDetails(category = template.category),
                    cardId = card.id,
                    balance = balanceIn(text, card)?.let { Money(it, card.currency) },
                )
            }
        }
        return null
    }

    private fun amountFor(template: SmsTemplate, text: String): Long? {
        if (!template.isComplete) return null
        val containsText = normalize(template.containsText)
        if (!text.contains(containsText, ignoreCase = true)) return null

        val anchor = normalize(template.amountAfter).ifEmpty { containsText }
        val anchorStart = text.indexOf(anchor, ignoreCase = true)
        if (anchorStart < 0) return null
        return NUMBER.find(text, startIndex = anchorStart + anchor.length)?.value?.let(::wholeNumberIn)
    }

    private fun balanceIn(text: String, card: Card): Long? {
        val anchor = normalize(card.balanceAfter).ifEmpty { return null }
        val anchorStart = text.indexOf(anchor, ignoreCase = true)
        if (anchorStart < 0) return null
        val afterAnchor = text.substring(anchorStart + anchor.length)
        val number = NUMBER.find(afterAnchor) ?: return null
        val between = afterAnchor.substring(0, number.range.first)
        // A distant number is probably a date, and a minus sign could mean a debt or just a separator.
        if (between.length > MAX_BALANCE_DISTANCE || '-' in between) return null
        return wholeNumberIn(number.value)
    }

    /** Rejects unclear numbers instead of guessing, for example 1.2.3.4. */
    private fun wholeNumberIn(number: String): Long? =
        if (WHOLE_NUMBER.matches(number)) number.filter { it in '0'..'9' }.toLongOrNull() else null

    private fun wholeNumber(account: String) =
        Regex("(?<![0-9])" + Regex.escape(account) + "(?![0-9])", RegexOption.IGNORE_CASE)

    private fun isSameSender(first: String, second: String): Boolean =
        senderKey(first).let { it.isNotEmpty() && it == senderKey(second) }

    /** Makes +98 2000, 0098 2000, 0 2000 and 2000 equal. In names, only letters and digits count. */
    private fun senderKey(sender: String): String {
        val key = normalize(sender).filter { it.isLetterOrDigit() || it == '+' }.lowercase()
        return if (PHONE_NUMBER.matches(key)) key.replace(PHONE_PREFIX, "") else key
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
        const val MAX_BALANCE_DISTANCE = 15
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
