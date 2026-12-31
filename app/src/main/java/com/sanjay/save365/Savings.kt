package com.sanjay.save365

import java.time.LocalDate
import java.util.UUID
import kotlin.random.Random

enum class ChallengeMode(val label: String) {
    DAILY("Daily"), WEEKLY("Weekly")
}

data class Deposit(val number: Int, val timestamp: Long)
data class Challenge(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val count: Int,
    val multiplier: Int = 1,
    val deposits: List<Deposit> = emptyList(),
    val current: Int? = null,
    val rollDay: String = "",
    val rerolls: Int = 0,
    val celebratedMilestones: Set<Milestone> = emptySet(),
    val closedAt: Long? = null,
    val withdrawnAtClose: Long = 0,
    val closedReason: String? = null,
    val mode: ChallengeMode = ChallengeMode.DAILY,
    val goalAmount: Long? = null,
    val goalDeadline: LocalDate? = null
) {
    init {
        require(name.isNotBlank() && name.length <= 60)
        require(count in 1..3650 && multiplier in 1..10000)
        require(mode != ChallengeMode.WEEKLY || (count == 52 && multiplier == 10))
        require((goalAmount == null) == (goalDeadline == null))
        require(goalAmount == null || (mode == ChallengeMode.DAILY && multiplier == 1 &&
            validGoal(goalAmount, count)))
        require(goalDeadline == null || goalDeadline.year in 1970..9999)
        require(deposits.map { it.number }.distinct().size == deposits.size)
        require(deposits.all { it.number in 1..count })
        require(current == null || (current in 1..count && deposits.none { it.number == current }))
        require(rerolls in 0..10)
        require(withdrawnAtClose in 0L..saved)
        require(if (closedAt == null) withdrawnAtClose == 0L && closedReason == null else closedAt >= 0 && current == null)
        require(closedReason == null || (closedReason.isNotBlank() && closedReason.length <= 120))
    }
    companion object {
        const val MAX_GOAL = 1_000_000_000L
        fun minimumGoal(count: Int): Long = count.toLong() * (count + 1) / 2
        fun validGoal(amount: Long, count: Int): Boolean =
            count in 1..3650 && amount in minimumGoal(count)..MAX_GOAL
        fun goal(name: String, amount: Long, days: Int, start: LocalDate): Challenge {
            require(validGoal(amount, days))
            return Challenge(name = name, count = days, goalAmount = amount,
                goalDeadline = start.plusDays(days.toLong() - 1))
        }
        fun weekly(name: String = "52-week savings") =
            Challenge(name = name, count = 52, multiplier = 10, mode = ChallengeMode.WEEKLY)
    }
    val target: Long get() = goalAmount ?: (minimumGoal(count) * multiplier)
    val saved: Long get() = deposits.sumOf { amount(it.number) }
    val remaining: Int get() = count - deposits.size
    val isClosed: Boolean get() = closedAt != null
    val retainedAtClose: Long get() = if (isClosed) saved - withdrawnAtClose else 0L
    fun close(at: Long, withdrawn: Long, reason: String): Challenge {
        if (isClosed) return this
        require(reason.isNotBlank() && reason.trim().length <= 120)
        return copy(current = null, closedAt = at, withdrawnAtClose = withdrawn, closedReason = reason.trim())
    }
    fun usedToday(day: LocalDate): Int = if (rollDay == day.toString()) rerolls else 0
    // Goal amounts are distinct positive amounts; distribute the excess evenly
    // over the triangular minimum, with remainder assigned to the largest slots.
    fun amount(number: Int): Long {
        require(number in 1..count)
        val goal = goalAmount ?: return number.toLong() * multiplier
        val extra = goal - minimumGoal(count)
        val remainder = (extra % count).toInt()
        return number.toLong() + extra / count + if (number > count - remainder) 1L else 0L
    }
    fun choose(number: Int): Challenge {
        if (isClosed || number !in 1..count || deposits.any { it.number == number }) return this
        return copy(current = number)
    }
    fun rename(name: String): Challenge = if (isClosed) this else copy(name = name.trim())
    fun roll(day: LocalDate, random: Random = Random.Default): Challenge {
        val used = usedToday(day)
        if (isClosed || remaining == 0 || (current != null && used >= 10)) return this
        val struck = deposits.mapTo(hashSetOf()) { it.number }
        val pool = (1..count).filter { it !in struck && it != current }
        if (pool.isEmpty()) return this
        return copy(current = pool.random(random), rollDay = day.toString(),
            rerolls = used + if (current != null) 1 else 0)
    }
    fun strike(at: Long): Challenge {
        if (isClosed) return this
        val number = current ?: return this
        return copy(deposits = deposits + Deposit(number, at), current = null)
    }
    fun undo(number: Int): Challenge {
        if (isClosed || deposits.none { it.number == number }) return this
        return copy(deposits = deposits.filterNot { it.number == number },
            current = current ?: number)
    }
}
// Keep each deck's selected challenge independent; the existing selected field is
// the daily selection so pre-weekly encrypted backups decode unchanged.
data class SavingsState(
    val challenges: List<Challenge> = emptyList(),
    val selected: String? = null,
    val mode: ChallengeMode = ChallengeMode.DAILY,
    val weeklySelected: String? = null
) {
    val openChallenges: List<Challenge> get() = challenges.filterNot { it.isClosed }
    val closedChallenges: List<Challenge> get() = challenges.filter { it.isClosed }
    fun openIn(mode: ChallengeMode): List<Challenge> = openChallenges.filter { it.mode == mode }
    fun closedIn(mode: ChallengeMode): List<Challenge> = closedChallenges.filter { it.mode == mode }
    private fun selection(mode: ChallengeMode) = if (mode == ChallengeMode.WEEKLY) weeklySelected else selected
    fun activeIn(mode: ChallengeMode): Challenge? = openIn(mode).let { open ->
        open.firstOrNull { it.id == selection(mode) } ?: open.firstOrNull()
    }
    val active: Challenge? get() = activeIn(mode)
    fun switchMode(mode: ChallengeMode): SavingsState = copy(mode = mode)
    private fun withSelection(mode: ChallengeMode, id: String?) =
        if (mode == ChallengeMode.WEEKLY) copy(weeklySelected = id) else copy(selected = id)
    fun select(id: String): SavingsState {
        val challenge = openChallenges.firstOrNull { it.id == id } ?: return this
        return withSelection(challenge.mode, id).switchMode(challenge.mode)
    }
    fun update(challenge: Challenge) = copy(challenges = challenges.map {
        if (it.id == challenge.id && !it.isClosed && it.mode == challenge.mode) challenge else it
    })
    // Archive without changing the other deck's selected challenge or records.
    fun close(id: String, at: Long, withdrawn: Long, reason: String): SavingsState {
        val challenge = openChallenges.firstOrNull { it.id == id } ?: return this
        val open = openIn(challenge.mode)
        val index = open.indexOfFirst { it.id == id }
        val remaining = open.filterNot { it.id == id }
        val next = if (activeIn(challenge.mode)?.id == id) remaining.getOrNull(index) ?: remaining.lastOrNull()
            else activeIn(challenge.mode)
        return update(challenge.close(at, withdrawn, reason)).withSelection(challenge.mode, next?.id)
    }
    // Append behind the selected card in that deck, without switching decks.
    fun add(challenge: Challenge) = copy(challenges = challenges + challenge)
        .withSelection(challenge.mode, activeIn(challenge.mode)?.id ?: challenge.id)

    fun delete(id: String): SavingsState {
        val challenge = challenges.firstOrNull { it.id == id } ?: return this
        val open = openIn(challenge.mode)
        val index = open.indexOfFirst { it.id == id }
        val remaining = challenges.filterNot { it.id == id }
        val remainingOpen = open.filterNot { it.id == id }
        val next = if (activeIn(challenge.mode)?.id == id) remainingOpen.getOrNull(index) ?: remainingOpen.lastOrNull()
            else activeIn(challenge.mode)
        return copy(challenges = remaining).withSelection(challenge.mode, next?.id)
    }
}

