package app.billing.shared.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** The spreadsheet this app created. There is only ever one row. */
@Entity(tableName = "sheet")
data class SheetEntity(
    val spreadsheetId: String,
    val url: String,
    @PrimaryKey val id: Int = 0,
)
