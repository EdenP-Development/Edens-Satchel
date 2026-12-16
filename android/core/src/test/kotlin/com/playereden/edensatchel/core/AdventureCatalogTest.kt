package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class AdventureCatalogTest {
    private class Backend:RecordBackend {
        var bytes:ByteArray?=null
        override fun read(maxBytes:Int)=bytes?.copyOf()
        override fun replace(bytes:ByteArray) { this.bytes=bytes.copyOf() }
    }
    private fun definition(id:String,revision:Int=1,title:String=id)=ValidatedAdventure.validate(
        AdventureDefinition(id,revision,title,"start",listOf(AdventureItem("coin","Coin")),emptyList(),listOf(
            AdventureScene("start","Start","Choose.",false,listOf(AdventureChoice("go","Go","end",effects=listOf(AdventureEffect.AdjustItem("coin",1))))),
            AdventureScene("end","End","Done.",true)))).definition!!
    private val a=definition("lantern")
    private val b=definition("breakfast")
    private val records=mutableMapOf<Pair<AdventureKey,Int>,Backend>()
    private fun catalog(vararg definitions:ValidatedAdventure)=AdventureCatalog(definitions.toList()) { k,s ->
        records.getOrPut(k to s){Backend()}
    }
    @Test fun distinctStoriesAndPinnedRuns() {
        val c=catalog(a,b)
        val ka=AdventureKey.of(a);val kb=AdventureKey.of(b)
        val x=c.begin(ka,"one").first!!;val y=c.begin(kb,"two").first!!
        assertEquals(0,x.slot);assertEquals(0,y.slot);assertNotEquals(x,y)
        val before=records.getValue(kb to 0).bytes!!.copyOf()
        assertEquals(AdventureCommitStatus.SAVED,c.apply(x,"one",AdventureAction("go",0,"start","go")).status)
        assertArrayEquals(before,records.getValue(kb to 0).bytes)
        val fresh=catalog(b,a)
        assertEquals("end",fresh.read(x).value!!.sceneId)
        assertEquals("start",fresh.read(y).value!!.sceneId)
    }
    @Test fun newRevisionDoesNotReplaceOld() {
        val old=catalog(a)
        val location=old.begin(AdventureKey.of(a),"original").first!!
        val before=records.getValue(location.key to 0).bytes!!.copyOf()
        val next=definition("lantern",2)
        val updated=catalog(a,next)
        assertNotEquals(location,updated.begin(AdventureKey.of(next),"new").first)
        assertArrayEquals(before,records.getValue(location.key to 0).bytes)
        assertEquals("original",updated.read(location).value!!.id)
    }
    @Test fun conflictingRevisionRejected() {
        assertTrue(runCatching { catalog(a,definition("lantern",1,"Changed")) }.isFailure)
        assertTrue(runCatching { catalog(a,a) }.isFailure)
    }
    @Test fun missingDefinitionAndInvalidSlotBlocked() {
        val c=catalog(a);val key=AdventureKey.of(b)
        assertEquals(AdventureCommitStatus.BLOCKED,c.begin(key,"new").second.status)
        assertEquals(ReadStatus.UNAVAILABLE,c.read(AdventureLocation(key,0)).status)
        assertEquals(ReadStatus.UNAVAILABLE,c.read(AdventureLocation(AdventureKey.of(a),8)).status)
    }
}
