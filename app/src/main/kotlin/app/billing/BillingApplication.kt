package app.billing

import android.app.Application
import app.billing.core.sms.smsModule
import app.billing.feature.bills.billsModule
import app.billing.shared.di.androidDatabaseModule
import app.billing.shared.di.sharedModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

internal val appModule = module {
    includes(sharedModule, androidDatabaseModule, smsModule, billsModule)
}

class BillingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@BillingApplication)
            modules(appModule)
        }
    }
}
