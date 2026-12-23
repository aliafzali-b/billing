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

    private fun bill(id: String, at: Long, amount: Long = 500) = BillEntity(id, "ACME", amount, "IRR", at)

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

    @Test
    fun scanningAgainKeepsEditedDetails() = runTest {
        dao.save(listOf(bill("a", at = 1), bill("b", at = 2)))
        dao.updateDetails("a", "Food", "x, y", "lunch")
        dao.save(listOf(bill("a", at = 1).copy(category = "Default"), bill("b", at = 2).copy(category = "Default")))

        val (b, a) = dao.observeAll().first()
        assertEquals(listOf("Food", "x, y", "lunch"), listOf(a.category, a.tags, a.note))
        assertEquals("Default", b.category)
        assertEquals(listOf("Default", "Food"), dao.observeCategories().first())
    }

    @Test
    fun scanningAgainFillsInTheBalanceOfSentBills() = runTest {
        dao.save(listOf(bill("a", at = 1)))
        database.sheetDao().markSent(listOf("a"))
        dao.save(listOf(bill("a", at = 1).copy(cardId = 4, balanceMinorUnits = 900)))

        val stored = dao.observeAll().first().single()
        assertEquals(4L, stored.cardId)
        assertEquals(900L, stored.balanceMinorUnits)
        assertEquals(0, dao.observeUnsentCount().first())
    }

    @Test
    fun anEditDuringSendingStaysWaiting() = runTest {
        val sheetDao = database.sheetDao()
        dao.save(listOf(bill("a", at = 1)))
        sheetDao.markSent(listOf("a"))
        dao.updateDetails("a", "New", "", "")
        assertEquals(1, dao.observeUnsentCount().first())

        sheetDao.markUpdated("a", "Old", "", "")
        assertEquals(listOf("a"), sheetDao.changedBills().map { it.id })
        sheetDao.markUpdated("a", "New", "", "")
        assertEquals(0, dao.observeUnsentCount().first())
    }
}
