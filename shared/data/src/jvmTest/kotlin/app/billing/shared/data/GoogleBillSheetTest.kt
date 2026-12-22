package app.billing.shared.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.billing.shared.database.BillEntity
import app.billing.shared.database.BillingDatabase
import app.billing.shared.domain.SendResult
import app.billing.shared.domain.SheetAccessTokenProvider
import app.billing.shared.network.SheetsApi
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GoogleBillSheetTest {
    private val database = Room.inMemoryDatabaseBuilder<BillingDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()

    /** Rows of each fake spreadsheet, by spreadsheet ID. */
    private val sheets = mutableMapOf<String, MutableList<JsonArray>>()
    private var created = 0
    private var loseAppendReply = false

    private val google = MockEngine { request ->
        val path = request.url.encodedPath
        val id = path.substringAfter("/spreadsheets", "").removePrefix("/").substringBefore('/')
        val rows = sheets[id]
        when {
            id.isEmpty() -> {
                val newId = "sheet${++created}"
                sheets[newId] = mutableListOf()
                respond("""{"spreadsheetId":"$newId","spreadsheetUrl":"https://example.test/$newId"}""")
            }
            rows == null -> respond("", HttpStatusCode.NotFound)
            path.endsWith(":append") -> {
                val body = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                body.getValue("values").jsonArray.forEach { rows += it.jsonArray }
                if (loseAppendReply) throw IOException("connection lost")
                respond("{}")
            }
            else -> respond("""{"values":${JsonArray(rows)}}""")
        }
    }

    private fun billSheet(token: String? = "token") = GoogleBillSheet(
        database,
        SheetsApi(google),
        object : SheetAccessTokenProvider {
            override suspend fun accessToken() = token
        },
    )

    private suspend fun addBill(id: String) =
        database.billDao().save(listOf(BillEntity(id, "ACME", 1250, "USD", 0, "My card", "DEPOSIT")))

    private fun idsIn(sheet: String) = sheets.getValue(sheet).map { it.first().jsonPrimitive.content }

    @AfterTest
    fun close() = database.close()

    @Test
    fun createsOneSheetAndSendsEachBillOnce() = runTest {
        addBill("a")
        assertEquals(SendResult.Success(1, "https://example.test/sheet1"), billSheet().sendNew())
        addBill("b")
        assertEquals(SendResult.Success(1, "https://example.test/sheet1"), billSheet().sendNew())

        assertEquals(listOf("a", "b"), idsIn("sheet1"))
        val row = sheets.getValue("sheet1").first().map { it.jsonPrimitive }
        assertTrue(Regex("""\d{4}-\d\d-\d\d \d\d:\d\d""").matches(row[1].content))
        assertEquals(listOf("My card", "DEPOSIT"), row.slice(2..3).map { it.content })
        assertEquals("12.50", row[5].content)
        assertEquals(false, row[5].isString)
    }

    @Test
    fun lostReplyDoesNotCreateDuplicates() = runTest {
        addBill("a")
        loseAppendReply = true
        assertEquals(SendResult.Offline, billSheet().sendNew())
        loseAppendReply = false
        assertEquals(SendResult.Success(0, "https://example.test/sheet1"), billSheet().sendNew())
        assertEquals(listOf("a"), idsIn("sheet1"))
    }

    @Test
    fun recreatesDeletedSheetWithAllBills() = runTest {
        addBill("a")
        billSheet().sendNew()
        sheets.clear()
        addBill("b")

        assertEquals(SendResult.Success(2, "https://example.test/sheet2"), billSheet().sendNew())
        assertEquals(setOf("a", "b"), idsIn("sheet2").toSet())
    }

    @Test
    fun asksForSignInWithoutToken() = runTest {
        assertEquals(SendResult.SignInRequired, billSheet(token = null).sendNew())
    }
}
