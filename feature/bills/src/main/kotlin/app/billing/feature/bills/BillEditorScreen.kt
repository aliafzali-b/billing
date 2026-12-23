package app.billing.feature.bills

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.core.designsystem.BillSummary
import app.billing.core.designsystem.CategoryField
import app.billing.core.designsystem.Choices
import app.billing.core.designsystem.FormScreen
import app.billing.core.designsystem.Section
import app.billing.shared.domain.SpecialCategory
import app.billing.shared.domain.TransactionType
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun BillEditorRoute(billId: String, onDone: () -> Unit) {
    val viewModel = koinViewModel<BillEditorViewModel> { parametersOf(billId) }
    val usedCategories by viewModel.usedCategories.collectAsStateWithLifecycle()
    val bill = viewModel.bill

    FormScreen(
        title = stringResource(R.string.bills_edit_title),
        onBack = onDone,
        onSave = { viewModel.save(onDone) },
        canSave = bill != null,
    ) {
        if (bill != null) {
            BillSummary(bill, showDay = true)
            Section(stringResource(R.string.bills_note)) {
                NoteField(viewModel.note, onChange = { viewModel.note = it })
            }
            Section(stringResource(R.string.bills_details_title)) {
                // Tapping the chosen one again clears it.
                Choices(quickCategories(bill.type), viewModel.category, { it }) {
                    viewModel.category = if (viewModel.category == it) "" else it
                }
                CategoryField(stringResource(R.string.bills_category), viewModel.category, usedCategories) {
                    viewModel.category = it
                }
                OutlinedTextField(
                    value = viewModel.tags,
                    onValueChange = { viewModel.tags = it },
                    label = { Text(stringResource(R.string.bills_tags)) },
                    supportingText = { Text(stringResource(R.string.bills_tags_help)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** The categories that change the numbers on the dashboard. */
private fun quickCategories(type: TransactionType): List<String> = when (type) {
    TransactionType.DEPOSIT -> listOf(SpecialCategory.SALARY, SpecialCategory.OWN_TRANSFER)
    TransactionType.WITHDRAWAL -> listOf(SpecialCategory.OWN_TRANSFER)
}

/** An empty note opens the keyboard at once, so writing it takes one tap. */
@Composable
private fun NoteField(note: String, onChange: (String) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (note.isEmpty()) focusRequester.requestFocus() }
    OutlinedTextField(
        value = note,
        onValueChange = onChange,
        placeholder = { Text(stringResource(R.string.bills_note_hint)) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
    )
}
