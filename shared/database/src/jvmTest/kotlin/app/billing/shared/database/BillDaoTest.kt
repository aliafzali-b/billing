package app.billing.shared.database

import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BillDaoTest {
    private val database = Room.inMemoryDatabaseBuilder<BillingDatabase>().buildWithBundledDriver()
    private val dao = database.billDao()

    @AfterTest
    fun close() = database.close()

    private fun bill(id: String, at: Long, amount: Long = 500) = BillEntity(id, "ACME", amount, "USD", at)

    @Test
    fun countsOnlyNewBillsAndReturnsNewestFirst() = runTest {
        assertEquals(1, dao.save(listOf(bill("a", at = 1))))
        assertEquals(1, dao.save(listOf(bill("a", at = 1), bill("b", at = 2))))
        assertEquals(listOf("b", "a"), dao.observeAll().first().map { it.id })
    }

    @Test
    fun updatesABillOnlyUntilItIsSent() = runTest {
        dao.save(listOf(bill("a", at = 1)))
        dao.save(listOf(bill("a", at = 1, amount = 600)))
        assertEquals(1, dao.observeUnsentCount().first())
        database.sheetDao().markSent(listOf("a"))
        assertEquals(0, dao.observeUnsentCount().first())
        dao.save(listOf(bill("a", at = 1, amount = 700)))

        assertEquals(600, dao.observeAll().first().single().amountMinorUnits)
    }
}
