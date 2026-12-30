package com.sanjay.save365

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DashboardMilestoneTest {
    private val today=LocalDate.parse("2027-01-03")
    private val zone=ZoneId.of("Asia/Kolkata")
    private fun deposit(number:Int, date:String)=Deposit(number,Instant.parse("${date}T09:00:00Z").toEpochMilli())

    @Test fun overallCombinesGoalsMonthlyTotalsAndDistinctDates() {
        val a=Challenge(name="A",count=3,multiplier=10,deposits=listOf(
            deposit(1,"2026-12-31"),deposit(2,"2027-01-01"),deposit(3,"2027-01-02")))
        val b=Challenge(name="B",count=5,multiplier=2,deposits=listOf(deposit(4,"2027-01-02")))
        val overall=OverallSavings.from(listOf(a,b),today,zone)
        assertEquals(68L,overall.saved)
        assertEquals(90L,overall.target)
        assertEquals(22L,overall.remaining)
        assertEquals(4,overall.deposits)
        assertEquals(1,overall.completed)
        assertEquals(58L,overall.month.total)
        assertEquals(2,overall.month.savingDays)
        assertEquals(3,overall.analytics.currentStreak)
        assertEquals(DailySavings(38,2),overall.analytics.daily[LocalDate.parse("2027-01-02")])
        assertEquals(0,OverallSavings.from(emptyList(),today,zone).completed)
        assertEquals(0f,OverallSavings.from(emptyList(),today,zone).progress,0f)
        val deleted=OverallSavings.from(listOf(b),today,zone)
        assertEquals(8L,deleted.saved)
        assertEquals(0,deleted.completed)
    }

    @Test fun crossingSeveralMilestonesShowsOneCelebrationAndPersistsAwards() {
        val c=Challenge(name="One",count=1,current=1)
        val result=c.strikeWithMilestones(100L)
        assertEquals(Milestone.entries.toList(),result.newMilestones)
        assertEquals(Milestone.entries.toSet(),result.challenge.celebratedMilestones)
        assertTrue(result.challenge.strikeWithMilestones(101L).newMilestones.isEmpty())
        val undone=result.challenge.undo(1)
        assertTrue(undone.reachedMilestones().isEmpty())
        assertTrue(undone.strikeWithMilestones(102L).newMilestones.isEmpty())
        assertEquals(result.challenge.saved,undone.strikeWithMilestones(102L).challenge.saved)
    }

    @Test fun oldDepositsDoNotReplayAchievedMilestones() {
        // 5/10 already saved with older app. New deposit crosses 75%, not first/25/50 again.
        val c=Challenge(name="Legacy",count=4,deposits=listOf(Deposit(1,10L),Deposit(4,20L)),current=3)
        val result=c.strikeWithMilestones(30L)
        assertEquals(listOf(Milestone.THREE_QUARTERS),result.newMilestones)
        assertTrue(result.challenge.celebratedMilestones.containsAll(listOf(Milestone.FIRST,Milestone.QUARTER,Milestone.HALF,Milestone.THREE_QUARTERS)))
    }

    @Test fun thresholdsUseRupeesRatherThanDepositCount() {
        val c=Challenge(name="Test",count=4,current=4)
        val first=c.strikeWithMilestones(1L)
        assertEquals(listOf(Milestone.FIRST,Milestone.QUARTER),first.newMilestones)
        val second=first.challenge.copy(current=1).strikeWithMilestones(2L)
        assertEquals(listOf(Milestone.HALF),second.newMilestones)
        assertEquals(5L,second.challenge.saved)
    }

    @Test fun milestoneMetadataRoundTripsAndLegacyBackupsStillDecode() {
        val old = """{"selected":"legacy","challenges":[{"id":"legacy","name":"Old","count":3,"multiplier":1,"current":2,"rollDay":"","rerolls":0,"deposits":[{"number":1,"timestamp":100}]}]}"""
        val state=StateJson.decode(old)
        assertEquals(emptySet<Milestone>(),state.active!!.celebratedMilestones)
        val next=state.update(state.active!!.strikeWithMilestones(200L).challenge)
        assertEquals(next,StateJson.decode(StateJson.encode(next)))
        assertEquals(state,StateJson.decode(StateJson.encode(state)))
    }
}
