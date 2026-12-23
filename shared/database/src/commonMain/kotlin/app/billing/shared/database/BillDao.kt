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

    @Query("SELECT COUNT(*) FROM bills WHERE isSent = 0")
    fun observeUnsentCount(): Flow<Int>

    /** Adds new bills, updates those not sent yet, and returns how many were new. */
    @Transaction
    suspend fun save(bills: List<BillEntity>): Int = bills.chunked(500).sumOf { batch ->
        val ids = batch.map(BillEntity::id)
        val stored = storedIds(ids).size
        deleteUnsent(ids)
        insertMissing(batch)
        ids.distinct().size - stored
    }

    @Query("SELECT id FROM bills WHERE id IN (:ids)")
    suspend fun storedIds(ids: List<String>): List<String>

    @Query("DELETE FROM bills WHERE isSent = 0 AND id IN (:ids)")
    suspend fun deleteUnsent(ids: List<String>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(bills: List<BillEntity>)
}
