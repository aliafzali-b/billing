package app.billing.core.designsystem

import android.icu.text.DateFormat
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import java.util.Date

private val SOLAR_HIJRI = ULocale("fa_IR@calendar=persian")

/** For example «چهارشنبه ۲ دی ۱۴۰۵». */
fun formatDay(epochMillis: Long): String =
    SimpleDateFormat("EEEE d MMMM y", SOLAR_HIJRI).format(Date(epochMillis))

/** For example «۱۸:۰۵». */
fun formatTime(epochMillis: Long): String =
    DateFormat.getPatternInstance(DateFormat.HOUR24_MINUTE, SOLAR_HIJRI).format(Date(epochMillis))
