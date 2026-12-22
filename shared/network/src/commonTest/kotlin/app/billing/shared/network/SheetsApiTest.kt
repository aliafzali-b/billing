package app.billing.shared.network

import app.billing.shared.network.SheetsException.Reason
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SheetsApiTest {
    @Test
    fun appendsRawValuesWithToken() = runTest {
        var body = ""
        val engine = MockEngine { request ->
            body = request.body.toByteArray().decodeToString()
            respond("{}")
        }

        SheetsApi(engine).append("secret", "sheet1", listOf(listOf(JsonPrimitive("=1+1"), JsonPrimitive(5))))

        val request = engine.requestHistory.single()
        assertEquals("/v4/spreadsheets/sheet1/values/A1:append", request.url.encodedPath)
        assertEquals("RAW", request.url.parameters["valueInputOption"])
        assertEquals("Bearer secret", request.headers[HttpHeaders.Authorization])
        assertEquals("""{"values":[["=1+1",5]]}""", body)
    }

    @Test
    fun readsFirstColumnAndSkipsEmptyRows() = runTest {
        val api = SheetsApi(MockEngine { respond("""{"values":[["ID"],[],["a"]]}""") })
        assertEquals(setOf("ID", "a"), api.readFirstColumn("t", "s"))
        assertEquals(emptySet(), SheetsApi(MockEngine { respond("{}") }).readFirstColumn("t", "s"))
    }

    @Test
    fun explainsFailures() = runTest {
        suspend fun reasonFor(engine: MockEngine) =
            assertFailsWith<SheetsException> { SheetsApi(engine).readFirstColumn("t", "s") }.reason

        assertEquals(Reason.UNAUTHORIZED, reasonFor(MockEngine { respond("", HttpStatusCode.Unauthorized) }))
        assertEquals(Reason.SHEET_UNAVAILABLE, reasonFor(MockEngine { respond("", HttpStatusCode.NotFound) }))
        assertEquals(Reason.OTHER, reasonFor(MockEngine { respond("", HttpStatusCode.InternalServerError) }))
        assertEquals(Reason.OFFLINE, reasonFor(MockEngine { throw IOException("no network") }))
    }
}
