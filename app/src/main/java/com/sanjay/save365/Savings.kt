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
    val celebratedMilestones: Set<Milestone> = emptySet()
) {
    init {
        require(name.isNotBlank() && name.length <= 60)
        require(count in 1..3650 && multiplier in 1..10000)
        require(deposits.map { it.number }.distinct().size == deposits.size)
        require(deposits.all { it.number in 1..count })
        require(current == null || (current in 1..count && deposits.none { it.number == current }))
        require(rerolls in 0..10)
    }
    val target: Long get() = count.toLong() * (count + 1) / 2 * multiplier
    val saved: Long get() = deposits.sumOf { it.number.toLong() * multiplier }
    val remaining: Int get() = count - deposits.size
    fun usedToday(day: LocalDate): Int = if (rollDay == day.toString()) rerolls else 0
    fun amount(number: Int): Long = number.toLong() * multiplier
    fun roll(day: LocalDate, random: Random = Random.Default): Challenge {
        val used = usedToday(day)
        if (remaining == 0 || (current != null && used >= 10)) return this
        val struck = deposits.mapTo(hashSetOf()) { it.number }
        val pool = (1..count).filter { it !in struck && it != current }
        if (pool.isEmpty()) return this
        return copy(current = pool.random(random), rollDay = day.toString(),
            rerolls = used + if (current != null) 1 else 0)
    }
    fun strike(at: Long): Challenge {
        val number = current ?: return this
        return copy(deposits = deposits + Deposit(number, at), current = null)
    }
    fun undo(number: Int): Challenge {
        if (deposits.none { it.number == number }) return this
        return copy(deposits = deposits.filterNot { it.number == number },
            current = current ?: number)
    }
}
data class SavingsState(val challenges: List<Challenge> = emptyList(), val selected: String? = null) {
    val active: Challenge? get() = challenges.firstOrNull { it.id == selected } ?: challenges.firstOrNull()
    fun update(challenge: Challenge) = copy(challenges = challenges.map { if (it.id == challenge.id) challenge else it })
    // New challenges sit behind the current one. Adding a card never changes the
    // selected challenge or the deposit associated with the front of the deck.
    fun add(challenge: Challenge) = copy(challenges = challenges + challenge, selected = active?.id ?: challenge.id)
    // Keep the other cards and their records intact. If the front card is removed,
    // show its next neighbour, or the previous card if it was the last one.
    fun delete(id: String): SavingsState {
        val index = challenges.indexOfFirst { it.id == id }
        if (index < 0) return this
        val remaining = challenges.filterNot { it.id == id }
        val next = if (active?.id == id) remaining.getOrNull(index) ?: remaining.lastOrNull() else active
        return copy(challenges = remaining, selected = next?.id)
    }
}
