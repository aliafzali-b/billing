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

    private fun bill(id: String, at: Long) = BillEntity(id, "ACME", 500, "USD", at)

    @Test
    fun ignoresStoredBillsAndReturnsNewestFirst() = runTest {
        dao.insertNew(listOf(bill("a", at = 1)))

        val rowIds = dao.insertNew(listOf(bill("a", at = 1), bill("b", at = 2)))

        assertEquals(listOf(true, false), rowIds.map { it == -1L })
        assertEquals(listOf("b", "a"), dao.observeAll().first().map { it.id })
    }
}
