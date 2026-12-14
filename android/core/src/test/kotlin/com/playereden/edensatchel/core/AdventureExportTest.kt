package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class AdventureExportTest {
    private fun fixture(title:String="A \"quoted\" title",narrative:String="A path\\ through the woods.\n\t\uD83C\uDF33")=ValidatedAdventure.validate(
        AdventureDefinition("fixture",1,title,"start",listOf(AdventureItem("coin","Coin")),listOf("ready"),listOf(
            AdventureScene("start","Start",narrative,false,listOf(
                AdventureChoice("go","Go","end",listOf(AdventureCondition.FlagEquals("ready",false)),
                    listOf(AdventureEffect.AdjustItem("coin",1),AdventureEffect.SetFlag("ready",true))),
                AdventureChoice("loop","Wait","start",listOf(AdventureCondition.HasItem("coin",1)),emptyList()))),
            AdventureScene("end","End","Done.",true)))).definition!!
    @Test fun roundtripPreservesIdentityAndAllTypedFields() {
        val d=fixture()
        val encoded=AdventureExport.encode(d)
        val restored=AdventureImport.validate(encoded).definition!!
        assertEquals(d.definition,restored.definition)
        assertEquals(AdventureIdentity.digest(d),AdventureIdentity.digest(restored))
        assertArrayEquals(encoded,AdventureExport.encode(restored))
    }
    @Test fun formattingDoesNotChangeCanonicalExport() {
        val bytes=AdventureExport.encode(fixture())
        val restored=AdventureImport.validate((" \n"+bytes.decodeToString()+"\n ").toByteArray()).definition!!
        assertArrayEquals(bytes,AdventureExport.encode(restored))
    }
    @Test fun rejectsMalformedUnicodeInsteadOfReplacingCharacters() {
        assertTrue(runCatching { AdventureExport.encode(fixture(title="\uD800")) }.isFailure)
    }
    @Test fun rejectsExchangeOversizeWithoutTruncation() {
        val d=fixture().definition
        val scenes=d.scenes+List(80) { AdventureScene("extra-$it","Extra","x".repeat(8000),true) }
        val big=ValidatedAdventure.validate(d.copy(scenes=scenes)).definition!!
        assertTrue(runCatching { AdventureExport.encode(big) }.isFailure)
    }
    @Test fun checkedInExampleIsPlayableAndRoundtrips() {
        val bytes=java.io.File("../..","examples/adventures/lost-coin.json").readBytes()
        val d=AdventureImport.validate(bytes).definition!!
        val e=AdventureEngine(d)
        val result=e.apply(e.start("example"),AdventureAction("collect",0,"road","collect"))
        assertEquals(AdventureOutcome.APPLIED,result.outcome)
        assertEquals(1,result.run.inventory["coin"])
        assertEquals(true,result.run.flags["collected"])
        assertEquals(d.definition,AdventureImport.validate(AdventureExport.encode(d)).definition!!.definition)
    }
}
