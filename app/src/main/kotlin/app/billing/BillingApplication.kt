package app.billing

import android.app.Application
import app.billing.core.autosend.autoSendModule
import app.billing.core.googleauth.googleAuthModule
import app.billing.core.reminders.remindersModule
import app.billing.core.sms.smsModule
import app.billing.feature.bills.billsModule
import app.billing.feature.cards.cardsModule
import app.billing.feature.dashboard.dashboardModule
import app.billing.feature.installments.installmentsModule
import app.billing.shared.di.androidSharedModule
import app.billing.shared.di.sharedModule
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import org.koin.dsl.module

internal val appModule = module {
    includes(
        sharedModule,
        androidSharedModule,
        autoSendModule,
        googleAuthModule,
        remindersModule,
        smsModule,
        billsModule,
        cardsModule,
        dashboardModule,
        installmentsModule,
    )
}

class BillingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@BillingApplication)
            modules(appModule)
            workManagerFactory()
        }
    }
}
