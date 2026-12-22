package app.billing.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.billing.shared.domain.Currency
import app.billing.shared.domain.TransactionType

@Composable
fun TransactionType.label(): String = stringResource(
    when (this) {
        TransactionType.DEPOSIT -> R.string.type_deposit
        TransactionType.WITHDRAWAL -> R.string.type_withdrawal
        TransactionType.PURCHASE -> R.string.type_purchase
        TransactionType.TRANSFER -> R.string.type_transfer
        TransactionType.BILL_PAYMENT -> R.string.type_bill_payment
        TransactionType.OTHER -> R.string.type_other
    },
)

@Composable
fun Currency.label(): String = when (this) {
    Currency.IRR -> stringResource(R.string.currency_rial)
    Currency.IRT -> stringResource(R.string.currency_toman)
    else -> name
}
