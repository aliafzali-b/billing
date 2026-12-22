package app.billing.core.sms

import app.billing.shared.domain.SmsSource
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val smsModule = module {
    singleOf(::AndroidSmsSource) { bind<SmsSource>() }
}
