package app.billing.shared.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY receivedAtEpochMillis DESC")
    fun observeAll(): Flow<List<BillEntity>>

    /** Returns one row ID per bill, or -1 for a bill that was already stored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNew(bills: List<BillEntity>): List<Long>
}
