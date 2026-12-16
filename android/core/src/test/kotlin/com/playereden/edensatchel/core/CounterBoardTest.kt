package com.playereden.edensatchel.core
import org.junit.Assert.*
import org.junit.Test
class CounterBoardTest {
    @Test fun independentCounters() {
        val board=CounterBoard().add("Health",20).add("Health",5).adjust(1,-3)
        assertEquals(listOf(17,5),board.entries.map { it.value })
    }
    @Test fun boundsAndStableIdentity() {
        val board=CounterBoard().add("Gold",999999).adjust(1,Int.MAX_VALUE)
        assertEquals(999999,board.entries.single().value)
        assertEquals(2L,board.remove(1).add("Turns",0).entries.single().id)
        assertEquals(-999999,board.adjust(1,Int.MIN_VALUE).entries.single().value)
    }
    @Test fun codecRoundTrip() {
        val board=CounterBoard().add("Élan: HP", -4).add("Gold",0).remove(1)
        assertEquals(board,CounterBoardCodec.decode(CounterBoardCodec.encode(board)))
        assertEquals(CounterBoard(),CounterBoardCodec.decode("1"))
    }
    @Test fun rejectsInvalidData() {
        assertTrue(runCatching { CounterBoard().add(" ",0) }.isFailure)
        assertTrue(runCatching { CounterBoard().add("HP",1000000) }.isFailure)
        assertTrue(runCatching { CounterBoardCodec.decode("1\n1:0:SF A=") }.isFailure)
        var board=CounterBoard()
        repeat(24) { board=board.add("Counter",0) }
        assertTrue(runCatching { board.add("Overflow",0) }.isFailure)
    }
}
