package app.billing.shared.database

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey val id: String,
    val sender: String,
    val amountMinorUnits: Long,
    val currencyCode: String,
    val receivedAtEpochMillis: Long,
    @ColumnInfo(defaultValue = "") val cardName: String = "",
    @ColumnInfo(defaultValue = "OTHER") val type: String = "OTHER",
    /** True once the bill is in the user's Google Sheet. */
    @ColumnInfo(defaultValue = "0") val isSent: Boolean = false,
)
