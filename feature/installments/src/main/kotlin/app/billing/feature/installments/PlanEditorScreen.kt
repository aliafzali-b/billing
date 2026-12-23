package app.billing.feature.installments

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.core.designsystem.CategoryField
import app.billing.core.designsystem.Choices
import app.billing.core.designsystem.DeleteButton
import app.billing.core.designsystem.FormScreen
import app.billing.core.designsystem.Section
import app.billing.core.designsystem.SolarDateField
import app.billing.core.designsystem.formatDate
import app.billing.core.designsystem.formatPlainNumber
import app.billing.core.designsystem.label
import app.billing.shared.domain.Currency
import app.billing.shared.domain.InstallmentPlan
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** A negative value never matches a day, so it means no reminder. */
private val REMINDER_OPTIONS = listOf(-1, 0, 1, 3, 7)

@Composable
fun PlanEditorRoute(planId: Long, onDone: () -> Unit) {
    val viewModel = koinViewModel<PlanEditorViewModel> { parametersOf(planId) }
    val plan = viewModel.plan ?: return
    val cardNames by viewModel.cardNames.collectAsStateWithLifecycle()
    val usedCategories by viewModel.usedCategories.collectAsStateWithLifecycle()
    val isNew = plan.id == InstallmentPlan.NEW_ID

    // The plan is saved even when notifications are refused. The list then explains how to allow them.
    val askForNotifications = rememberLauncherForActivityResult(RequestPermission()) { viewModel.save(onDone) }

    FormScreen(
        title = stringResource(if (isNew) R.string.installments_new_title else R.string.installments_edit_title),
        onBack = onDone,
        onSave = {
            if (plan.reminderDays >= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.save(onDone)
            }
        },
        canSave = plan.isComplete,
        saveHint = if (plan.isComplete) null else stringResource(R.string.installments_incomplete),
    ) {
        Section(stringResource(R.string.installments_info_title)) {
            Choices(PlanType.entries, plan.type, { stringResource(it.label) }, viewModel::setType)
            OutlinedTextField(
                value = plan.title,
                onValueChange = { viewModel.edit { copy(title = it) } },
                label = { Text(stringResource(R.string.installments_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            NumberField(
                label = stringResource(R.string.installments_amount),
                value = viewModel.amountText,
                help = if (plan.amount.minorUnits > 0) plan.amount.label() else null,
                onChange = viewModel::setAmount,
            )
            Choices(Currency.entries, plan.amount.currency, { it.label() }) {
                viewModel.edit { copy(amount = amount.copy(currency = it)) }
            }
        }

        Section(stringResource(R.string.installments_dates_title)) {
            SolarDateField(
                label = stringResource(R.string.installments_first_due),
                date = plan.firstDue,
                years = viewModel.today.year - 1..viewModel.today.year + 1,
                onChange = { viewModel.edit { copy(firstDue = it) } },
            )
            NumberField(
                label = stringResource(R.string.installments_count),
                value = viewModel.countText,
                help = if (plan.isComplete) {
                    stringResource(R.string.installments_last_due, formatDate(plan.installments.last().due))
                } else {
                    null
                },
                onChange = viewModel::setCount,
            )
            if (isNew && !plan.isIncome) {
                Text(
                    text = stringResource(R.string.installments_started_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Section(stringResource(R.string.installments_reminder_title)) {
            Choices(REMINDER_OPTIONS, plan.reminderDays, { reminderLabel(it) }) {
                viewModel.edit { copy(reminderDays = it) }
            }
        }

        Section(stringResource(R.string.installments_optional_title)) {
            if (cardNames.isNotEmpty()) {
                // Tapping the chosen card again clears it.
                Choices(cardNames.distinct(), plan.cardName, { it }) { name ->
                    viewModel.edit { copy(cardName = if (cardName == name) "" else name) }
                }
            }
            if (!plan.isSalary) {
                CategoryField(stringResource(R.string.installments_category), plan.category, usedCategories) {
                    viewModel.edit { copy(category = it) }
                }
            }
        }

        if (!isNew) {
            PaidInstallments(plan, viewModel::setPaid)
            DeleteButton(
                label = stringResource(R.string.installments_delete),
                itemName = plan.title,
                consequence = stringResource(R.string.installments_delete_text),
                onDelete = { viewModel.delete(onDone) },
            )
        }
    }
}

private val PlanType.label: Int
    get() = when (this) {
        PlanType.INSTALLMENT -> R.string.installments_type_installment
        PlanType.SALARY -> R.string.installments_type_salary
        PlanType.OTHER_INCOME -> R.string.installments_type_income
    }

@Composable
private fun reminderLabel(days: Int): String = when (days) {
    -1 -> stringResource(R.string.installments_reminder_none)
    0 -> stringResource(R.string.installments_reminder_same_day)
    else -> stringResource(R.string.installments_reminder_days, days)
}

@Composable
private fun PaidInstallments(plan: InstallmentPlan, onChange: (Int, Boolean) -> Unit) {
    Section(stringResource(R.string.installments_paid_title)) {
        plan.installments.forEach { installment ->
            Row(
                modifier = Modifier.fillMaxWidth().toggleable(
                    value = installment.isPaid,
                    role = Role.Checkbox,
                    onValueChange = { onChange(installment.number, it) },
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${formatPlainNumber(installment.number)}. ${formatDate(installment.due)}", Modifier.weight(1f))
                Checkbox(checked = installment.isPaid, onCheckedChange = null)
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, help: String?, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        supportingText = help?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}
