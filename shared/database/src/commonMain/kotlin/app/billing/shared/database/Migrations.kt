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

/**
 * Moves the sender from the templates to their card, and leaves only rial and toman. The removed
 * currencies counted hundredths, so dividing by 100 gives back the number that was in the SMS.
 */
internal val MIGRATION_3_4 = Migration(3, 4) { connection ->
    listOf(
        "ALTER TABLE cards RENAME COLUMN matchText TO accountNumber",
        "ALTER TABLE cards ADD COLUMN sender TEXT NOT NULL DEFAULT ''",
        "UPDATE cards SET sender = COALESCE((SELECT group_concat(DISTINCT templates.sender) " +
            "FROM templates WHERE templates.cardId = cards.id), '')",
        "ALTER TABLE templates DROP COLUMN sender",
        "UPDATE cards SET currencyCode = 'IRR' WHERE currencyCode NOT IN ('IRR', 'IRT')",
        "UPDATE bills SET amountMinorUnits = amountMinorUnits / 100, currencyCode = 'IRR' " +
            "WHERE currencyCode NOT IN ('IRR', 'IRT')",
    ).forEach(connection::execSQL)
}

/** Adds installment plans. */
internal val MIGRATION_4_5 = Migration(4, 5) { connection ->
    listOf(
        "CREATE TABLE IF NOT EXISTS installment_plans " +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, " +
            "amountMinorUnits INTEGER NOT NULL, currencyCode TEXT NOT NULL, firstDueEpochDay INTEGER NOT NULL, " +
            "count INTEGER NOT NULL, reminderDays INTEGER NOT NULL, cardName TEXT NOT NULL, category TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS installment_payments " +
            "(planId INTEGER NOT NULL, number INTEGER NOT NULL, billId TEXT NOT NULL, " +
            "PRIMARY KEY(planId, number), " +
            "FOREIGN KEY(planId) REFERENCES installment_plans(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
        "CREATE TABLE IF NOT EXISTS installment_rejections " +
            "(planId INTEGER NOT NULL, billId TEXT NOT NULL, " +
            "PRIMARY KEY(planId, billId), " +
            "FOREIGN KEY(planId) REFERENCES installment_plans(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
    ).forEach(connection::execSQL)
}

/** Adds the balance that a bank SMS shows, and the card a bill belongs to. The next scan fills both in. */
internal val MIGRATION_5_6 = Migration(5, 6) { connection ->
    listOf(
        "ALTER TABLE bills ADD COLUMN cardId INTEGER NOT NULL DEFAULT 0",
        "ALTER TABLE bills ADD COLUMN balanceMinorUnits INTEGER",
        "ALTER TABLE cards ADD COLUMN balanceAfter TEXT NOT NULL DEFAULT ''",
        "UPDATE cards SET balanceAfter = 'مانده'",
    ).forEach(connection::execSQL)
}

/** Installment plans can also be expected income. */
internal val MIGRATION_6_7 = Migration(6, 7) { connection ->
    connection.execSQL("ALTER TABLE installment_plans ADD COLUMN isIncome INTEGER NOT NULL DEFAULT 0")
}

/** Remembers which pairs of bills are not transfers between the user's own cards. */
internal val MIGRATION_7_8 = Migration(7, 8) { connection ->
    connection.execSQL(
        "CREATE TABLE transfer_rejections (withdrawalId TEXT NOT NULL, depositId TEXT NOT NULL, " +
            "PRIMARY KEY(withdrawalId, depositId))",
    )
}
