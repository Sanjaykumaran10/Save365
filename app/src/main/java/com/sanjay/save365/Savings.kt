package com.sanjay.save365

import java.time.LocalDate
import java.util.UUID
import kotlin.random.Random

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
    val closedReason: String? = null
) {
    init {
        require(name.isNotBlank() && name.length <= 60)
        require(count in 1..3650 && multiplier in 1..10000)
        require(deposits.map { it.number }.distinct().size == deposits.size)
        require(deposits.all { it.number in 1..count })
        require(current == null || (current in 1..count && deposits.none { it.number == current }))
        require(rerolls in 0..10)
        require(withdrawnAtClose in 0L..saved)
        require(if (closedAt == null) withdrawnAtClose == 0L && closedReason == null else closedAt >= 0 && current == null)
        require(closedReason == null || (closedReason.isNotBlank() && closedReason.length <= 120))
    }
    val target: Long get() = count.toLong() * (count + 1) / 2 * multiplier
    val saved: Long get() = deposits.sumOf { it.number.toLong() * multiplier }
    val remaining: Int get() = count - deposits.size
    val isClosed: Boolean get() = closedAt != null
    val retainedAtClose: Long get() = if (isClosed) saved - withdrawnAtClose else 0L
    fun close(at: Long, withdrawn: Long, reason: String): Challenge {
        if (isClosed) return this
        require(reason.isNotBlank() && reason.trim().length <= 120)
        return copy(current = null, closedAt = at, withdrawnAtClose = withdrawn, closedReason = reason.trim())
    }
    fun usedToday(day: LocalDate): Int = if (rollDay == day.toString()) rerolls else 0
    fun amount(number: Int): Long = number.toLong() * multiplier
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
data class SavingsState(val challenges: List<Challenge> = emptyList(), val selected: String? = null) {
    val openChallenges: List<Challenge> get() = challenges.filterNot { it.isClosed }
    val closedChallenges: List<Challenge> get() = challenges.filter { it.isClosed }
    val active: Challenge? get() = openChallenges.let { open -> open.firstOrNull { it.id == selected } ?: open.firstOrNull() }
    fun update(challenge: Challenge) = copy(challenges = challenges.map {
        if (it.id == challenge.id && !it.isClosed) challenge else it
    })
    // Archive the card without deleting deposits. Only open cards are selectable.
    fun close(id: String, at: Long, withdrawn: Long, reason: String): SavingsState {
        val open = openChallenges
        val index = open.indexOfFirst { it.id == id }
        if (index < 0) return this
        val closing = open[index].close(at, withdrawn, reason)
        val remaining = open.filterNot { it.id == id }
        val next = if (active?.id == id) remaining.getOrNull(index) ?: remaining.lastOrNull() else active
        return update(closing).copy(selected = next?.id)
    }
    // New challenges sit behind the current one. Adding a card never changes the
    // selected challenge or the deposit associated with the front of the deck.
    fun add(challenge: Challenge) = copy(challenges = challenges + challenge, selected = active?.id ?: challenge.id)
    // Keep the other cards and their records intact. If the front card is removed,
    // show its next neighbour, or the previous card if it was the last one.
    fun delete(id: String): SavingsState {
        if (challenges.none { it.id == id }) return this
        val index = openChallenges.indexOfFirst { it.id == id }
        val remaining = challenges.filterNot { it.id == id }
        val open = remaining.filterNot { it.isClosed }
        val next = if (active?.id == id) open.getOrNull(index) ?: open.lastOrNull() else active
        return copy(challenges = remaining, selected = next?.id)
    }
}
