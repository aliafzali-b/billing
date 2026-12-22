package app.billing.shared.di

import app.billing.shared.data.RoomBillRepository
import app.billing.shared.domain.BillParser
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.ImportBillsFromSms
import app.billing.shared.domain.KeywordBillParser
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Each platform must also provide a BillingDatabase and an SmsSource. */
val sharedModule = module {
    singleOf(::RoomBillRepository) { bind<BillRepository>() }
    singleOf(::KeywordBillParser) { bind<BillParser>() }
    factoryOf(::ImportBillsFromSms)
}
