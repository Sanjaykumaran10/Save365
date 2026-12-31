package com.sanjay.save365

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

class WeeklyChallengeTest {
    private val day = LocalDate.of(2027, 1, 4)
    private val zone = ZoneId.of("UTC")
    private fun timestamp(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test fun weeklyRandomPoolHas52UniqueAmountsAndCorrectTotal() {
        var c = Challenge.weekly()
        assertEquals(ChallengeMode.WEEKLY, c.mode)
        assertEquals(13_780L, c.target)
        assertEquals(52, c.count)
        assertEquals(10L, c.amount(1))
        assertEquals(520L, c.amount(52))
        val random = Random(17)
        repeat(52) { index ->
            c = c.roll(day.plusWeeks(index.toLong()), random).strike(timestamp(day.plusWeeks(index.toLong())))
        }
        assertEquals((10L..520L step 10L).toSet(), c.deposits.map { c.amount(it.number) }.toSet())
        assertEquals(c.target, c.saved)
        assertEquals(0, c.remaining)
        assertEquals(c, c.roll(day))
    }

    @Test fun weeklyRerollAndUndoMatchDailyRules() {
        var c = Challenge.weekly().roll(day, Random(1))
        repeat(10) { c = c.roll(day, Random(it + 2)) }
        assertEquals(10, c.usedToday(day))
        assertEquals(c, c.roll(day))
        assertNotEquals(c.current, c.roll(day.plusDays(1), Random(2)).current)
        val number = c.current!!
        val saved = c.strike(timestamp(day))
        assertEquals(c.amount(number), saved.saved)
        assertEquals(0L, saved.undo(number).saved)
        assertEquals(number, saved.undo(number).current)
        assertEquals(10, saved.undo(number).usedToday(day))
    }

    @Test fun modesRememberIndependentCardsAndPendingRolls() {
        val a = Challenge(name = "Daily one", count = 365)
        val b = Challenge(name = "Daily two", count = 365).roll(day, Random(1)).strike(timestamp(day))
        val w1 = Challenge.weekly("Weekly one")
        val w2 = Challenge.weekly("Weekly two").roll(day, Random(2))
        val s = SavingsState().add(a).add(b).select(b.id).add(w1).add(w2).select(w2.id)
        assertEquals(listOf(a, b), s.openIn(ChallengeMode.DAILY))
        assertEquals(listOf(w1, w2), s.openIn(ChallengeMode.WEEKLY))
        assertEquals(w2, s.active)
        assertEquals(b, s.switchMode(ChallengeMode.DAILY).active)
        assertEquals(w2, s.switchMode(ChallengeMode.DAILY).switchMode(ChallengeMode.WEEKLY).active)
        assertEquals(b, s.close(w2.id, timestamp(day), 0L, "Finished").switchMode(ChallengeMode.DAILY).active)
        assertEquals(w1, s.delete(w2.id).active)
        assertNull(s.delete(w2.id).delete(w1.id).active)
        assertEquals(b, s.delete(w2.id).delete(w1.id).switchMode(ChallengeMode.DAILY).active)
    }

    @Test fun roundTripPreservesModeSelectionsAndWeeklyPendingAmount() {
        val d = Challenge(name="Daily",count=365).roll(day, Random(3))
        val w = Challenge.weekly().roll(day, Random(4))
        val before = SavingsState().add(d).add(w).select(w.id)
        val after = StateJson.decode(StateJson.encode(before))
        assertEquals(before, after)
        assertEquals(w, after.active)
        assertEquals(d, after.switchMode(ChallengeMode.DAILY).active)
    }

    @Test fun legacyCustom52By10RemainsDailyAndKeepsRecords() {
        val raw = """{"selected":"legacy","challenges":[{"id":"legacy","name":"Old custom","count":52,"multiplier":10,"current":3,"rollDay":"","rerolls":0,"deposits":[{"number":2,"timestamp":100}]}]}"""
        val s = StateJson.decode(raw)
        assertEquals(ChallengeMode.DAILY, s.mode)
        assertEquals(ChallengeMode.DAILY, s.active!!.mode)
        assertEquals(20L, s.active!!.saved)
        assertEquals(3, s.active!!.current)
        assertNull(s.switchMode(ChallengeMode.WEEKLY).active)
    }

    @Test fun weeklyStreakCountsCalendarWeeksNotMultipleDeposits() {
        val c = Challenge.weekly().copy(deposits = listOf(
            Deposit(1, timestamp(day)),
            Deposit(2, timestamp(day.plusDays(6))),
            Deposit(3, timestamp(day.plusWeeks(1))),
            Deposit(4, timestamp(day.plusWeeks(2)))
        ))
        val thisWeek = day.plusWeeks(2).plusDays(3)
        val stats = SavingsAnalytics.from(c, thisWeek, zone)
        assertEquals(SavingsStreak(3,3,true), stats.weeklyStreak(thisWeek))
        assertEquals(SavingsStreak(3,3,false), stats.weeklyStreak(day.plusWeeks(3)))
        assertEquals(SavingsStreak(0,3,false), stats.weeklyStreak(day.plusWeeks(4)))
    }

    @Test fun combinedDashboardIncludesBothModes() {
        val d=Challenge(name="Day", count=365, deposits=listOf(Deposit(100,timestamp(day))))
        val w=Challenge.weekly().copy(deposits=listOf(Deposit(52,timestamp(day))))
        val stats=OverallSavings.from(listOf(d,w),day,zone)
        assertEquals(80_575L,stats.target)
        assertEquals(620L,stats.saved)
        assertEquals(setOf(ChallengeMode.DAILY, ChallengeMode.WEEKLY),stats.open.map { it.mode }.toSet())
    }
}
