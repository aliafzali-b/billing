package app.billing.shared.database

import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class TransferDaoTest {
    private val database = Room.inMemoryDatabaseBuilder<BillingDatabase>().buildWithBundledDriver()

    @AfterTest
    fun close() = database.close()

    @Test
    fun remembersARejectionOnce() = runTest {
        val rejection = TransferRejectionEntity("a", "b")
        repeat(2) { database.transferDao().reject(rejection) }
        assertEquals(listOf(rejection), database.transferDao().observeRejections().first())
    }
}
