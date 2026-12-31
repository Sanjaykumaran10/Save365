package com.sanjay.save365

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class DailySavings(val total: Long = 0, val deposits: Int = 0)
data class SavingsStreak(val current: Int, val best: Int, val savedThisPeriod: Boolean)

private fun LocalDate.weekStart(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

data class MonthlySavings(
    val month: YearMonth,
    val total: Long,
    val deposits: Int,
    val savingDays: Int,
    val bestDay: LocalDate?,
    val bestDayTotal: Long
) {
    val averagePerSavingDay: Long
        get() = if (savingDays == 0) 0 else (total + savingDays / 2) / savingDays
}

data class SavingsAnalytics(
    val daily: Map<LocalDate, DailySavings>,
    val currentStreak: Int,
    val bestStreak: Int
) {
    // Calendar weeks begin Monday; multiple deposits in the same week count once.
    // A streak through last week remains active until the current week ends.
    fun weeklyStreak(today: LocalDate): SavingsStreak {
        val weeks = daily.keys.filterNot { it.isAfter(today) }.map { it.weekStart() }.distinct().sorted()
        val currentWeek = today.weekStart()
        var run = 0
        var best = 0
        var last: LocalDate? = null
        for (week in weeks) {
            run = if (last?.plusWeeks(1) == week) run + 1 else 1
            best = maxOf(best, run)
            last = week
        }
        val current = if (last == currentWeek || last == currentWeek.minusWeeks(1)) run else 0
        return SavingsStreak(current, best, currentWeek in weeks)
    }

    fun streak(mode: ChallengeMode, today: LocalDate): SavingsStreak =
        if (mode == ChallengeMode.WEEKLY) weeklyStreak(today)
        else SavingsStreak(currentStreak, bestStreak, daily.containsKey(today))

    fun month(month: YearMonth): MonthlySavings {
        val entries = (1..month.lengthOfMonth()).mapNotNull { number ->
            val date = month.atDay(number)
            daily[date]?.let { date to it }
        }
        val best = entries.maxByOrNull { it.second.total }
        return MonthlySavings(
            month, entries.sumOf { it.second.total }, entries.sumOf { it.second.deposits },
            entries.size, best?.first, best?.second?.total ?: 0L
        )
    }

    fun recentMonths(end: YearMonth, count: Int = 6): List<MonthlySavings> {
        require(count in 1..120)
        return (count - 1 downTo 0).map { month(end.minusMonths(it.toLong())) }
    }

    companion object {
        // A calendar day follows the phone's current local timezone. Several
        // deposits on one day count once towards a streak.
        fun from(challenge: Challenge, today: LocalDate, zone: ZoneId): SavingsAnalytics {
            return from(listOf(challenge), today, zone)
        }
        fun from(challenges: List<Challenge>, today: LocalDate, zone: ZoneId): SavingsAnalytics {
            val days = sortedMapOf<LocalDate, DailySavings>()
            challenges.forEach { challenge -> challenge.deposits.forEach { deposit ->
                val date = Instant.ofEpochMilli(deposit.timestamp).atZone(zone).toLocalDate()
                if (!date.isAfter(today)) {
                    val prior = days[date] ?: DailySavings()
                    days[date] = DailySavings(prior.total + challenge.amount(deposit.number), prior.deposits + 1)
                }
            } }
            var run = 0
            var best = 0
            var last: LocalDate? = null
            for (date in days.keys) {
                run = if (last?.let { ChronoUnit.DAYS.between(it, date) == 1L } == true) run + 1 else 1
                best = maxOf(best, run)
                last = date
            }
            // Yesterday's streak is still alive until the end of today.
            val current = if (last?.let { ChronoUnit.DAYS.between(it, today) in 0L..1L } == true) run else 0
            return SavingsAnalytics(days.toMap(), current, best)
        }
    }
}

// A Monday-first grid, padded to complete weeks (four to six rows).
fun calendarDays(month: YearMonth): List<LocalDate?> {
    val leading = month.atDay(1).dayOfWeek.value - 1
    val cells = ((leading + month.lengthOfMonth() + 6) / 7) * 7
    return List(cells) { index ->
        val day = index - leading + 1
        if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
    }
}

