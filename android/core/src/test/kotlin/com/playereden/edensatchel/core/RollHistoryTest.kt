package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class RollHistoryTest {
    private fun entry(face: Int) = RollResult(RollRequest(Die.D100, 1, -2), listOf(face))
    @Test fun newestFirstAndBounded() {
        var history = emptyList<RollResult>()
        for (i in 1..40) history = RollHistory.append(history, entry(i))
        assertEquals(30, history.size)
        assertEquals(entry(40), history.first())
        assertEquals(entry(11), history.last())
    }
    @Test fun exactRoundTripIncludingDuplicates() {
        val entries = listOf(entry(100), entry(100), RollResult(RollRequest(Die.D4, 2, 999), listOf(1,4)))
        assertEquals(entries, RollHistory.decode(RollHistory.encode(entries)))
        assertEquals(emptyList<RollResult>(), RollHistory.decode(""))
    }
    @Test fun invalidRecordsRejected() {
        listOf("20:0:21","3:0:1","20:1000:1","20:0:","20:0:1:2",List(31){"20:0:1"}.joinToString("\n")).forEach {
            assertTrue(runCatching { RollHistory.decode(it) }.isFailure)
        }
    }
    @Test fun appendCopiesResolvedFaces() {
        val mutable = mutableListOf(5)
        val result = RollResult(RollRequest(Die.D6), mutable)
        val history = RollHistory.append(emptyList(), result)
        mutable[0] = 2
        assertEquals(listOf(5), history.first().faces)
    }
}
