package app.billing.shared.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert

@Dao
interface SheetDao {
    @Query("SELECT * FROM sheet LIMIT 1")
    suspend fun sheet(): SheetEntity?

    @Query("SELECT * FROM bills WHERE isSent = 0 ORDER BY receivedAtEpochMillis")
    suspend fun unsentBills(): List<BillEntity>

    @Query("UPDATE bills SET isSent = 1 WHERE id IN (:billIds)")
    suspend fun markSent(billIds: List<String>)

    @Query("SELECT * FROM bills WHERE isSent = 1 AND needsUpdate = 1")
    suspend fun changedBills(): List<BillEntity>

    /** Leaves the bill waiting when the user edited it again while these details were being sent. */
    @Query(
        "UPDATE bills SET needsUpdate = 0 " +
            "WHERE id = :id AND category = :category AND tags = :tags AND note = :note",
    )
    suspend fun markUpdated(id: String, category: String, tags: String, note: String)

    /** A new sheet starts empty, so every bill has to be sent again. */
    @Transaction
    suspend fun replaceSheet(sheet: SheetEntity) {
        upsert(sheet)
        markAllUnsent()
    }

    @Upsert
    suspend fun upsert(sheet: SheetEntity)

    @Query("UPDATE bills SET isSent = 0")
    suspend fun markAllUnsent()
}
