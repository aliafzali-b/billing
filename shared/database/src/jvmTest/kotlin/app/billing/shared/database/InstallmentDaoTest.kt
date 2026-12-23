package app.billing.shared.database

import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class InstallmentDaoTest {
    private val database = Room.inMemoryDatabaseBuilder<BillingDatabase>().buildWithBundledDriver()
    private val dao = database.installmentDao()

    @AfterTest
    fun close() = database.close()

    private val plan = InstallmentPlanEntity(0, "Loan", 500, "IRR", 20_000, 12, 3, "", "")

    private suspend fun stored() = dao.observeAll().first().single()

    @Test
    fun savesPaymentsAndKeepsRejectionsWhenEdited() = runTest {
        dao.save(plan, listOf(InstallmentPaymentEntity(0, 1, "")))
        val id = stored().plan.id
        dao.markPaid(InstallmentPaymentEntity(id, 2, "bill"))
        dao.markPaid(InstallmentPaymentEntity(id, 2, "bill"))
        dao.reject(InstallmentRejectionEntity(id, "other"))
        assertEquals(mapOf(1 to "", 2 to "bill"), stored().payments.associate { it.number to it.billId })

        dao.save(stored().plan.copy(title = "Renamed"), listOf(InstallmentPaymentEntity(0, 2, "bill")))
        assertEquals("Renamed", stored().plan.title)
        assertEquals(listOf(2), stored().payments.map { it.number })
        assertEquals(listOf("other"), stored().rejections.map { it.billId })

        dao.delete(id)
        assertEquals(emptyList(), dao.observeAll().first())
    }
}
