package app.billing.shared.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY receivedAtEpochMillis DESC")
    fun observeAll(): Flow<List<BillEntity>>

    @Query(
        "SELECT category FROM bills WHERE category != '' " +
            "UNION SELECT category FROM templates WHERE category != '' ORDER BY category",
    )
    fun observeCategories(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM bills WHERE isSent = 0 OR needsUpdate = 1")
    fun observeUnsentCount(): Flow<Int>

    /** Adds new bills, updates those not sent yet, and returns how many were new. */
    @Transaction
    suspend fun save(bills: List<BillEntity>): Int = bills.count { bill ->
        val isNew = insertIfMissing(bill) != -1L
        if (!isNew) {
            updateUnsent(
                bill.id,
                bill.cardName,
                bill.type,
                bill.amountMinorUnits,
                bill.currencyCode,
                bill.category,
            )
            updateBalance(bill.id, bill.cardId, bill.balanceMinorUnits)
        }
        isNew
    }

    /** Returns -1 when the bill is already stored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(bill: BillEntity): Long

    // The sender and date are part of the ID, so they cannot change.
    @Query(
        "UPDATE bills SET cardName = :cardName, type = :type, amountMinorUnits = :amountMinorUnits, " +
            "currencyCode = :currencyCode, category = CASE WHEN isEdited = 1 THEN category ELSE :category END " +
            "WHERE id = :id AND isSent = 0",
    )
    suspend fun updateUnsent(
        id: String,
        cardName: String,
        type: String,
        amountMinorUnits: Long,
        currencyCode: String,
        category: String,
    )

    /** Also for bills in the sheet, because the sheet does not contain these values. */
    @Query(
        "UPDATE bills SET cardId = :cardId, balanceMinorUnits = :balanceMinorUnits " +
            "WHERE id = :id AND (cardId != :cardId OR balanceMinorUnits IS NOT :balanceMinorUnits)",
    )
    suspend fun updateBalance(id: String, cardId: Long, balanceMinorUnits: Long?)

    @Query(
        "UPDATE bills SET category = :category, tags = :tags, note = :note, isEdited = 1, needsUpdate = 1 " +
            "WHERE id = :id",
    )
    suspend fun updateDetails(id: String, category: String, tags: String, note: String)
}
