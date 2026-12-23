package app.billing.feature.cards

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.core.designsystem.CategoryField
import app.billing.core.designsystem.label
import app.billing.shared.domain.BankPreset
import app.billing.shared.domain.Currency
import app.billing.shared.domain.SmsTemplate
import app.billing.shared.domain.TransactionType
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import app.billing.shared.domain.Card as BankCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardEditorRoute(cardId: Long, onDone: () -> Unit) {
    val viewModel = koinViewModel<CardEditorViewModel> { parametersOf(cardId) }
    val card = viewModel.card ?: return
    val usedCategories by viewModel.usedCategories.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cards_edit_title)) },
                actions = {
                    TextButton(onClick = onDone) { Text(stringResource(R.string.cards_cancel)) }
                    TextButton(onClick = { viewModel.save(onDone) }, enabled = card.isComplete) {
                        Text(stringResource(R.string.cards_save))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (card.id == BankCard.NEW_ID) PresetPicker(viewModel::applyPreset)

            Field(R.string.cards_name, card.name) { viewModel.edit { copy(name = it) } }
            Field(R.string.cards_match_text, card.matchText, R.string.cards_match_text_help) {
                viewModel.edit { copy(matchText = it) }
            }
            Choices(Currency.entries, card.currency, { it.label() }) { viewModel.edit { copy(currency = it) } }

            card.templates.forEachIndexed { index, template ->
                TemplateEditor(
                    template = template,
                    usedCategories = usedCategories,
                    senderHelp = if (index == 0) null else R.string.cards_sender_help,
                    onEdit = { change -> viewModel.editTemplate(index, change) },
                    onRemove = {
                        viewModel.edit { copy(templates = templates.filterIndexed { i, _ -> i != index }) }
                    },
                )
            }
            OutlinedButton(
                onClick = {
                    viewModel.edit { copy(templates = templates + SmsTemplate()) }
                },
            ) {
                Text(stringResource(R.string.cards_add_template))
            }

            SampleTester(viewModel)

            if (card.id != BankCard.NEW_ID) {
                TextButton(onClick = { viewModel.delete(onDone) }) {
                    Text(stringResource(R.string.cards_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetPicker(onPick: (BankPreset, String) -> Unit) {
    Text(stringResource(R.string.cards_preset_title))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BankPreset.entries.forEach { preset ->
            val bankName = stringResource(
                when (preset) {
                    BankPreset.MELLAT -> R.string.cards_bank_mellat
                    BankPreset.SEPAH -> R.string.cards_bank_sepah
                    BankPreset.RESALAT -> R.string.cards_bank_resalat
                },
            )
            SuggestionChip(onClick = { onPick(preset, bankName) }, label = { Text(bankName) })
        }
    }
}

@Composable
private fun TemplateEditor(
    template: SmsTemplate,
    usedCategories: List<String>,
    @StringRes senderHelp: Int?,
    onEdit: (SmsTemplate.() -> SmsTemplate) -> Unit,
    onRemove: () -> Unit,
) {
    Card {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(R.string.cards_sender, template.sender, senderHelp) { onEdit { copy(sender = it) } }
            Field(R.string.cards_contains, template.containsText) { onEdit { copy(containsText = it) } }
            Field(R.string.cards_amount_after, template.amountAfter, R.string.cards_amount_after_help) {
                onEdit { copy(amountAfter = it) }
            }
            Choices(TransactionType.entries, template.type, { it.label() }) { onEdit { copy(type = it) } }
            CategoryField(stringResource(R.string.cards_category), template.category, usedCategories) {
                onEdit { copy(category = it) }
            }
            TextButton(onClick = onRemove) { Text(stringResource(R.string.cards_remove_template)) }
        }
    }
}

@Composable
private fun SampleTester(viewModel: CardEditorViewModel) {
    Text(stringResource(R.string.cards_test_title), style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(
        value = viewModel.sampleSms,
        onValueChange = { viewModel.sampleSms = it },
        label = { Text(stringResource(R.string.cards_test_sms)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
    if (viewModel.sampleSms.isNotBlank()) {
        val result = viewModel.sampleResult
        Text(
            if (result == null) {
                stringResource(R.string.cards_test_no_match)
            } else {
                "${result.type.label()}: ${result.amount.toDecimalString()} ${result.amount.currency.label()}"
            },
        )
    }
}

@Composable
private fun Field(
    @StringRes label: Int,
    value: String,
    @StringRes help: Int? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        supportingText = help?.let { { Text(stringResource(it)) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
            )
        }
    }
}
