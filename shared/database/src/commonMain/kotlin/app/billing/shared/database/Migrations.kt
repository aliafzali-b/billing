package app.billing.shared.database

import androidx.room3.migration.Migration
import androidx.sqlite.execSQL

/** Adds cards, SMS templates and the link to the user's Google Sheet. */
internal val MIGRATION_1_2 = Migration(1, 2) { connection ->
    listOf(
        "ALTER TABLE bills ADD COLUMN cardName TEXT NOT NULL DEFAULT ''",
        "ALTER TABLE bills ADD COLUMN type TEXT NOT NULL DEFAULT 'OTHER'",
        "ALTER TABLE bills ADD COLUMN isSent INTEGER NOT NULL DEFAULT 0",
        "CREATE TABLE IF NOT EXISTS sheet " +
            "(spreadsheetId TEXT NOT NULL, url TEXT NOT NULL, id INTEGER NOT NULL, PRIMARY KEY(id))",
        "CREATE TABLE IF NOT EXISTS cards " +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, " +
            "matchText TEXT NOT NULL, currencyCode TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS templates " +
            "(cardId INTEGER NOT NULL, position INTEGER NOT NULL, sender TEXT NOT NULL, " +
            "containsText TEXT NOT NULL, amountAfter TEXT NOT NULL, type TEXT NOT NULL, " +
            "PRIMARY KEY(cardId, position), " +
            "FOREIGN KEY(cardId) REFERENCES cards(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
    ).forEach(connection::execSQL)
}

/** Adds the category, tags and note of a bill, and a template's default category. */
internal val MIGRATION_2_3 = Migration(2, 3) { connection ->
    listOf(
        "ALTER TABLE bills ADD COLUMN category TEXT NOT NULL DEFAULT ''",
        "ALTER TABLE bills ADD COLUMN tags TEXT NOT NULL DEFAULT ''",
        "ALTER TABLE bills ADD COLUMN note TEXT NOT NULL DEFAULT ''",
        "ALTER TABLE bills ADD COLUMN isEdited INTEGER NOT NULL DEFAULT 0",
        "ALTER TABLE bills ADD COLUMN needsUpdate INTEGER NOT NULL DEFAULT 0",
        "ALTER TABLE templates ADD COLUMN category TEXT NOT NULL DEFAULT ''",
    ).forEach(connection::execSQL)
}
