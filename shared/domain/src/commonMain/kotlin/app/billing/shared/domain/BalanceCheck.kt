package app.billing.shared.domain

import kotlin.math.abs
import kotlin.time.Duration.Companion.days

/**
 * The bank's balance changed between two SMS by more or less than the transactions between them.
 * [isDeposit] tells whether the missing money came in or went out.
 */
data class BalanceGap(
    val missing: Money,
    val isDeposit: Boolean,
    val afterEpochMillis: Long,
    val untilEpochMillis: Long,
)

/** SMS sent close together can arrive in the wrong order within this time. */
private val REORDER_WINDOW = 1.days.inWholeMilliseconds

/** [offset] is the balance minus all transactions so far. It changes only when a transaction is missing. */
private class Checkpoint(val bill: Bill, val offset: Long)

/**
 * Checks one card: an older balance plus the transactions after it must equal the newer balance.
 * Returns the gaps from newest to oldest, or null when fewer than two balances are known.
 */
fun findBalanceGaps(cardBills: List<Bill>): List<BalanceGap>? {
    var sum = 0L
    val checkpoints = cardBills.sortedBy(Bill::receivedAtEpochMillis).mapNotNull { bill ->
        sum += if (bill.type == TransactionType.DEPOSIT) bill.amount.inRial() else -bill.amount.inRial()
        bill.balance?.let { Checkpoint(bill, it.inRial() - sum) }
    }
    if (checkpoints.size < 2) return null

    val gaps = mutableListOf<BalanceGap>()
    var last = 0
    while (last < checkpoints.lastIndex) {
        val next = last + 1
        val backInOrder = endOfWrongOrder(checkpoints, last)
        if (backInOrder == null && checkpoints[next].offset != checkpoints[last].offset) {
            gaps += gapBetween(checkpoints[last], checkpoints[next])
        }
        last = backInOrder ?: next
    }
    return gaps.asReversed()
}

/** SMS in the wrong order give several wrong offsets, and then the offset from before them returns. */
private fun endOfWrongOrder(checkpoints: List<Checkpoint>, last: Int): Int? {
    val firstWrong = last + 1
    val windowEnd = checkpoints[firstWrong].bill.receivedAtEpochMillis + REORDER_WINDOW
    return (firstWrong + 2..checkpoints.lastIndex)
        .takeWhile { checkpoints[it - 1].bill.receivedAtEpochMillis <= windowEnd }
        .firstOrNull { checkpoints[it].offset == checkpoints[last].offset }
}

private fun gapBetween(older: Checkpoint, newer: Checkpoint): BalanceGap {
    val rial = newer.offset - older.offset
    val isToman = newer.bill.balance?.currency == Currency.IRT && rial % 10 == 0L
    return BalanceGap(
        missing = if (isToman) Money(abs(rial) / 10, Currency.IRT) else Money(abs(rial), Currency.IRR),
        isDeposit = rial > 0,
        afterEpochMillis = older.bill.receivedAtEpochMillis,
        untilEpochMillis = newer.bill.receivedAtEpochMillis,
    )
}
