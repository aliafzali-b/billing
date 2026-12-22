package app.billing.shared.di

import app.billing.shared.database.createBillingDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidDatabaseModule = module {
    single { createBillingDatabase(androidContext()) }
}
