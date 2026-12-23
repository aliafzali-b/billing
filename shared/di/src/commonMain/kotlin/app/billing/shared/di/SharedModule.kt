package app.billing.shared.di

import app.billing.shared.data.GoogleBillSheet
import app.billing.shared.data.RoomBillRepository
import app.billing.shared.data.RoomCardRepository
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.BillSheet
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.ImportAndSendBills
import app.billing.shared.domain.ImportBillsFromSms
import app.billing.shared.network.SheetsApi
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Each platform must also provide a BillingDatabase, HttpClientEngine, SmsSource and SheetAccessTokenProvider. */
val sharedModule = module {
    singleOf(::RoomBillRepository) { bind<BillRepository>() }
    singleOf(::RoomCardRepository) { bind<CardRepository>() }
    singleOf(::SheetsApi)
    singleOf(::GoogleBillSheet) { bind<BillSheet>() }
    factoryOf(::ImportBillsFromSms)
    factoryOf(::ImportAndSendBills)
}
