package app.billing.feature.bills

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.core.designsystem.CategoryField
import app.billing.core.designsystem.FormScreen
import app.billing.core.designsystem.Section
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
            Section(stringResource(R.string.bills_details_title)) {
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
                OutlinedTextField(
                    value = viewModel.note,
                    onValueChange = { viewModel.note = it },
                    label = { Text(stringResource(R.string.bills_note)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
