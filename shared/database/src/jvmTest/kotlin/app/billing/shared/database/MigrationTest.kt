package app.billing.shared.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class MigrationTest {
    @Test
    fun version1BillsSurviveAndAreUnsent() = runTest {
        val directory = Files.createTempDirectory("billing").toFile()
        val path = directory.resolve("billing.db").path
        val oldDatabase = BundledSQLiteDriver().open(path)
        oldDatabase.execSQL(
            "CREATE TABLE bills (id TEXT NOT NULL, sender TEXT NOT NULL, amountMinorUnits INTEGER NOT NULL, " +
                "currencyCode TEXT NOT NULL, receivedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(id))",
        )
        oldDatabase.execSQL("INSERT INTO bills VALUES ('a', 'ACME', 500, 'USD', 1)")
        oldDatabase.execSQL("PRAGMA user_version = 1")
        oldDatabase.close()

        val database = Room.databaseBuilder<BillingDatabase>(path).buildWithBundledDriver()
        try {
            assertEquals(listOf(BillEntity("a", "ACME", 500, "USD", 1)), database.sheetDao().unsentBills())
        } finally {
            database.close()
            directory.deleteRecursively()
        }
    }
}
