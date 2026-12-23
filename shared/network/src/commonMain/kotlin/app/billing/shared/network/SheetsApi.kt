package app.billing.shared.network

import app.billing.shared.network.SheetsException.Reason
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.parameter
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

data class CreatedSpreadsheet(val id: String, val url: String)

/** The first row, and the first column from top to bottom with blanks kept, so item 0 is row 1. */
data class SheetIndex(val header: List<String>, val firstColumn: List<String>)

/** [column] starts at 0 and [row] at 1. */
data class CellUpdate(val column: Int, val row: Int, val value: String)

/** The few Google Sheets calls this app needs. Every failed call throws [SheetsException]. */
class SheetsApi(engine: HttpClientEngine) {
    private val client = HttpClient(engine) {
        expectSuccess = true
        install(HttpTimeout) {
            connectTimeoutMillis = 15_000
            requestTimeoutMillis = 30_000
        }
    }

    suspend fun create(token: String, title: String, header: List<String>): CreatedSpreadsheet {
        val response = call(token, BASE_URL) {
            method = HttpMethod.Post
            setJson(newSpreadsheet(title, header))
        }
        return CreatedSpreadsheet(
            id = response.getValue("spreadsheetId").jsonPrimitive.content,
            url = response.getValue("spreadsheetUrl").jsonPrimitive.content,
        )
    }

    // Ranges without a sheet name use the first tab, so users can rename it.

    suspend fun readIndex(token: String, spreadsheetId: String): SheetIndex {
        val response = call(token, "$BASE_URL/$spreadsheetId/values:batchGet") {
            parameter("ranges", "1:1")
            parameter("ranges", "A:A")
        }
        val (header, firstColumn) = response.getValue("valueRanges").jsonArray.map { range ->
            range.jsonObject["values"]?.jsonArray.orEmpty().map(JsonElement::jsonArray)
        }
        return SheetIndex(
            header = header.firstOrNull().orEmpty().map { it.jsonPrimitive.content },
            firstColumn = firstColumn.map { it.firstOrNull()?.jsonPrimitive?.content.orEmpty() },
        )
    }

    suspend fun update(token: String, spreadsheetId: String, cells: List<CellUpdate>) {
        call(token, "$BASE_URL/$spreadsheetId/values:batchUpdate") {
            method = HttpMethod.Post
            setJson(
                buildJsonObject {
                    put("valueInputOption", "RAW")
                    putJsonArray("data") {
                        cells.forEach { cell ->
                            addJsonObject {
                                put("range", columnLetters(cell.column) + cell.row)
                                put("values", JsonArray(listOf(JsonArray(listOf(JsonPrimitive(cell.value))))))
                            }
                        }
                    }
                },
            )
        }
    }

    suspend fun append(token: String, spreadsheetId: String, rows: List<List<JsonElement>>) {
        call(token, "$BASE_URL/$spreadsheetId/values/A1:append") {
            method = HttpMethod.Post
            // RAW stores text as it is. SMS text must never be run as a formula.
            parameter("valueInputOption", "RAW")
            parameter("insertDataOption", "INSERT_ROWS")
            setJson(buildJsonObject { put("values", JsonArray(rows.map(::JsonArray))) })
        }
    }

    private suspend fun call(
        token: String,
        url: String,
        configure: HttpRequestBuilder.() -> Unit = {},
    ): JsonObject = try {
        val response = client.request(url) {
            bearerAuth(token)
            configure()
        }
        Json.parseToJsonElement(response.bodyAsText()).jsonObject
    } catch (e: ResponseException) {
        val reason = when (e.response.status.value) {
            401 -> Reason.UNAUTHORIZED
            403, 404 -> Reason.SHEET_UNAVAILABLE
            else -> Reason.OTHER
        }
        throw SheetsException(reason, e)
    } catch (e: IOException) {
        throw SheetsException(Reason.OFFLINE, e)
    }

    /** 0 is A, 25 is Z, 26 is AA. */
    private fun columnLetters(column: Int): String {
        val last = ('A' + column % 26).toString()
        return if (column < 26) last else columnLetters(column / 26 - 1) + last
    }

    private fun HttpRequestBuilder.setJson(json: JsonObject) =
        setBody(TextContent(json.toString(), ContentType.Application.Json))

    private fun newSpreadsheet(title: String, header: List<String>) = buildJsonObject {
        putJsonObject("properties") { put("title", title) }
        putJsonArray("sheets") {
            addJsonObject {
                putJsonObject("properties") {
                    put("title", title)
                    putJsonObject("gridProperties") { put("frozenRowCount", 1) }
                }
                putJsonArray("data") {
                    addJsonObject {
                        putJsonArray("rowData") {
                            addJsonObject {
                                putJsonArray("values") {
                                    header.forEach { name ->
                                        add(
                                            buildJsonObject {
                                                putJsonObject("userEnteredValue") { put("stringValue", name) }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private companion object {
        const val BASE_URL = "https://sheets.googleapis.com/v4/spreadsheets"
    }
}
