package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class SolarDateTest {
    @Test
    fun matchesKnownDates() {
        val known = mapOf(
            SolarDate(1348, 10, 11) to 0L, // 1 January 1970
            SolarDate(1399, 12, 30) to 18_706L, // 20 March 2021, the end of a leap year
            SolarDate(1400, 1, 1) to 18_707L,
            SolarDate(1403, 12, 30) to 20_167L, // 20 March 2025, the end of a leap year
            SolarDate(1404, 1, 1) to 20_168L,
            SolarDate(1405, 10, 2) to 20_810L, // 23 December 2026
        )
        known.forEach { (date, epochDay) ->
            assertEquals(epochDay, date.toEpochDay())
            assertEquals(date, SolarDate.fromEpochDay(epochDay))
        }
    }

    @Test
    fun everyDayConvertsBackToItself() {
        for (epochDay in 0L..40_000L) assertEquals(epochDay, SolarDate.fromEpochDay(epochDay).toEpochDay())
    }

    @Test
    fun monthsKeepTheDayWhenPossible() {
        val start = SolarDate(1405, 6, 31)
        assertEquals(SolarDate(1405, 7, 30), start.plusMonths(1))
        assertEquals(SolarDate(1405, 12, 29), start.plusMonths(6))
        assertEquals(SolarDate(1406, 1, 31), start.plusMonths(7))
        assertEquals(SolarDate(1408, 12, 30), start.plusMonths(42))
    }
}
