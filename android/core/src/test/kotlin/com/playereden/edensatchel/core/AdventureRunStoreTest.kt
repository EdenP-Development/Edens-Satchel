package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class AdventureRunStoreTest {
    private class Backend:RecordBackend {
        var bytes:ByteArray?=null
        var failBefore=false
        var failAfter=false
        override fun read(maxBytes:Int)=bytes?.copyOf()
        override fun replace(bytes:ByteArray) {
            if(failBefore) throw java.io.IOException("before")
            this.bytes=bytes.copyOf()
            if(failAfter) throw java.io.IOException("after")
        }
    }
    private fun adventure(title:String="Test")=ValidatedAdventure.validate(AdventureDefinition("test",1,title,"start",
        listOf(AdventureItem("gold","Gold")),listOf("helped"),listOf(
            AdventureScene("start","Start","Choose.",false,listOf(AdventureChoice("earn","Earn","end",
                effects=listOf(AdventureEffect.AdjustItem("gold",20),AdventureEffect.SetFlag("helped",true))))),
            AdventureScene("end","End","Done.",true)))).definition!!
    private val action=AdventureAction("a",0,"start","earn")
    @Test fun restartAndDuplicateRewardProtection() {
        val b=Backend();val a=adventure()
        assertEquals(AdventureCommitStatus.SAVED,AdventureRunStore(b,a).start("one").status)
        assertEquals(AdventureCommitStatus.SAVED,AdventureRunStore(b,a).apply(action).status)
        val fresh=AdventureRunStore(b,a)
        val run=fresh.read().value!!
        assertEquals("end",run.sceneId);assertEquals(20,run.inventory["gold"]);assertEquals(true,run.flags["helped"])
        val before=b.bytes!!.copyOf()
        assertEquals(AdventureOutcome.DUPLICATE,fresh.apply(action).outcome)
        assertArrayEquals(before,b.bytes)
    }
    @Test fun failedBeforeReplacementPreservesOldBytes() {
        val b=Backend();val a=adventure();val s=AdventureRunStore(b,a)
        s.start("one");val before=b.bytes!!.copyOf();b.failBefore=true
        assertEquals(AdventureCommitStatus.UNCERTAIN,s.apply(action).status)
        assertArrayEquals(before,b.bytes);b.failBefore=false
        assertEquals(AdventureCommitStatus.SAVED,AdventureRunStore(b,a).apply(action).status)
    }
    @Test fun failureAfterReplacementVerifiedByReadback() {
        val b=Backend();val a=adventure();val s=AdventureRunStore(b,a)
        s.start("one");b.failAfter=true
        assertEquals(AdventureCommitStatus.SAVED,s.apply(action).status)
        assertEquals(AdventureOutcome.DUPLICATE,AdventureRunStore(b,a).apply(action).outcome)
    }
    @Test fun corruptAndFutureRecordsProtected() {
        for(raw in listOf("broken","eden-local\n2\nunknown")) {
            val b=Backend();b.bytes=raw.toByteArray();val s=AdventureRunStore(b,adventure())
            assertEquals(AdventureCommitStatus.BLOCKED,s.start("one").status)
            assertEquals(AdventureCommitStatus.BLOCKED,s.apply(action).status)
            assertArrayEquals(raw.toByteArray(),b.bytes)
        }
    }
    @Test fun mismatchedDefinitionAndExistingSlotProtected() {
        val b=Backend();val s=AdventureRunStore(b,adventure());s.start("one")
        val before=b.bytes!!.copyOf()
        assertEquals("one",s.start("two").run!!.id)
        assertEquals(AdventureCommitStatus.BLOCKED,AdventureRunStore(b,adventure("Changed")).start("two").status)
        assertArrayEquals(before,b.bytes)
    }
    @Test fun codecRejectsInvalidInventoryAndReceipt() {
        val a=adventure();val e=AdventureEngine(a);val codec=AdventureRunCodec(a)
        val text=codec.encode(e.apply(e.start("one"),action).run)
        assertEquals(text,codec.encode(codec.decode(text)))
        assertTrue(runCatching { codec.decode(text.replace("gold:20","gold:10000")) }.isFailure)
        assertTrue(runCatching { codec.decode(text.replace("a:0:start:earn:end:1","a:0:start:earn:start:1")) }.isFailure)
    }
}
