package app.billing.shared.di

import app.billing.shared.database.createBillingDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidSharedModule = module {
    single { createBillingDatabase(androidContext()) }
    single<HttpClientEngine> { OkHttp.create() }
}
