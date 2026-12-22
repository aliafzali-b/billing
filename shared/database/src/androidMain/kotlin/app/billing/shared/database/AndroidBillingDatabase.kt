package app.billing.shared.database

import android.content.Context
import androidx.room3.Room

fun createBillingDatabase(context: Context): BillingDatabase =
    Room.databaseBuilder<BillingDatabase>(
        context = context,
        name = context.getDatabasePath("billing.db").absolutePath,
    ).buildWithBundledDriver()
