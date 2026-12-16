package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class AdventureEngineTest {
    private fun definition(title:String="Fixture")=AdventureDefinition("fixture",1,title,"start",
        listOf(AdventureItem("gold","Gold"),AdventureItem("key","Key")),listOf("helped"),listOf(
            AdventureScene("start","Start","Choose.",false,listOf(
                AdventureChoice("earn","Earn","road",effects=listOf(AdventureEffect.AdjustItem("gold",20))),
                AdventureChoice("skip","Skip","road"))),
            AdventureScene("road","Road","A merchant.",false,listOf(
                AdventureChoice("help","Help","end",listOf(AdventureCondition.HasItem("gold",5)),listOf(
                    AdventureEffect.AdjustItem("gold",-5),AdventureEffect.AdjustItem("key",1),AdventureEffect.SetFlag("helped",true))),
                AdventureChoice("bad","Bad","end",effects=listOf(AdventureEffect.AdjustItem("key",1),AdventureEffect.AdjustItem("gold",-9999))),
                AdventureChoice("leave","Leave","end"))),
            AdventureScene("end","End","Done.",true)))
    private fun engine(title:String="Fixture")=AdventureEngine(ValidatedAdventure.validate(definition(title)).definition!!)
    @Test fun choicesAndConsequences() {
        val e=engine();val start=e.start("one")
        val road=e.apply(start,AdventureAction("a",0,"start","earn")).run
        assertEquals(20,road.inventory["gold"])
        val end=e.apply(road,AdventureAction("b",1,"road","help"))
        assertEquals(AdventureOutcome.APPLIED,end.outcome)
        assertEquals(15,end.run.inventory["gold"]);assertEquals(1,end.run.inventory["key"])
        assertEquals(true,end.run.flags["helped"]);assertEquals("end",end.run.sceneId)
        assertTrue(e.choices(end.run).isEmpty());assertTrue(start.inventory.isEmpty())
    }
    @Test fun independentRunsAndUnavailableChoice() {
        val e=engine()
        val a=e.apply(e.start("a"),AdventureAction("x",0,"start","earn")).run
        val b=e.apply(e.start("b"),AdventureAction("x",0,"start","skip")).run
        assertTrue(e.choices(a).any { it.id=="help" })
        assertFalse(e.choices(b).any { it.id=="help" })
        assertEquals(AdventureOutcome.UNAVAILABLE,e.apply(b,AdventureAction("y",1,"road","help")).outcome)
        assertTrue(b.inventory.isEmpty())
    }
    @Test fun failedEffectsDoNotPartiallyApply() {
        val e=engine();val run=e.apply(e.start("one"),AdventureAction("a",0,"start","earn")).run
        val result=e.apply(run,AdventureAction("b",1,"road","bad"))
        assertEquals(AdventureOutcome.EFFECT_LIMIT,result.outcome);assertSame(run,result.run)
        assertNull(run.inventory["key"]);assertEquals(20,run.inventory["gold"])
    }
    @Test fun duplicateConflictAndStale() {
        val e=engine();val a=AdventureAction("a",0,"start","earn")
        val first=e.apply(e.start("one"),a)
        val replay=e.apply(first.run,a)
        assertEquals(AdventureOutcome.DUPLICATE,replay.outcome);assertSame(first.run,replay.run);assertEquals(first.receipt,replay.receipt)
        assertEquals(AdventureOutcome.CONFLICT,e.apply(first.run,a.copy(choiceId="skip")).outcome)
        assertEquals(AdventureOutcome.STALE,e.apply(first.run,a.copy(id="b")).outcome)
    }
    @Test fun exactDefinitionIdentityPinned() {
        val e=engine();val run=e.start("one")
        assertEquals(AdventureOutcome.WRONG_DEFINITION,engine("Changed").apply(run,AdventureAction("a",0,"start","earn")).outcome)
        assertEquals(run.digest,engine().start("two").digest)
    }
    @Test fun boundedReceiptsRejectEvictedStaleAction() {
        val d=definition().copy(scenes=listOf(AdventureScene("start","Start","Choose.",false,listOf(
            AdventureChoice("loop","Loop","start"),AdventureChoice("end","End","end"))),AdventureScene("end","End","Done.",true)))
        val e=AdventureEngine(ValidatedAdventure.validate(d).definition!!)
        var run=e.start("one")
        repeat(70) { i -> run=e.apply(run,AdventureAction("a$i",i.toLong(),"start","loop")).run }
        assertEquals(64,run.receipts.size);assertEquals(70L,run.revision)
        assertEquals(AdventureOutcome.STALE,e.apply(run,AdventureAction("a0",0,"start","loop")).outcome)
    }
}
