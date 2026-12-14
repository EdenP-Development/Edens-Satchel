package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class AdventureModelTest {
    private fun sample()=AdventureDefinition("sample",1,"Sample","start",listOf(AdventureItem("key","Key")),listOf("helped"),
        listOf(AdventureScene("start","Start","Choose.",false,listOf(AdventureChoice("help","Help","end",effects=listOf(AdventureEffect.AdjustItem("key",1))))),
            AdventureScene("end","End","Done.",true)))
    @Test fun validDefinition() {
        val result=ValidatedAdventure.validate(sample())
        assertNotNull(result.definition)
        assertTrue(result.diagnostics.isEmpty())
    }
    @Test fun duplicateSceneAndMissingTarget() {
        val d=sample()
        val result=ValidatedAdventure.validate(d.copy(scenes=listOf(d.scenes.first().copy(choices=listOf(AdventureChoice("go","Go","missing"))),d.scenes.first())))
        assertNull(result.definition)
        assertTrue(result.diagnostics.any { it.code=="E_DUPLICATE" })
        assertTrue(result.diagnostics.any { it.code=="E_REF" })
    }
    @Test fun rejectsUnknownEffectsAndInvalidQuantity() {
        val d=sample()
        val choice=d.scenes.first().choices.first().copy(effects=listOf(AdventureEffect.AdjustItem("unknown",0)))
        val result=ValidatedAdventure.validate(d.copy(scenes=listOf(d.scenes.first().copy(choices=listOf(choice)),d.scenes.last())))
        assertNull(result.definition)
        assertTrue(result.diagnostics.any { it.code=="E_QUANTITY" })
        assertTrue(result.diagnostics.any { it.code=="E_REF" })
    }
    @Test fun unreachableEndingRejected() {
        val d=sample()
        val result=ValidatedAdventure.validate(d.copy(scenes=listOf(d.scenes.first().copy(choices=listOf(AdventureChoice("loop","Loop","start"))),d.scenes.last())))
        assertNull(result.definition)
        assertTrue(result.diagnostics.any { it.code=="E_NO_REACHABLE_END" })
    }
    @Test fun warningsDoNotClaimConditionalPlayability() {
        val d=sample()
        val choice=d.scenes.first().choices.first().copy(conditions=listOf(AdventureCondition.FlagEquals("helped",true)))
        val result=ValidatedAdventure.validate(d.copy(scenes=listOf(d.scenes.first().copy(choices=listOf(choice)),d.scenes.last(),AdventureScene("unused","Unused","Unused.",true))))
        assertNotNull(result.definition)
        assertEquals(setOf("W_CONDITIONAL_DEAD_END","W_UNREACHABLE"),result.diagnostics.map { it.code }.toSet())
    }
    @Test fun nestedListsAreIndependentAndUnmodifiable() {
        val d=sample()
        val effects=mutableListOf<AdventureEffect>(AdventureEffect.AdjustItem("key",1))
        val choices=mutableListOf(d.scenes.first().choices.first().copy(effects=effects))
        val scenes=mutableListOf(d.scenes.first().copy(choices=choices),d.scenes.last())
        val validated=ValidatedAdventure.validate(d.copy(scenes=scenes)).definition!!.definition
        effects.clear();choices.clear();scenes.clear()
        assertEquals(2,validated.scenes.size)
        assertEquals(1,validated.scenes.first().choices.first().effects.size)
        assertTrue(runCatching { (validated.scenes as MutableList).clear() }.isFailure)
    }
    @Test fun boundsAndEndingRules() {
        val d=sample()
        assertNull(ValidatedAdventure.validate(d.copy(format=2)).definition)
        assertNull(ValidatedAdventure.validate(d.copy(scenes=List(129){d.scenes.first()})).definition)
        assertNull(ValidatedAdventure.validate(d.copy(scenes=listOf(d.scenes.first().copy(ending=true),d.scenes.last()))).definition)
    }
}
