package app.billing.core.designsystem

import android.icu.text.DateFormat
import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.icu.util.ULocale
import app.billing.shared.domain.SolarDate
import java.util.Date

private val SOLAR_HIJRI = ULocale("fa_IR@calendar=persian")
private const val MILLIS_PER_DAY = 86_400_000L

/** For example «چهارشنبه ۲ دی ۱۴۰۵». */
fun formatDay(epochMillis: Long): String =
    SimpleDateFormat("EEEE d MMMM y", SOLAR_HIJRI).format(Date(epochMillis))

/** For example «۱۸:۰۵». */
fun formatTime(epochMillis: Long): String =
    DateFormat.getPatternInstance(DateFormat.HOUR24_MINUTE, SOLAR_HIJRI).format(Date(epochMillis))

/** For example «۲ دی ۱۴۰۵». */
fun formatDate(date: SolarDate): String = formatSolar(date, "d MMMM y")

/** For example «دی ۱۴۰۵». */
fun formatMonth(date: SolarDate): String = formatSolar(date, "MMMM y")

internal fun monthName(month: Int): String = formatSolar(SolarDate(1400, month, 1), "MMMM")

private fun formatSolar(date: SolarDate, pattern: String): String =
    SimpleDateFormat(pattern, SOLAR_HIJRI)
        .apply { timeZone = TimeZone.GMT_ZONE }
        .format(Date(date.toEpochDay() * MILLIS_PER_DAY))
