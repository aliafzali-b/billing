package app.billing.shared.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.first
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
        oldDatabase.execSQL("INSERT INTO bills VALUES ('a', 'ACME', 500, 'IRR', 1)")
        oldDatabase.execSQL("PRAGMA user_version = 1")
        oldDatabase.close()

        val database = Room.databaseBuilder<BillingDatabase>(path).buildWithBundledDriver()
        try {
            assertEquals(listOf(BillEntity("a", "ACME", 500, "IRR", 1)), database.sheetDao().unsentBills())
        } finally {
            database.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun version2CardsAndSentBillsSurvive() = runTest {
        val directory = Files.createTempDirectory("billing").toFile()
        val path = directory.resolve("billing.db").path
        val oldDatabase = BundledSQLiteDriver().open(path)
        listOf(
            "CREATE TABLE bills (id TEXT NOT NULL, sender TEXT NOT NULL, amountMinorUnits INTEGER NOT NULL, " +
                "currencyCode TEXT NOT NULL, receivedAtEpochMillis INTEGER NOT NULL, " +
                "cardName TEXT NOT NULL DEFAULT '', type TEXT NOT NULL DEFAULT 'OTHER', " +
                "isSent INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(id))",
            "CREATE TABLE sheet " +
                "(spreadsheetId TEXT NOT NULL, url TEXT NOT NULL, id INTEGER NOT NULL, PRIMARY KEY(id))",
            "CREATE TABLE cards (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, " +
                "matchText TEXT NOT NULL, currencyCode TEXT NOT NULL)",
            "CREATE TABLE templates (cardId INTEGER NOT NULL, position INTEGER NOT NULL, sender TEXT NOT NULL, " +
                "containsText TEXT NOT NULL, amountAfter TEXT NOT NULL, type TEXT NOT NULL, " +
                "PRIMARY KEY(cardId, position), " +
                "FOREIGN KEY(cardId) REFERENCES cards(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
            "INSERT INTO bills VALUES ('a', 'ACME', 500, 'USD', 1, 'Main', 'DEPOSIT', 1)",
            "INSERT INTO cards VALUES (1, 'Main', '', 'USD')",
            "INSERT INTO templates VALUES (1, 0, 'ACME', 'paid', '', 'DEPOSIT')",
            "INSERT INTO templates VALUES (1, 1, 'ACME', 'sent', '', 'TRANSFER')",
            "INSERT INTO templates VALUES (1, 2, 'OTHER', 'got', '', 'DEPOSIT')",
            "PRAGMA user_version = 2",
        ).forEach(oldDatabase::execSQL)
        oldDatabase.close()

        val database = Room.databaseBuilder<BillingDatabase>(path).buildWithBundledDriver()
        try {
            assertEquals(
                listOf(BillEntity("a", "ACME", 5, "IRR", 1, "Main", "DEPOSIT", isSent = true)),
                database.billDao().observeAll().first(),
            )
            assertEquals(0, database.billDao().observeUnsentCount().first())
            val card = database.cardDao().observeAll().first().single()
            assertEquals(setOf("ACME", "OTHER"), card.card.sender.split(",").toSet())
            assertEquals("IRR", card.card.currencyCode)
            assertEquals("مانده", card.card.balanceAfter)
            assertEquals(TemplateEntity(1, 0, "paid", "", "DEPOSIT"), card.templates.minBy { it.position })
            assertEquals(3, card.templates.size)
        } finally {
            database.close()
            directory.deleteRecursively()
        }
    }
}
