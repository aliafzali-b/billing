package app.billing.core.designsystem

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.billing.shared.domain.Currency
import app.billing.shared.domain.Money
import app.billing.shared.domain.TransactionType
import java.text.NumberFormat
import java.util.Locale

private val PERSIAN = Locale.forLanguageTag("fa-IR")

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

/** The amount with Persian digits and separators, for example «۱٬۵۰۰٬۰۰۰ ریال». */
fun Money.label(resources: Resources): String =
    "${NumberFormat.getIntegerInstance(PERSIAN).format(minorUnits)} ${resources.getString(currency.labelResource)}"

@Composable
fun Money.label(): String =
    "${NumberFormat.getIntegerInstance(PERSIAN).format(minorUnits)} ${currency.label()}"

@Composable
fun Currency.label(): String = stringResource(labelResource)

private val Currency.labelResource: Int
    get() = when (this) {
        Currency.IRR -> R.string.currency_rial
        Currency.IRT -> R.string.currency_toman
    }

/** A number without separators, for example the year ۱۴۰۵. */
fun formatPlainNumber(number: Int): String =
    NumberFormat.getIntegerInstance(PERSIAN).apply { isGroupingUsed = false }.format(number)
