package app.billing.feature.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.billing.shared.domain.Card
import app.billing.shared.domain.CardRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import org.koin.compose.viewmodel.koinViewModel

internal class CardsViewModel(repository: CardRepository) : ViewModel() {
    val cards = repository.observeCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

/** [onEditCard] receives [Card.NEW_ID] when the user adds a card. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsRoute(onBack: () -> Unit, onEditCard: (Long) -> Unit) {
    val cards by koinViewModel<CardsViewModel>().cards.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cards_title)) },
                actions = { TextButton(onClick = onBack) { Text(stringResource(R.string.cards_back)) } },
            )
        },
    ) { innerPadding ->
        LazyColumn(Modifier.fillMaxSize().padding(innerPadding)) {
            item {
                Button(
                    onClick = { onEditCard(Card.NEW_ID) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Text(stringResource(R.string.cards_add))
                }
            }
            items(cards, key = Card::id) { card ->
                Text(
                    text = card.name,
                    modifier = Modifier.fillMaxWidth().clickable { onEditCard(card.id) }.padding(16.dp),
                )
                HorizontalDivider()
            }
        }
    }
}
