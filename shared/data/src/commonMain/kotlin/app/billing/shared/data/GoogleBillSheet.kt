package app.billing.shared.data

import app.billing.shared.database.BillEntity
import app.billing.shared.database.BillingDatabase
import app.billing.shared.database.SheetEntity
import app.billing.shared.domain.BillSheet
import app.billing.shared.domain.SendResult
import app.billing.shared.domain.SheetAccessTokenProvider
import app.billing.shared.network.SheetsApi
import app.billing.shared.network.SheetsException
import app.billing.shared.network.SheetsException.Reason
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonUnquotedLiteral
import kotlin.time.Instant

class GoogleBillSheet(
    database: BillingDatabase,
    private val api: SheetsApi,
    private val tokenProvider: SheetAccessTokenProvider,
) : BillSheet {
    private val dao = database.sheetDao()
    private val mutex = Mutex()

    override suspend fun sendNew(): SendResult = mutex.withLock {
        val token = tokenProvider.accessToken() ?: return SendResult.SignInRequired
        try {
            send(token)
        } catch (e: SheetsException) {
            when (e.reason) {
                Reason.OFFLINE -> SendResult.Offline
                Reason.UNAUTHORIZED -> SendResult.SignInRequired
                Reason.SHEET_UNAVAILABLE, Reason.OTHER -> SendResult.Failed
            }
        }
    }

    private suspend fun send(token: String): SendResult {
        // Reading the IDs first avoids duplicates when an earlier send worked but its reply was lost.
        var sheet = dao.sheet()
        var idsInSheet = sheet?.let { idsIn(it, token) }
        if (sheet == null || idsInSheet == null) {
            val created = api.create(token, SHEET_TITLE, HEADER)
            sheet = SheetEntity(created.id, created.url)
            dao.replaceSheet(sheet)
            idsInSheet = emptySet()
        }

        val (alreadyThere, missing) = dao.unsentBills().partition { it.id in idsInSheet }
        alreadyThere.chunked(BATCH_SIZE).forEach { batch -> dao.markSent(batch.map(BillEntity::id)) }
        missing.chunked(BATCH_SIZE).forEach { batch ->
            api.append(token, sheet.spreadsheetId, batch.map(BillEntity::toRow))
            dao.markSent(batch.map(BillEntity::id))
        }
        return SendResult.Success(missing.size, sheet.url)
    }

    /** Returns null when the sheet no longer exists or this account cannot open it. */
    private suspend fun idsIn(sheet: SheetEntity, token: String): Set<String>? = try {
        api.readFirstColumn(token, sheet.spreadsheetId)
    } catch (e: SheetsException) {
        if (e.reason == Reason.SHEET_UNAVAILABLE) null else throw e
    }

    private companion object {
        const val SHEET_TITLE = "Bills"
        const val BATCH_SIZE = 500
        val HEADER = listOf("ID", "Date", "Card", "Type", "Sender", "Amount", "Currency")
    }
}

private val DATE_FORMAT = LocalDateTime.Format {
    date(LocalDate.Formats.ISO)
    char(' ')
    hour()
    char(':')
    minute()
}

@OptIn(ExperimentalSerializationApi::class)
private fun BillEntity.toRow(): List<JsonPrimitive> {
    val receivedAt = Instant.fromEpochMilliseconds(receivedAtEpochMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    return listOf(
        JsonPrimitive(id),
        JsonPrimitive(DATE_FORMAT.format(receivedAt)),
        JsonPrimitive(cardName),
        JsonPrimitive(type),
        JsonPrimitive(sender),
        // Writes the exact decimal digits as a number, without going through Double.
        JsonUnquotedLiteral(toDomain().amount.toDecimalString()),
        JsonPrimitive(currencyCode),
    )
}
