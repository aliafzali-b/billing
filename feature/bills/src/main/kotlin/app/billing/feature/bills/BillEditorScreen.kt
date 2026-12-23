package app.billing.feature.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillEditorRoute(billId: String, onDone: () -> Unit) {
    val viewModel = koinViewModel<BillEditorViewModel> { parametersOf(billId) }
    val usedCategories by viewModel.usedCategories.collectAsStateWithLifecycle()
    val bill = viewModel.bill

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.bills_edit_title)) },
                actions = {
                    TextButton(onClick = onDone) { Text(stringResource(R.string.bills_cancel)) }
                    TextButton(onClick = { viewModel.save(onDone) }, enabled = bill != null) {
                        Text(stringResource(R.string.bills_save))
                    }
                },
            )
        },
    ) { innerPadding ->
        if (bill == null) return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BillSummary(bill)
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
