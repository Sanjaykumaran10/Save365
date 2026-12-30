package com.sanjay.save365

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class ChallengeSummary(
    val id: String, val name: String, val saved: Long, val target: Long,
    val deposits: Int, val count: Int
) {
    val completed: Boolean get() = deposits == count
    val progress: Float get() = if (target == 0L) 0f else (saved.toDouble() / target).toFloat().coerceIn(0f, 1f)
}

data class OverallSavings(
    val challenges: List<ChallengeSummary>, val analytics: SavingsAnalytics, val month: MonthlySavings
) {
    val saved: Long = challenges.sumOf { it.saved }
    val target: Long = challenges.sumOf { it.target }
    val deposits: Int = challenges.sumOf { it.deposits }
    val completed: Int = challenges.count { it.completed }
    val remaining: Long get() = target - saved
    val progress: Float get() = if (target == 0L) 0f else (saved.toDouble() / target).toFloat().coerceIn(0f, 1f)

    companion object {
        fun from(challenges: List<Challenge>, today: LocalDate, zone: ZoneId): OverallSavings {
            val analytics = SavingsAnalytics.from(challenges, today, zone)
            return OverallSavings(challenges.map {
                ChallengeSummary(it.id, it.name, it.saved, it.target, it.deposits.size, it.count)
            }, analytics, analytics.month(YearMonth.from(today)))
        }
    }
}
