package app.billing.shared.database

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

@Database(
    entities = [
        BillEntity::class,
        SheetEntity::class,
        CardEntity::class,
        TemplateEntity::class,
        InstallmentPlanEntity::class,
        InstallmentPaymentEntity::class,
        InstallmentRejectionEntity::class,
        TransferRejectionEntity::class,
    ],
    version = 8,
)
@ConstructedBy(BillingDatabaseConstructor::class)
abstract class BillingDatabase : RoomDatabase() {
    abstract fun billDao(): BillDao
    abstract fun cardDao(): CardDao
    abstract fun installmentDao(): InstallmentDao
    abstract fun sheetDao(): SheetDao
    abstract fun transferDao(): TransferDao
}

// Room generates the actual implementation for each platform.
@Suppress("NO_ACTUAL_FOR_EXPECT", "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object BillingDatabaseConstructor : RoomDatabaseConstructor<BillingDatabase> {
    override fun initialize(): BillingDatabase
}

internal fun RoomDatabase.Builder<BillingDatabase>.buildWithBundledDriver(): BillingDatabase =
    setDriver(BundledSQLiteDriver())
        .addMigrations(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
        )
        .build()
