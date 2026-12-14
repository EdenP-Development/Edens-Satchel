package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class AdventureLibraryTest {
    private class Backend:RecordBackend {
        var bytes:ByteArray?=null
        var unavailable=false
        override fun read(maxBytes:Int):ByteArray? {
            if(unavailable) throw java.io.IOException("unavailable")
            return bytes?.copyOf()
        }
        override fun replace(bytes:ByteArray) { this.bytes=bytes.copyOf() }
    }
    private val adventure=ValidatedAdventure.validate(AdventureDefinition("test",1,"Test","start",
        listOf(AdventureItem("coin","Coin")),emptyList(),listOf(
            AdventureScene("start","Start","Choose.",false,listOf(
                AdventureChoice("earn","Earn","end",effects=listOf(AdventureEffect.AdjustItem("coin",1))),
                AdventureChoice("leave","Leave","end"))),
            AdventureScene("end","End","Done.",true)))).definition!!
    private val backends=List(AdventureLibrary.SLOT_COUNT){Backend()}
    private fun library()=AdventureLibrary(adventure){backends[it]}
    @Test fun independentJourneysAndReload() {
        val a=library()
        assertEquals(0,a.begin("first").first)
        assertEquals(AdventureCommitStatus.SAVED,a.apply(0,"first",AdventureAction("a",0,"start","earn")).status)
        val before=backends[0].bytes!!.copyOf()
        assertEquals(1,a.begin("second").first)
        assertEquals(AdventureCommitStatus.SAVED,a.apply(1,"second",AdventureAction("a",0,"start","leave")).status)
        val fresh=library()
        assertEquals(1,fresh.read(0).value!!.inventory["coin"])
        assertTrue(fresh.read(1).value!!.inventory.isEmpty())
        assertArrayEquals(before,backends[0].bytes)
    }
    @Test fun preservesExistingSlotZeroAndDuplicateBegin() {
        AdventureRunStore(backends[0],adventure).start("legacy")
        val before=backends[0].bytes!!.copyOf()
        val a=library()
        assertEquals(0,a.begin("legacy").first)
        assertEquals(1,a.begin("new").first)
        assertArrayEquals(before,backends[0].bytes)
    }
    @Test fun corruptAndUnavailableSlotsNeverReused() {
        backends[0].bytes="bad".toByteArray()
        backends[1].unavailable=true
        val a=library()
        assertEquals(2,a.begin("new").first)
        assertArrayEquals("bad".toByteArray(),backends[0].bytes)
        assertNull(backends[1].bytes)
        assertEquals(ReadStatus.INVALID,a.entries()[0].status)
        assertEquals(ReadStatus.UNAVAILABLE,a.entries()[1].status)
    }
    @Test fun fullLibraryDoesNotOverwrite() {
        val a=library()
        repeat(AdventureLibrary.SLOT_COUNT) { assertEquals(it,a.begin("run$it").first) }
        val before=backends.map { it.bytes!!.copyOf() }
        assertEquals(AdventureCommitStatus.BLOCKED,a.begin("extra").second.status)
        backends.forEachIndexed { i,b -> assertArrayEquals(before[i],b.bytes) }
    }
    @Test fun wrongRunCannotMutateAnotherSlot() {
        val a=library();a.begin("one");a.begin("two")
        val before=backends[1].bytes!!.copyOf()
        assertEquals(AdventureCommitStatus.BLOCKED,a.apply(1,"one",AdventureAction("a",0,"start","earn")).status)
        assertArrayEquals(before,backends[1].bytes)
    }
}
