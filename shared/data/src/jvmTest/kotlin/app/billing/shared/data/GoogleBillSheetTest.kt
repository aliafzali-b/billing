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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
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

    /** Rows of each fake spreadsheet, including the header, by spreadsheet ID. */
    private val sheets = mutableMapOf<String, MutableList<MutableList<JsonElement>>>()
    private var created = 0
    private var loseAppendReply = false

    private val google = MockEngine { request ->
        val path = request.url.encodedPath
        val id = path.substringAfter("/spreadsheets", "").removePrefix("/").substringBefore('/')
        val rows = sheets[id]
        val text = request.body.toByteArray().decodeToString()
        val body = if (text.isEmpty()) JsonObject(emptyMap()) else Json.parseToJsonElement(text).jsonObject
        when {
            id.isEmpty() -> {
                val newId = "sheet${++created}"
                sheets[newId] = mutableListOf(headerIn(body))
                respond("""{"spreadsheetId":"$newId","spreadsheetUrl":"https://example.test/$newId"}""")
            }
            rows == null -> respond("", HttpStatusCode.NotFound)
            path.endsWith(":append") -> {
                body.getValue("values").jsonArray.forEach { rows += it.jsonArray.toMutableList() }
                if (loseAppendReply) throw IOException("connection lost")
                respond("{}")
            }
            path.endsWith(":batchUpdate") -> {
                body.getValue("data").jsonArray.map { it.jsonObject }.forEach { cell ->
                    val range = cell.getValue("range").jsonPrimitive.content
                    val row = rows[range.drop(1).toInt() - 1]
                    val column = range.first() - 'A'
                    while (row.size <= column) row += JsonNull
                    row[column] = cell.getValue("values").jsonArray.single().jsonArray.single()
                }
                respond("{}")
            }
            else -> {
                val firstColumn = JsonArray(rows.map { JsonArray(it.take(1)) })
                respond("""{"valueRanges":[{"values":[${JsonArray(rows.first())}]},{"values":$firstColumn}]}""")
            }
        }
    }

    private fun headerIn(body: JsonObject): MutableList<JsonElement> =
        body.getValue("sheets").jsonArray.single().jsonObject
            .getValue("data").jsonArray.single().jsonObject
            .getValue("rowData").jsonArray.single().jsonObject
            .getValue("values").jsonArray
            .mapTo(mutableListOf()) {
                it.jsonObject.getValue("userEnteredValue").jsonObject.getValue("stringValue")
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

    private fun idsIn(sheet: String) = sheets.getValue(sheet).drop(1).map { it.first().jsonPrimitive.content }

    private fun cells(row: Int, sheet: String = "sheet1") =
        sheets.getValue(sheet)[row].map { (it as? JsonPrimitive)?.contentOrNull }

    @AfterTest
    fun close() = database.close()

    @Test
    fun createsOneSheetAndSendsEachBillOnce() = runTest {
        addBill("a")
        assertEquals(SendResult.Success(1, "https://example.test/sheet1"), billSheet().sendChanges())
        addBill("b")
        assertEquals(SendResult.Success(1, "https://example.test/sheet1"), billSheet().sendChanges())

        assertEquals(listOf("a", "b"), idsIn("sheet1"))
        val row = sheets.getValue("sheet1")[1].map { it.jsonPrimitive }
        assertTrue(Regex("""\d{4}-\d\d-\d\d \d\d:\d\d""").matches(row[1].content))
        assertEquals(listOf("My card", "DEPOSIT"), row.slice(2..3).map { it.content })
        assertEquals("12.50", row[5].content)
        assertEquals(false, row[5].isString)
    }

    @Test
    fun lostReplyDoesNotCreateDuplicates() = runTest {
        addBill("a")
        loseAppendReply = true
        assertEquals(SendResult.Offline, billSheet().sendChanges())
        loseAppendReply = false
        assertEquals(SendResult.Success(0, "https://example.test/sheet1"), billSheet().sendChanges())
        assertEquals(listOf("a"), idsIn("sheet1"))
    }

    @Test
    fun recreatesDeletedSheetWithAllBills() = runTest {
        addBill("a")
        billSheet().sendChanges()
        sheets.clear()
        addBill("b")

        assertEquals(SendResult.Success(2, "https://example.test/sheet2"), billSheet().sendChanges())
        assertEquals(setOf("a", "b"), idsIn("sheet2").toSet())
    }

    @Test
    fun editedDetailsUpdateTheSameRow() = runTest {
        addBill("a")
        addBill("b")
        billSheet().sendChanges()
        // The user sorted the sheet, so the rows are no longer in the order they were sent.
        sheets.getValue("sheet1").add(1, sheets.getValue("sheet1").removeAt(2))

        database.billDao().updateDetails("a", "Food", "x, y", "lunch")
        assertEquals(SendResult.Success(1, "https://example.test/sheet1"), billSheet().sendChanges())
        assertEquals(listOf("b", "a"), idsIn("sheet1"))
        assertEquals(listOf("Food", "x, y", "lunch"), cells(row = 2).takeLast(3))
        assertEquals(listOf("", "", ""), cells(row = 1).takeLast(3))
        assertEquals(SendResult.Success(0, "https://example.test/sheet1"), billSheet().sendChanges())
    }

    @Test
    fun detailsEditedBeforeSendingArriveWithTheNewRow() = runTest {
        addBill("a")
        database.billDao().updateDetails("a", "Food", "", "")
        assertEquals(SendResult.Success(1, "https://example.test/sheet1"), billSheet().sendChanges())
        assertEquals("Food", cells(row = 1)[7])
        assertEquals(SendResult.Success(0, "https://example.test/sheet1"), billSheet().sendChanges())
    }

    @Test
    fun olderSheetGetsDetailColumnsAfterTheUsersOwn() = runTest {
        addBill("a")
        billSheet().sendChanges()
        // A sheet from an older version, where the user added a column.
        sheets.getValue("sheet1").replaceAll { it.take(7).toMutableList() }
        sheets.getValue("sheet1").forEach { it += JsonPrimitive("Mine") }

        database.billDao().updateDetails("a", "Food", "", "")
        addBill("b")
        billSheet().sendChanges()

        assertEquals(listOf("Mine", "Category", "Tags", "Note"), cells(row = 0).drop(7))
        assertEquals(listOf("Mine", "Food", "", ""), cells(row = 1).drop(7))
        assertEquals(listOf(null, "", "", ""), cells(row = 2).drop(7))
    }

    @Test
    fun rowRemovedByTheUserIsNotAddedAgain() = runTest {
        addBill("a")
        billSheet().sendChanges()
        sheets.getValue("sheet1").removeAt(1)
        database.billDao().updateDetails("a", "Food", "", "")

        assertEquals(SendResult.Success(0, "https://example.test/sheet1"), billSheet().sendChanges())
        assertEquals(emptyList(), idsIn("sheet1"))
    }

    @Test
    fun asksForSignInWithoutToken() = runTest {
        assertEquals(SendResult.SignInRequired, billSheet(token = null).sendChanges())
    }
}
