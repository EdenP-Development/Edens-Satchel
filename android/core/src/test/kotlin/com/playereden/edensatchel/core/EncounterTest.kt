package com.playereden.edensatchel.core

import org.junit.Test
import org.junit.Assert.*

class EncounterTest {
    private fun sample()=Encounter().add("Rook",12).add("Mira",18).add("Wolf",12)
    @Test fun deterministicTieOrder() {
        assertEquals(listOf(2L,1L,3L),sample().ordered().map { it.id })
        assertEquals(2L,sample().begin().activeId)
    }
    @Test fun roundsAndReverse() {
        val start=sample().begin()
        assertEquals(start,start.previous())
        val second=start.advance().advance().advance()
        assertEquals(2,second.round)
        assertEquals(2L,second.activeId)
        assertEquals(start.advance().advance(),second.previous())
    }
    @Test fun rosterLockedUntilStopped() {
        val running=sample().begin()
        assertTrue(runCatching { running.add("Other",1) }.isFailure)
        assertTrue(runCatching { running.remove(1) }.isFailure)
        assertTrue(runCatching { running.update(running.participants.first().copy(initiative=8)) }.isFailure)
        val changed=running.stop().remove(1).add("Other",1)
        assertEquals(listOf(2L,3L,4L),changed.participants.map { it.id })
        assertEquals(0,changed.round)
    }
    @Test fun roundtripAndInvalidRecords() {
        val active=sample().add("Åsa 🐉",-2).begin().advance()
        assertEquals(active,EncounterCodec.decode(EncounterCodec.encode(active)))
        assertEquals(Encounter(),EncounterCodec.decode("1:0:0"))
        assertTrue(runCatching { EncounterCodec.decode("1:1:9") }.isFailure)
        assertTrue(runCatching { EncounterCodec.decode("2:0:0\n1:0:/w==") }.isFailure)
        assertTrue(runCatching { Encounter().begin() }.isFailure)
        assertTrue(runCatching { Encounter().add(" ",0) }.isFailure)
    }
    @Test fun persistedTurnAndCorruptionProtection() {
        class Backend(var bytes:ByteArray?=null):RecordBackend {
            override fun read(maxBytes:Int)=bytes
            override fun replace(bytes:ByteArray) { this.bytes=bytes }
        }
        val backend=Backend()
        fun store()=LocalStore(backend,1,EncounterCodec,{Encounter()},{true})
        val active=sample().begin().advance()
        assertEquals(WriteStatus.OK,store().write(active))
        assertEquals(active,store().read().value)
        val corrupt="bad encounter".toByteArray()
        backend.bytes=corrupt
        assertEquals(ReadStatus.INVALID,store().read().status)
        assertEquals(WriteStatus.BLOCKED,store().write(active))
        assertArrayEquals(corrupt,backend.bytes)
    }
}
