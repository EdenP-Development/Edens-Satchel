package com.playereden.edensatchel.core

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class DiceTest {
    @Test fun standardDice() {
        assertEquals(listOf(4,6,8,10,12,20,100), Die.entries.map { it.sides })
    }
    @Test fun allFacesInRange() {
        val roller = DiceRoller(Random(42))
        Die.entries.forEach { die ->
            repeat(100) {
                val r = roller.roll(RollRequest(die,20))
                assertEquals(20,r.faces.size)
                assertTrue(r.faces.all { it in 1..die.sides })
            }
        }
    }
    @Test fun modifiersAndIndividualFaces() {
        val r = RollResult(RollRequest(Die.D6,3,-4),listOf(1,3,6))
        assertEquals(10,r.subtotal)
        assertEquals(6,r.total)
        assertEquals(-998,RollResult(RollRequest(Die.D4,1,-999),listOf(1)).total)
    }
    @Test fun seededRepeatability() {
        val a = DiceRoller(Random(77))
        val b = DiceRoller(Random(77))
        repeat(40) { assertEquals(a.roll(RollRequest(Die.D20,3,2)),b.roll(RollRequest(Die.D20,3,2))) }
    }
    @Test fun requestBounds() {
        for (count in listOf(0,21,Int.MAX_VALUE)) {
            assertThrows(IllegalArgumentException::class.java) { RollRequest(Die.D20,count) }
        }
        for (modifier in listOf(-1000,1000,Int.MIN_VALUE)) {
            assertThrows(IllegalArgumentException::class.java) { RollRequest(Die.D20,1,modifier) }
        }
    }
    @Test fun invalidResultsRejected() {
        assertThrows(IllegalArgumentException::class.java) { RollResult(RollRequest(Die.D6),listOf(0)) }
        assertThrows(IllegalArgumentException::class.java) { RollResult(RollRequest(Die.D6),listOf(7)) }
        assertThrows(IllegalArgumentException::class.java) { RollResult(RollRequest(Die.D6),emptyList()) }
    }
    @Test fun maximumBoundedTotal() {
        assertEquals(2999,RollResult(RollRequest(Die.D100,20,999),List(20){100}).total)
    }
}
