package app.billing.feature.cards

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val cardsModule = module {
    viewModelOf(::CardsViewModel)
    viewModel { (cardId: Long) -> CardEditorViewModel(cardId, get(), get()) }
}
