package com.sanjay.save365

enum class Milestone(val label: String, val description: String, val percent: Int) {
    FIRST("First deposit", "You started saving.", 0),
    QUARTER("25% saved", "A quarter of the goal is yours.", 25),
    HALF("50% saved", "Halfway to your goal!", 50),
    THREE_QUARTERS("75% saved", "The finish line is getting closer.", 75),
    COMPLETE("Challenge complete", "You reached your full savings goal.", 100)
}

fun Challenge.reachedMilestones(): Set<Milestone> {
    val savedAmount=saved
    val targetAmount=target
    return Milestone.entries.filterTo(linkedSetOf()) {
        if (it == Milestone.FIRST) deposits.isNotEmpty()
        else savedAmount * 100 >= targetAmount * it.percent
    }
}

data class StrikeResult(val challenge: Challenge, val newMilestones: List<Milestone>)
data class MilestoneCelebration(val challengeName: String, val saved: Long, val milestones: List<Milestone>)

// Awards are recorded atomically with the deposit. Neither reloads, undo/restrike,
// nor the first app upgrade can replay awards that were already celebrated.
fun Challenge.strikeWithMilestones(timestamp: Long): StrikeResult {
    val next = strike(timestamp)
    if (next == this) return StrikeResult(this, emptyList())
    val reached = next.reachedMilestones()
    val newlyReached = reached - reachedMilestones() - celebratedMilestones
    return StrikeResult(next.copy(celebratedMilestones = celebratedMilestones + reached),
        Milestone.entries.filter { it in newlyReached })
}
