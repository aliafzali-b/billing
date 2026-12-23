package app.billing.shared.domain

import kotlin.math.abs
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

/** A withdrawal from one card of the user and the matching deposit to another. */
data class OwnTransfer(val withdrawal: Bill, val deposit: Bill) {
    val key: TransferKey get() = TransferKey(withdrawal.id, deposit.id)

    /** What the bank kept. This part of the transfer is real spending. */
    val fee: Money
        get() = if (withdrawal.amount.currency == deposit.amount.currency) {
            withdrawal.amount.copy(minorUnits = withdrawal.amount.minorUnits - deposit.amount.minorUnits)
        } else {
            Money(withdrawal.amount.inRial() - deposit.amount.inRial(), Currency.IRR)
        }
}

/** Card-to-card transfers arrive at once, but the two SMS can come in either order. */
private val INSTANT_WINDOW = 30.minutes.inWholeMilliseconds

/** Transfers between banks (Paya and Satna) can wait for a working day. */
private val SLOW_WINDOW = 3.days.inWholeMilliseconds

// Generous estimates, because fees change. The user confirms every match.
private const val MAX_FEE_RIAL = 500_000L
private const val SMALL_FEE_RIAL = 20_000L

/** Finds transfers since [since] that the user has neither confirmed nor rejected, newest first. */
fun suggestTransfers(bills: List<Bill>, rejected: Set<TransferKey>, since: SolarDate): List<OwnTransfer> {
    val recent = bills.filter { SolarDate.at(it.receivedAtEpochMillis) >= since }
    val confirmed = confirmedTransfers(recent).flatMapTo(mutableSetOf()) { listOf(it.withdrawal.id, it.deposit.id) }
    return pairTransfers(recent.filter { it.id !in confirmed && !it.isSalary }, rejected)
        .filterNot { it.withdrawal.isOwnTransfer && it.deposit.isOwnTransfer }
        .sortedByDescending { it.withdrawal.receivedAtEpochMillis }
}

/** Pairs the transactions the user marked as transfers, so that their fees can be counted. */
fun confirmedTransfers(bills: List<Bill>): List<OwnTransfer> =
    pairTransfers(bills.filter(Bill::isOwnTransfer), rejected = emptySet())

val Bill.isOwnTransfer: Boolean
    get() = details.category == SpecialCategory.OWN_TRANSFER

/** Uses each bill once, and gives the most certain pairs priority: instant ones, then the lowest fee. */
private fun pairTransfers(bills: List<Bill>, rejected: Set<TransferKey>): List<OwnTransfer> {
    // Card 0 means that the card is unknown.
    val (deposits, withdrawals) = bills.filter { it.cardId != Card.NEW_ID }
        .partition { it.type == TransactionType.DEPOSIT }
    val candidates = withdrawals.flatMap { withdrawal ->
        deposits.map { OwnTransfer(withdrawal, it) }.filter { it.isLikely && it.key !in rejected }
    }
    val usedIds = mutableSetOf<String>()
    return candidates
        .sortedWith(compareBy({ !it.isInstant }, { it.fee.inRial() }, { abs(it.delay) }))
        .filter { (withdrawal, deposit) ->
            val isFree = withdrawal.id !in usedIds && deposit.id !in usedIds
            if (isFree) usedIds += listOf(withdrawal.id, deposit.id)
            isFree
        }
}

private val OwnTransfer.delay: Long
    get() = deposit.receivedAtEpochMillis - withdrawal.receivedAtEpochMillis

private val OwnTransfer.isInstant: Boolean
    get() = abs(delay) <= INSTANT_WINDOW

private val OwnTransfer.isLikely: Boolean
    get() {
        if (withdrawal.cardId == deposit.cardId) return false
        val amount = withdrawal.amount.inRial()
        val maxFee = when {
            isInstant -> maxOf(SMALL_FEE_RIAL, amount / 20)
            delay in 0..SLOW_WINDOW -> amount / 100
            else -> return false
        }
        // The deposit must be more than nothing but the fee, also for very small amounts.
        return deposit.amount.inRial() * 2 > amount && fee.inRial() in 0..minOf(maxFee, MAX_FEE_RIAL)
    }

/** Marks both sides, so that neither counts as income or spending. */
class ConfirmTransfer(private val billRepository: BillRepository, private val autoSend: AutoSend) {
    suspend operator fun invoke(transfer: OwnTransfer) {
        listOf(transfer.withdrawal, transfer.deposit).filterNot(Bill::isOwnTransfer).forEach { bill ->
            billRepository.updateDetails(bill.id, bill.details.copy(category = SpecialCategory.OWN_TRANSFER))
        }
        autoSend.sendSoon()
    }
}
