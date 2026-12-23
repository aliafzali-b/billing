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
    @ColumnInfo(defaultValue = "") val category: String = "",
    /** Separated by commas. */
    @ColumnInfo(defaultValue = "") val tags: String = "",
    @ColumnInfo(defaultValue = "") val note: String = "",
    /** True once the user has edited the details, so a new scan must not replace them. */
    @ColumnInfo(defaultValue = "0") val isEdited: Boolean = false,
    /** True while the sheet does not have the latest details. */
    @ColumnInfo(defaultValue = "0") val needsUpdate: Boolean = false,
    @ColumnInfo(defaultValue = "0") val cardId: Long = 0,
    val balanceMinorUnits: Long? = null,
)
