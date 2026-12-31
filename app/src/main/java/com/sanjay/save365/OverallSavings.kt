package com.sanjay.save365

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class ChallengeSummary(
    val id: String, val name: String, val saved: Long, val target: Long,
    val deposits: Int, val count: Int, val closedAt: Long? = null, val withdrawn: Long = 0,
    val mode: ChallengeMode = ChallengeMode.DAILY
) {
    val completed: Boolean get() = deposits == count
    val isClosed: Boolean get() = closedAt != null
    val retained: Long get() = saved - withdrawn
    val progress: Float get() = if (target == 0L) 0f else (saved.toDouble() / target).toFloat().coerceIn(0f, 1f)
}

data class OverallSavings(
    val challenges: List<ChallengeSummary>, val analytics: SavingsAnalytics, val month: MonthlySavings
) {
    val open = challenges.filterNot { it.isClosed }
    val closed = challenges.filter { it.isClosed }
    val saved: Long = open.sumOf { it.saved }
    val target: Long = open.sumOf { it.target }
    val deposits: Int = challenges.sumOf { it.deposits }
    val completed: Int = open.count { it.completed }
    val archivedSaved: Long = closed.sumOf { it.saved }
    val archivedWithdrawn: Long = closed.sumOf { it.withdrawn }
    val archivedRetained: Long = closed.sumOf { it.retained }
    val remaining: Long get() = target - saved
    val progress: Float get() = if (target == 0L) 0f else (saved.toDouble() / target).toFloat().coerceIn(0f, 1f)

    companion object {
        fun from(challenges: List<Challenge>, today: LocalDate, zone: ZoneId): OverallSavings {
            val analytics = SavingsAnalytics.from(challenges, today, zone)
            return OverallSavings(challenges.map {
                ChallengeSummary(it.id, it.name, it.saved, it.target, it.deposits.size, it.count, it.closedAt, it.withdrawnAtClose, it.mode)
            }, analytics, analytics.month(YearMonth.from(today)))
        }
    }
}

