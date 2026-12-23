package app.billing.shared.domain

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** A date in the solar Hijri calendar that Iran uses. Create it with [of] when the day may be too high. */
data class SolarDate(val year: Int, val month: Int, val day: Int) : Comparable<SolarDate> {

    /** Days since 1 January 1970, so that dates can be compared and subtracted. */
    fun toEpochDay(): Long = yearStart(year) + daysBeforeMonth(month) + day - 1

    /** Keeps the day, or uses the last day when that month is shorter. */
    fun plusMonths(months: Int): SolarDate {
        val index = year * 12 + month - 1 + months
        return of(index.floorDiv(12), index.mod(12) + 1, day)
    }

    override fun compareTo(other: SolarDate): Int = toEpochDay().compareTo(other.toEpochDay())

    companion object {
        /** 1 Farvardin 1400 is 21 March 2021. */
        private const val START_YEAR = 1400
        private const val START_EPOCH_DAY = 18_707L

        /** Years of the 33-year cycle that have 366 days. Correct for all years this app can meet. */
        private val LEAP_YEARS = setOf(1, 5, 9, 13, 17, 22, 26, 30)

        fun of(year: Int, month: Int, day: Int) = SolarDate(year, month, minOf(day, monthLength(year, month)))

        fun monthLength(year: Int, month: Int): Int = when {
            month <= 6 -> 31
            month <= 11 || year.mod(33) in LEAP_YEARS -> 30
            else -> 29
        }

        fun fromEpochDay(epochDay: Long): SolarDate {
            var year = START_YEAR
            while (epochDay < yearStart(year)) year--
            while (epochDay >= yearStart(year + 1)) year++
            val dayOfYear = (epochDay - yearStart(year)).toInt()
            val month = (1..12).last { daysBeforeMonth(it) <= dayOfYear }
            return SolarDate(year, month, dayOfYear - daysBeforeMonth(month) + 1)
        }

        /** The date in the phone's time zone. */
        fun at(epochMillis: Long): SolarDate = fromEpochDay(
            Instant.fromEpochMilliseconds(epochMillis)
                .toLocalDateTime(TimeZone.currentSystemDefault()).date.toEpochDays().toLong(),
        )

        private fun daysBeforeMonth(month: Int) = (month - 1) * 31 - maxOf(0, month - 7)

        private fun yearLength(year: Int) = daysBeforeMonth(12) + monthLength(year, 12)

        private fun yearStart(year: Int): Long = if (year >= START_YEAR) {
            START_EPOCH_DAY + (START_YEAR until year).sumOf(::yearLength)
        } else {
            START_EPOCH_DAY - (year until START_YEAR).sumOf(::yearLength)
        }
    }
}
