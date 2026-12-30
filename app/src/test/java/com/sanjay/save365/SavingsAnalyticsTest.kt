package com.sanjay.save365

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class SavingsAnalyticsTest {
    private val utc = ZoneId.of("UTC")
    private fun date(value: String) = LocalDate.parse(value)
    private fun deposit(number: Int, at: String) = Deposit(number, Instant.parse(at).toEpochMilli())
    private fun challenge(vararg deposits: Deposit, multiplier: Int = 1) =
        Challenge(name = "Test", count = 365, multiplier = multiplier, deposits = deposits.toList())

    @Test fun groupedDepositsAndMonthlyStatsUseActualMultipliedAmount() {
        val c = challenge(
            deposit(10, "2026-12-31T15:00:00Z"),
            deposit(20, "2027-01-01T08:00:00Z"),
            deposit(30, "2027-01-01T09:00:00Z"),
            deposit(40, "2027-01-02T08:00:00Z"),
            multiplier = 2
        )
        val a = SavingsAnalytics.from(c, date("2027-01-02"), utc)
        assertEquals(DailySavings(100, 2), a.daily[date("2027-01-01")])
        val jan = a.month(YearMonth.of(2027, 1))
        assertEquals(180L, jan.total)
        assertEquals(3, jan.deposits)
        assertEquals(2, jan.savingDays)
        assertEquals(90L, jan.averagePerSavingDay)
        assertEquals(date("2027-01-01"), jan.bestDay)
        assertEquals(100L, jan.bestDayTotal)
        assertEquals(20L, a.month(YearMonth.of(2026, 12)).total)
        assertEquals(3, a.currentStreak)
        assertEquals(3, a.bestStreak)
        assertEquals(listOf(0L,0L,0L,0L,20L,180L), a.recentMonths(YearMonth.of(2027,1)).map{it.total})
    }

    @Test fun streakRemainsAliveThroughTodayButResetsAfterMissedDay() {
        val c = challenge(
            deposit(1,"2027-01-01T08:00:00Z"),
            deposit(2,"2027-01-02T08:00:00Z"),
            deposit(3,"2027-01-04T09:00:00Z"),
            deposit(4,"2027-01-04T10:00:00Z")
        )
        val a = SavingsAnalytics.from(c,date("2027-01-05"),utc)
        assertEquals(1,a.currentStreak)
        assertEquals(2,a.bestStreak)
        assertEquals(0,SavingsAnalytics.from(c,date("2027-01-06"),utc).currentStreak)
        assertEquals(2,SavingsAnalytics.from(c,date("2027-01-06"),utc).bestStreak)
    }

    @Test fun datesUseLocalTimezoneAcrossMidnightAndYearChange() {
        val c = challenge(
            deposit(1,"2026-12-31T17:30:00Z"), // 23:00 in India
            deposit(2,"2026-12-31T19:00:00Z")  // 00:30 on 1 Jan in India
        )
        val india=ZoneId.of("Asia/Kolkata")
        val a = SavingsAnalytics.from(c,date("2027-01-01"),india)
        assertEquals(2,a.currentStreak)
        assertEquals(1L,a.month(YearMonth.of(2026,12)).total)
        assertEquals(2L,a.month(YearMonth.of(2027,1)).total)
        assertEquals(1,SavingsAnalytics.from(c,date("2027-01-01"),utc).currentStreak)
    }

    @Test fun undoUpdatesDailyMonthlyAndHistoricalStreak() {
        val c = challenge(
            deposit(1,"2027-01-01T12:00:00Z"),
            deposit(2,"2027-01-02T12:00:00Z"),
            deposit(3,"2027-01-03T12:00:00Z")
        )
        val a=SavingsAnalytics.from(c.undo(2),date("2027-01-03"),utc)
        assertEquals(1,a.currentStreak)
        assertEquals(1,a.bestStreak)
        assertEquals(4L,a.month(YearMonth.of(2027,1)).total)
        assertFalse(a.daily.containsKey(date("2027-01-02")))
    }

    @Test fun emptyAndFutureRecordsDoNotCreateStreaks() {
        val c=challenge(deposit(1,"2027-01-02T00:00:00Z"))
        val a=SavingsAnalytics.from(c,date("2027-01-01"),utc)
        assertTrue(a.daily.isEmpty())
        assertEquals(0,a.currentStreak)
        assertEquals(0,a.bestStreak)
        val stats=a.month(YearMonth.of(2027,1))
        assertEquals(0L,stats.total)
        assertEquals(0L,stats.averagePerSavingDay)
        assertNull(stats.bestDay)
    }

    @Test fun calendarGridIsMondayFirstAndHandlesLeapYear() {
        val leap=calendarDays(YearMonth.of(2024,2))
        assertEquals(35,leap.size)
        assertEquals(listOf(null,null,null,date("2024-02-01")),leap.take(4))
        assertEquals(29,leap.filterNotNull().size)
        assertEquals(date("2024-02-29"),leap.filterNotNull().last())
        val sixRows=calendarDays(YearMonth.of(2026,8))
        assertEquals(42,sixRows.size)
        assertEquals(date("2026-08-01"),sixRows[5])
        assertEquals(31,sixRows.filterNotNull().size)
    }
}
