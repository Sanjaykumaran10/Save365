package com.sanjay.save365

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ChallengeClosureTest {
    private val day = LocalDate.parse("2027-01-01")
    private val at = 1798794000000L
    private val a = Challenge(name="Emergency",count=365,deposits=listOf(Deposit(100,at-1000)),current=49)
    private val b = Challenge(name="New",count=365)
    @Test fun closeArchivesAndFreezesRecords() {
        val closed = a.close(at,75,"Emergency expense")
        assertTrue(closed.isClosed)
        assertEquals(at,closed.closedAt)
        assertEquals(100L,closed.saved)
        assertEquals(75L,closed.withdrawnAtClose)
        assertEquals("Emergency expense",closed.closedReason)
        assertEquals(25L,closed.retainedAtClose)
        assertEquals(a.deposits,closed.deposits)
        assertNull(closed.current)
        assertEquals(closed,closed.roll(day))
        assertEquals(closed,closed.strike(at+1000))
        assertEquals(closed,closed.undo(100))
        assertEquals(closed,closed.close(at+1000,0,"Emergency expense"))
        assertTrue(closed.strikeWithMilestones(at).newMilestones.isEmpty())
    }
    @Test fun closeSwitchesToNextOpenAndNewStartsFresh() {
        val c=Challenge(name="Third",count=10)
        val state=SavingsState().add(b).add(a).add(c).copy(selected=a.id)
        val next=state.close(a.id,at,100,"Emergency expense")
        assertEquals(c,next.active)
        assertEquals(listOf(b,c),next.openChallenges)
        assertEquals(listOf(a.close(at,100,"Emergency expense")),next.closedChallenges)
        assertEquals(next,next.update(a))
        val previous=next.close(c.id,at,0,"Emergency expense")
        assertEquals(b,previous.active)
        val allClosed=previous.close(b.id,at,0,"Emergency expense")
        assertNull(allClosed.active)
        assertNull(allClosed.selected)
        val fresh=Challenge(name="Restart",count=365)
        assertEquals(fresh,allClosed.add(fresh).active)
        assertEquals(0L,allClosed.add(fresh).active!!.saved)
        assertEquals(3,allClosed.add(fresh).closedChallenges.size)
    }
    @Test fun closingInactiveAndDeletingArchivePreserveActive() {
        val s=SavingsState().add(b).add(a)
        val closed=s.close(a.id,at,0,"Emergency expense")
        assertEquals(b,closed.active)
        assertEquals(closed,closed.close(a.id,at+1,0,"Emergency expense"))
        assertEquals(SavingsState().add(b),closed.delete(a.id))
    }
    @Test fun withdrawalsAreValidated() {
        assertTrue(runCatching { a.close(at,101,"Emergency expense") }.isFailure)
        assertTrue(runCatching { a.close(at,0,"   ") }.isFailure)
        assertTrue(runCatching { a.close(at,0,"x".repeat(121)) }.isFailure)
        assertEquals("Emergency expense",a.close(at,0,"  Emergency expense  ").closedReason)
        assertTrue(runCatching { a.close(at,-1,"Emergency expense") }.isFailure)
        assertTrue(runCatching { a.close(-1,0,"Emergency expense") }.isFailure)
        assertEquals(100L,a.close(at,0,"Emergency expense").retainedAtClose)
        assertEquals(0L,a.close(at,100,"Emergency expense").retainedAtClose)
    }
    @Test fun backupRoundTripIncludingArchiveAndLegacy() {
        val closed=SavingsState().add(a).add(b).close(a.id,at,80,"Emergency expense")
        assertEquals(closed,StateJson.decode(StateJson.encode(closed)))
        val old="""{"selected":"old","challenges":[{"id":"old","name":"Old","count":3,"multiplier":1,"current":2,"rollDay":"","rerolls":0,"deposits":[{"number":1,"timestamp":100}]}]}"""
        val legacy=StateJson.decode(old)
        assertFalse(legacy.active!!.isClosed)
        assertEquals(0L,legacy.active!!.withdrawnAtClose)
        assertNull(legacy.active!!.closedReason)
    }
    @Test fun activeDashboardExcludesClosedButHistoryKeepsDeposits() {
        val current=b.copy(deposits=listOf(Deposit(50,at)))
        val closed=a.close(at,75,"Emergency expense")
        val overview=OverallSavings.from(listOf(current,closed),day.plusDays(2),ZoneId.of("UTC"))
        assertEquals(50L,overview.saved)
        assertEquals(66795L,overview.target)
        assertEquals(66745L,overview.remaining)
        assertEquals(100L,overview.archivedSaved)
        assertEquals(75L,overview.archivedWithdrawn)
        assertEquals(25L,overview.archivedRetained)
        assertEquals(2,overview.deposits)
        assertEquals(150L,overview.analytics.daily.values.sumOf{it.total})
        val allClosed=OverallSavings.from(listOf(closed),day.plusDays(2),ZoneId.of("UTC"))
        assertEquals(0L,allClosed.saved)
        assertEquals(0L,allClosed.target)
        assertEquals(0L,allClosed.remaining)
        assertEquals(0f,allClosed.progress,0f)
    }
}
