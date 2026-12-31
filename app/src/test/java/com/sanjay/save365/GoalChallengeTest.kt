package com.sanjay.save365

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlin.random.Random

class GoalChallengeTest {
    private val today = LocalDate.of(2027, 1, 1)
    @Test fun targetIsExactAndAmountsAreUnique() {
        for ((target, days) in listOf(25000L to 30, 465L to 30, 466L to 30, 100L to 1, 1000000000L to 3650)) {
            val c = Challenge.goal("Laptop", target, days, today)
            val amounts = (1..days).map(c::amount)
            assertEquals(target, amounts.sum())
            assertEquals(days, amounts.distinct().size)
            assertTrue(amounts.all { it > 0L })
            assertEquals(today.plusDays(days.toLong() - 1), c.goalDeadline)
        }
        assertFalse(Challenge.validGoal(464L, 30))
        assertFalse(Challenge.validGoal(0L, 1))
        assertFalse(Challenge.validGoal(1L, 0))
        assertFalse(Challenge.validGoal(1_000_000_001L, 1))
    }

    @Test fun manualSelectionDoesNotChangeRerollsOrMarkSaved() {
        var c = Challenge.goal("Goal", 1000L, 7, today).roll(today, Random(7))
        repeat(10) { c = c.roll(today, Random(it)) }
        val selected = c.choose(4)
        assertEquals(4, selected.current)
        assertEquals(10, selected.usedToday(today))
        assertEquals(0L, selected.saved)
        assertEquals(selected, selected.roll(today))
        val struck = selected.strike(10L)
        assertEquals(struck.amount(4), struck.saved)
        assertEquals(struck, struck.choose(4))
        assertEquals(struck, struck.choose(0))
        assertEquals(struck, struck.choose(8))
        assertEquals(0L, struck.undo(4).saved)
        val weekly = Challenge.weekly().choose(52).strike(20L)
        assertEquals(520L, weekly.saved)
    }

    @Test fun goalSurvivesEncryptedBackupAndDailyWeeklySelection() {
        val goal = Challenge.goal("Laptop", 25001L, 30, today).choose(17).strike(10L).choose(2)
        val daily = Challenge(name="Existing",count=365).choose(10).strike(20L)
        val weekly = Challenge.weekly().choose(4).strike(30L)
        val state = SavingsState().add(goal).add(daily).add(weekly).select(goal.id)
        val pass = "test password".toCharArray()
        val payload = StateJson.encode(state).toByteArray()
        val restored = StateJson.decode(String(PortableBackup.decrypt(PortableBackup.encrypt(payload,pass),pass)))
        assertEquals(state, restored)
        assertEquals(goal.saved, restored.active!!.saved)
        assertEquals(weekly, restored.switchMode(ChallengeMode.WEEKLY).active)
        assertTrue(StateJson.csv(restored).contains("goal_amount_rupees,goal_deadline"))
        assertTrue(StateJson.csv(restored).contains(",25001,2027-01-30"))
    }

    @Test fun renamingDoesNotChangeDepositsAndArchivedCardsStayImmutable() {
        val c = Challenge.goal("Original", 5000L, 30, today).choose(10).strike(10L).choose(12)
        val renamed = c.rename("  Laptop  ")
        assertEquals(c.copy(name="Laptop"), renamed)
        val archived = renamed.close(20L,0L,"Done")
        assertEquals(archived,archived.rename("Changed"))
        assertEquals(archived,archived.choose(2))
    }

    @Test fun allGoalDepositsCanBeStruckAndAnalyticsUseActualAmounts() {
        var c = Challenge.goal("Goal", 1001L, 10, today)
        val timestamp = today.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        for (i in 1..10) c = c.choose(i).strikeWithMilestones(timestamp).challenge
        assertEquals(1001L,c.saved)
        assertEquals(0,c.remaining)
        assertTrue(Milestone.COMPLETE in c.celebratedMilestones)
        assertEquals(1001L,SavingsAnalytics.from(c,today,ZoneId.of("UTC")).daily[today]!!.total)
        assertEquals(1001L,OverallSavings.from(listOf(c),today,ZoneId.of("UTC")).saved)
    }
}

class ReminderTimingTest {
    private val zone=ZoneId.of("Asia/Kolkata")
    private val friday=ZonedDateTime.of(2027,1,1,10,0,0,0,zone)
    @Test fun dailyReminderMovesToTomorrowIfAlreadyPassed() {
        assertEquals(friday.withHour(20),nextReminder(friday,LocalTime.of(20,0)))
        assertEquals(friday.plusDays(1).withHour(10),nextReminder(friday,LocalTime.of(10,0)))
    }
    @Test fun weeklyReminderUsesSelectedWeekdayAndTime() {
        assertEquals(friday.plusDays(2).withHour(20),nextReminder(friday,LocalTime.of(20,0),DayOfWeek.SUNDAY))
        assertEquals(friday.plusWeeks(1).withHour(9),nextReminder(friday,LocalTime.of(9,0),DayOfWeek.FRIDAY))
        assertEquals(friday.withHour(20),nextReminder(friday,LocalTime.of(20,0),DayOfWeek.FRIDAY))
    }
}
