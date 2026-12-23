package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BalanceCheckTest {
    private val hour = 3_600_000L
    private val day = 24 * hour

    /** A positive [change] is a deposit. */
    private fun bill(at: Long, change: Long, balance: Long?, currency: Currency = Currency.IRR) = Bill(
        id = "$at",
        cardName = "Main",
        type = if (change > 0) TransactionType.DEPOSIT else TransactionType.PURCHASE,
        sender = "BANK",
        amount = Money(if (change > 0) change else -change, currency),
        receivedAtEpochMillis = at,
        balance = balance?.let { Money(it, currency) },
    )

    @Test
    fun matchesWhenTheTransactionsExplainTheBalance() {
        val bills = listOf(
            bill(30 * day, 500, 1_250),
            bill(day, -100, 900),
            bill(5 * day, -150, null), // This SMS showed no balance, but its amount still counts.
        )
        assertEquals(emptyList(), findBalanceGaps(bills))
    }

    @Test
    fun findsMissingTransactionsNewestFirst() {
        val gaps = findBalanceGaps(
            listOf(bill(day, -100, 900), bill(2 * day, -100, 780), bill(9 * day, -80, 1_000)),
        )
        val expected = listOf(
            BalanceGap(Money(300, Currency.IRR), isDeposit = true, 2 * day, 9 * day),
            BalanceGap(Money(20, Currency.IRR), isDeposit = false, day, 2 * day),
        )
        assertEquals(expected, gaps)
    }

    @Test
    fun ignoresSmsThatArrivedInTheWrongOrder() {
        val bills = listOf(
            bill(0, 100, 100),
            bill(day, -20, 70),
            bill(day + hour, -10, 90),
            bill(9 * day, -5, 65),
        )
        assertEquals(emptyList(), findBalanceGaps(bills))
    }

    @Test
    fun keepsTwoGapsThatCancelEachOtherLater() {
        val bills = listOf(
            bill(0, 100, 100),
            bill(day, -10, 140),
            bill(5 * day, -10, 130),
            bill(9 * day, -10, 70),
        )
        assertEquals(listOf(false, true), findBalanceGaps(bills)?.map(BalanceGap::isDeposit))
    }

    @Test
    fun usesTheCurrencyOfTheCard() {
        val bills = listOf(bill(0, 100, 100, Currency.IRT), bill(day, -10, 85, Currency.IRT))
        assertEquals(Money(5, Currency.IRT), findBalanceGaps(bills)?.single()?.missing)
    }

    @Test
    fun cannotCheckASingleBalance() {
        assertNull(findBalanceGaps(listOf(bill(0, 100, 100), bill(day, -10, null))))
    }
}
