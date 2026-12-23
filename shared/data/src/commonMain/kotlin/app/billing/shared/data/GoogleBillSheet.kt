package app.billing.shared.data

import app.billing.shared.database.BillEntity
import app.billing.shared.database.BillingDatabase
import app.billing.shared.database.SheetEntity
import app.billing.shared.domain.BillSheet
import app.billing.shared.domain.Currency
import app.billing.shared.domain.SendResult
import app.billing.shared.domain.SheetAccessTokenProvider
import app.billing.shared.domain.TransactionType
import app.billing.shared.network.CellUpdate
import app.billing.shared.network.SheetIndex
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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Instant

class GoogleBillSheet(
    database: BillingDatabase,
    private val api: SheetsApi,
    private val tokenProvider: SheetAccessTokenProvider,
) : BillSheet {
    private val dao = database.sheetDao()
    private val mutex = Mutex()

    override suspend fun sendChanges(): SendResult = mutex.withLock {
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
        var index = sheet?.let { indexOf(it, token) }
        if (sheet == null || index == null) {
            val created = api.create(token, SHEET_TITLE, HEADER + DETAILS_HEADER)
            sheet = SheetEntity(created.id, created.url)
            dao.replaceSheet(sheet)
            index = SheetIndex(header = HEADER + DETAILS_HEADER, firstColumn = HEADER.take(1))
        }
        val rows = index.firstColumn.withIndex().associate { (position, id) -> id to position + 1 }
        dao.unsentBills().map(BillEntity::id).filter(rows::containsKey)
            .chunked(BATCH_SIZE).forEach { batch -> dao.markSent(batch) }

        // Updates come right after reading the row numbers, before the user can move the rows.
        val detailColumns = detailColumns(token, sheet, index.header)
        val updated = updateChanged(token, sheet, rows, detailColumns)

        val missing = dao.unsentBills()
        missing.chunked(BATCH_SIZE).forEach { batch ->
            api.append(token, sheet.spreadsheetId, batch.map { it.toRow(detailColumns) })
            dao.markSent(batch.map(BillEntity::id))
            batch.filter(BillEntity::needsUpdate).forEach { markUpdated(it) }
        }
        return SendResult.Success(missing.size + updated, sheet.url)
    }

    /** Returns null when the sheet no longer exists or this account cannot open it. */
    private suspend fun indexOf(sheet: SheetEntity, token: String): SheetIndex? = try {
        api.readIndex(token, sheet.spreadsheetId)
    } catch (e: SheetsException) {
        if (e.reason == Reason.SHEET_UNAVAILABLE) null else throw e
    }

    /**
     * Finds the detail columns by name, because the user may have added columns of their own. Sheets
     * made by older versions do not have them, so they are added after the last named column.
     */
    private suspend fun detailColumns(token: String, sheet: SheetEntity, header: List<String>): List<Int> {
        var nextColumn = maxOf(header.size, HEADER.size)
        val added = mutableListOf<CellUpdate>()
        val columns = DETAILS_HEADER.map { name ->
            val existing = header.withIndex().find { (column, title) -> column >= HEADER.size && title == name }
            existing?.index ?: nextColumn++.also { added += CellUpdate(it, row = 1, value = name) }
        }
        if (added.isNotEmpty()) api.update(token, sheet.spreadsheetId, added)
        return columns
    }

    /** Returns how many rows were updated. A row the user removed from the sheet is not added again. */
    private suspend fun updateChanged(
        token: String,
        sheet: SheetEntity,
        rows: Map<String, Int>,
        detailColumns: List<Int>,
    ): Int {
        val changed = dao.changedBills()
        changed.chunked(BATCH_SIZE).forEach { batch ->
            val cells = batch.flatMap { bill ->
                val row = rows[bill.id] ?: return@flatMap emptyList()
                detailColumns.zip(bill.detailValues()) { column, value -> CellUpdate(column, row, value) }
            }
            if (cells.isNotEmpty()) api.update(token, sheet.spreadsheetId, cells)
            batch.forEach { markUpdated(it) }
        }
        return changed.count { it.id in rows }
    }

    private suspend fun markUpdated(bill: BillEntity) =
        dao.markUpdated(bill.id, bill.category, bill.tags, bill.note)

    private companion object {
        const val SHEET_TITLE = "تراکنش‌ها"
        const val BATCH_SIZE = 500
        val HEADER = listOf("شناسه", "تاریخ", "کارت", "نوع", "فرستنده", "مبلغ", "واحد پول")
        val DETAILS_HEADER = listOf("دسته", "تگ‌ها", "یادداشت")
    }
}

private fun typeName(type: TransactionType) = when (type) {
    TransactionType.DEPOSIT -> "واریز"
    TransactionType.WITHDRAWAL -> "برداشت"
    TransactionType.PURCHASE -> "خرید"
    TransactionType.TRANSFER -> "انتقال"
    TransactionType.BILL_PAYMENT -> "پرداخت قبض"
    TransactionType.OTHER -> "سایر"
}

private fun currencyName(currency: Currency) = when (currency) {
    Currency.IRR -> "ریال"
    Currency.IRT -> "تومان"
}

/** In the order of the detail columns. */
private fun BillEntity.detailValues() = listOf(category, tags, note)

private val DATE_FORMAT = LocalDateTime.Format {
    date(LocalDate.Formats.ISO)
    char(' ')
    hour()
    char(':')
    minute()
}

private fun BillEntity.toRow(detailColumns: List<Int>): List<JsonElement> {
    val receivedAt = Instant.fromEpochMilliseconds(receivedAtEpochMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val values = listOf(
        JsonPrimitive(id),
        JsonPrimitive(DATE_FORMAT.format(receivedAt)),
        JsonPrimitive(cardName),
        JsonPrimitive(typeName(TransactionType.valueOf(type))),
        JsonPrimitive(sender),
        JsonPrimitive(amountMinorUnits),
        JsonPrimitive(currencyName(Currency.valueOf(currencyCode))),
    )
    val details = detailColumns.zip(detailValues()).toMap()
    // A null leaves a column that belongs to the user empty.
    return values + (values.size..detailColumns.max()).map { column ->
        details[column]?.let(::JsonPrimitive) ?: JsonNull
    }
}
