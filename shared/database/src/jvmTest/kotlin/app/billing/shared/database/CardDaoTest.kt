package app.billing.shared.database

import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CardDaoTest {
    private val database = Room.inMemoryDatabaseBuilder<BillingDatabase>().buildWithBundledDriver()
    private val dao = database.cardDao()

    @AfterTest
    fun close() = database.close()

    private fun template(position: Int, text: String) = TemplateEntity(0, position, "BANK", text, "", "DEPOSIT")

    @Test
    fun savesReplacesAndDeletesACard() = runTest {
        dao.save(CardEntity(0, "Main", "", "IRR"), listOf(template(0, "in"), template(1, "out")))
        val saved = dao.observeAll().first().single()
        assertEquals(listOf("in", "out"), saved.templates.sortedBy { it.position }.map { it.containsText })

        dao.save(saved.card.copy(name = "Renamed"), listOf(template(0, "new")))
        val replaced = dao.observeAll().first().single()
        assertEquals("Renamed", replaced.card.name)
        assertEquals(listOf("new"), replaced.templates.map { it.containsText })

        dao.delete(saved.card.id)
        assertEquals(emptyList(), dao.observeAll().first())
    }
}
