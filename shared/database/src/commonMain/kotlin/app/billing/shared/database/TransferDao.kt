package app.billing.shared.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferDao {
    @Query("SELECT * FROM transfer_rejections")
    fun observeRejections(): Flow<List<TransferRejectionEntity>>

    @Upsert
    suspend fun reject(rejection: TransferRejectionEntity)
}
