package app.billing.feature.bills

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val billsModule = module {
    viewModelOf(::BillsViewModel)
    viewModel { (billId: String) -> BillEditorViewModel(billId, get(), get()) }
}
