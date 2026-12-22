package app.billing.shared.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey val id: String,
    val sender: String,
    val amountMinorUnits: Long,
    val currencyCode: String,
    val receivedAtEpochMillis: Long,
)
