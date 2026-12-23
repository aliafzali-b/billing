package app.billing.feature.cards

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.core.designsystem.AppIcon
import app.billing.core.designsystem.CategoryField
import app.billing.core.designsystem.FormScreen
import app.billing.core.designsystem.Section
import app.billing.core.designsystem.label
import app.billing.shared.domain.BankPreset
import app.billing.shared.domain.Card
import app.billing.shared.domain.Currency
import app.billing.shared.domain.SmsTemplate
import app.billing.shared.domain.TransactionType
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CardEditorRoute(cardId: Long, onDone: () -> Unit) {
    val viewModel = koinViewModel<CardEditorViewModel> { parametersOf(cardId) }
    val card = viewModel.card ?: return
    val usedCategories by viewModel.usedCategories.collectAsStateWithLifecycle()
    val isNew = card.id == Card.NEW_ID

    FormScreen(
        title = stringResource(if (isNew) R.string.cards_add else R.string.cards_edit_title),
        onBack = onDone,
        onSave = { viewModel.save(onDone) },
        canSave = card.isComplete,
        saveHint = if (card.isComplete) null else stringResource(R.string.cards_incomplete),
    ) {
        if (isNew) {
            Section(stringResource(R.string.cards_preset_title)) { PresetPicker(viewModel::applyPreset) }
        }

        Section(stringResource(R.string.cards_info_title)) {
            Field(R.string.cards_name, card.name) { viewModel.edit { copy(name = it) } }
            Field(R.string.cards_sender, card.sender, R.string.cards_sender_help, isCode = true) {
                viewModel.edit { copy(sender = it) }
            }
            Field(R.string.cards_account, card.accountNumber, R.string.cards_account_help, isCode = true) {
                viewModel.edit { copy(accountNumber = it) }
            }
            Choices(Currency.entries, card.currency, { it.label() }) { viewModel.edit { copy(currency = it) } }
        }

        Text(stringResource(R.string.cards_templates_help), color = MaterialTheme.colorScheme.onSurfaceVariant)
        card.templates.forEachIndexed { index, template ->
            TemplateEditor(
                template = template,
                usedCategories = usedCategories,
                onEdit = { change -> viewModel.editTemplate(index, change) },
                onRemove = {
                    viewModel.edit { copy(templates = templates.filterIndexed { i, _ -> i != index }) }
                },
            )
        }
        OutlinedButton(
            onClick = { viewModel.edit { copy(templates = templates + SmsTemplate()) } },
            modifier = Modifier.fillMaxWidth(),
        ) {
            AppIcon(AppIcon.ADD, description = null, Modifier.padding(end = 8.dp))
            Text(stringResource(R.string.cards_add_template))
        }

        SampleTester(viewModel)
        if (!isNew) DeleteButton(card.name, onDelete = { viewModel.delete(onDone) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetPicker(onPick: (BankPreset, String) -> Unit) {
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
    onEdit: (SmsTemplate.() -> SmsTemplate) -> Unit,
    onRemove: () -> Unit,
) {
    Section(template.type.label()) {
        Choices(TransactionType.entries, template.type, { it.label() }) { onEdit { copy(type = it) } }
        Field(R.string.cards_contains, template.containsText, R.string.cards_contains_help) {
            onEdit { copy(containsText = it) }
        }
        Field(R.string.cards_amount_after, template.amountAfter, R.string.cards_amount_after_help) {
            onEdit { copy(amountAfter = it) }
        }
        CategoryField(stringResource(R.string.cards_category), template.category, usedCategories) {
            onEdit { copy(category = it) }
        }
        TextButton(onClick = onRemove) {
            Text(stringResource(R.string.cards_remove_template), color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun SampleTester(viewModel: CardEditorViewModel) {
    Section(stringResource(R.string.cards_test_title)) {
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
                text = if (result == null) {
                    stringResource(R.string.cards_test_no_match)
                } else {
                    "${result.type.label()}: ${result.amount.label()}"
                },
                style = MaterialTheme.typography.titleMedium,
                color = with(MaterialTheme.colorScheme) { if (result == null) error else tertiary },
            )
        }
    }
}

@Composable
private fun DeleteButton(cardName: String, onDelete: () -> Unit) {
    var isAsking by remember { mutableStateOf(false) }
    TextButton(onClick = { isAsking = true }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.cards_delete), color = MaterialTheme.colorScheme.error)
    }
    if (isAsking) {
        AlertDialog(
            onDismissRequest = { isAsking = false },
            title = { Text(stringResource(R.string.cards_delete_title, cardName)) },
            text = { Text(stringResource(R.string.cards_delete_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isAsking = false
                        onDelete()
                    },
                ) {
                    Text(stringResource(R.string.cards_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { isAsking = false }) { Text(stringResource(R.string.cards_cancel)) }
            },
        )
    }
}

/** [isCode] keeps numbers such as +98 2000 or 10.123.1 in their left-to-right order. */
@Composable
private fun Field(
    @StringRes label: Int,
    value: String,
    @StringRes help: Int? = null,
    isCode: Boolean = false,
    onChange: (String) -> Unit,
) {
    val textStyle = LocalTextStyle.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        supportingText = help?.let { { Text(stringResource(it)) } },
        singleLine = true,
        textStyle = if (isCode) {
            textStyle.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left)
        } else {
            textStyle
        },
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
