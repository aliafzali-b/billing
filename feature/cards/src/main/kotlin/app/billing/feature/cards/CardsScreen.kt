package app.billing.feature.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.billing.core.designsystem.AppIcon
import app.billing.core.designsystem.AppScreen
import app.billing.core.designsystem.EmptyState
import app.billing.shared.domain.CardRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import org.koin.compose.viewmodel.koinViewModel
import app.billing.shared.domain.Card as BankCard

internal class CardsViewModel(repository: CardRepository) : ViewModel() {
    /** Null while loading. */
    val cards = repository.observeCards()
        .stateIn<List<BankCard>?>(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** [onEditCard] receives [BankCard.NEW_ID] when the user adds a card. */
@Composable
fun CardsRoute(onBack: () -> Unit, onEditCard: (Long) -> Unit) {
    val cards by koinViewModel<CardsViewModel>().cards.collectAsStateWithLifecycle()
    AppScreen(
        title = stringResource(R.string.cards_title),
        onBack = onBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { onEditCard(BankCard.NEW_ID) }) {
                AppIcon(AppIcon.ADD, description = null, Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.cards_add))
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            // The space at the bottom keeps the last card clear of the button.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (cards?.isEmpty() == true) {
                item {
                    EmptyState(
                        icon = AppIcon.CARD,
                        title = stringResource(R.string.cards_empty_title),
                        text = stringResource(R.string.cards_empty),
                    )
                }
            }
            items(cards.orEmpty(), key = BankCard::id) { card -> CardRow(card, onClick = { onEditCard(card.id) }) }
        }
    }
}

@Composable
private fun CardRow(card: BankCard, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppIcon(AppIcon.CARD, description = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(card.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (card.accountNumber.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.cards_account_summary, card.accountNumber),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
