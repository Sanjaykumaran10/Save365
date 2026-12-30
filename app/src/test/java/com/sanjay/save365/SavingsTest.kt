package com.sanjay.save365
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class SavingsTest {
    private val day = LocalDate.of(2027,1,1)
    @Test fun all365AreUniqueAndTotalCorrect() {
        var c = Challenge(name="Year",count=365)
        val r = Random(42)
        repeat(365) { c = c.roll(day,r).strike(it.toLong()) }
        assertEquals(365,c.deposits.map { it.number }.toSet().size)
        assertEquals(66795L,c.saved)
        assertEquals(66795L,c.target)
        assertEquals(0,c.remaining)
        assertEquals(c,c.roll(day))
    }
    @Test fun tenRerollsThenBlockedAndResetsAtMidnight() {
        var c = Challenge(name="Year",count=365).roll(day)
        repeat(10) {
            val prior = c.current; c = c.roll(day); assertNotEquals(prior,c.current)
        }
        assertEquals(10,c.rerolls)
        assertEquals(c,c.roll(day))
        val tomorrow = c.roll(day.plusDays(1))
        assertNotEquals(c.current,tomorrow.current)
        assertEquals(1,tomorrow.rerolls)
    }
    @Test fun strikeAndUndoDoNotResetRerollCounter() {
        val c = Challenge(name="Year",count=365).roll(day).roll(day)
        val number = c.current!!
        val struck = c.strike(100)
        assertNull(struck.current)
        assertEquals(number.toLong(),struck.saved)
        assertEquals(1,struck.rerolls)
        val undone = struck.undo(number)
        assertEquals(0L,undone.saved)
        assertEquals(number,undone.current)
        assertEquals(1,undone.rerolls)
        assertEquals(undone,undone.undo(number))
    }
    @Test fun customChallengeAndSeparateState() {
        val a = Challenge(name="Week",count=7,multiplier=5)
        val b = Challenge(name="Year",count=365)
        val s = SavingsState().add(a).add(b).update(a.roll(day).strike(10))
        assertEquals(140L,a.target)
        assertEquals(a.id,s.active?.id)
        assertEquals(1,s.challenges.first().deposits.size)
        assertEquals(0,s.challenges.last().deposits.size)
    }
    @Test fun newChallengesDoNotReplaceFrontCard() {
        val first = Challenge(name="First",count=365).roll(day,Random(7))
        val second = Challenge(name="Second",count=100)
        val third = Challenge(name="Third",count=30)
        val deck = SavingsState().add(first).add(second).add(third)
        assertEquals(listOf(first.id,second.id,third.id),deck.challenges.map{it.id})
        assertEquals(first,deck.active)
        val selectedSecond = deck.copy(selected=second.id)
        val fourth=Challenge(name="Fourth",count=52)
        assertEquals(second,selectedSecond.add(fourth).active)
        assertEquals(fourth,selectedSecond.add(fourth).challenges.last())
    }
    @Test fun deletingInactiveCardPreservesActiveAndOtherRecords() {
        val a=Challenge(name="A",count=10).roll(day,Random(2)).strike(10)
        val b=Challenge(name="B",count=10)
        val c=Challenge(name="C",count=10).roll(day,Random(3))
        val deck=SavingsState().add(a).add(b).add(c)
        val next=deck.delete(b.id)
        assertEquals(listOf(a,c),next.challenges)
        assertEquals(a,next.active)
        assertEquals(next,next.delete("missing"))
    }
    @Test fun deletingActiveCardChoosesNextThenPrevious() {
        val a=Challenge(name="A",count=10)
        val b=Challenge(name="B",count=10).roll(day,Random(4)).strike(10)
        val c=Challenge(name="C",count=10)
        val deck=SavingsState().add(a).add(b).add(c).copy(selected=b.id)
        val next=deck.delete(b.id)
        assertEquals(listOf(a,c),next.challenges)
        assertEquals(c,next.active)
        val previous=next.delete(c.id)
        assertEquals(a,previous.active)
        val empty=previous.delete(a.id)
        assertTrue(empty.challenges.isEmpty())
        assertNull(empty.active)
        assertNull(empty.selected)
        assertEquals(c,empty.add(c).active)
    }
    @Test fun lastNumberCannotWasteRerolls() {
        val c = Challenge(name="One",count=1).roll(day)
        assertEquals(1,c.current)
        assertEquals(c,c.roll(day))
        assertEquals(1L,c.strike(10).saved)
    }
    @Test fun struckAmountsStayExcluded() {
        val c = Challenge(name="Two",count=2).roll(day).strike(10)
        assertNotEquals(c.deposits.first().number,c.roll(day).current)
        assertEquals(c,c.strike(20))
    }
    @Test fun maximumTargetUsesLong() {
        assertEquals(66630750000L,Challenge(name="Max",count=3650,multiplier=10000).target)
    }
}
