package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class AuthoringKitTest {
    @Test fun conditionalExampleBothPaths() {
        val bytes=java.io.File("../..","examples/adventures/bridge-bell.json").readBytes()
        val validation=AdventureImport.validate(bytes)
        assertTrue(validation.diagnostics.isEmpty())
        val d=validation.definition!!
        val e=AdventureEngine(d)
        val helped=e.apply(e.start("helped"),AdventureAction("a",0,"bank","help")).run
        assertEquals(1,helped.inventory["bell"])
        assertEquals(setOf("return","path"),e.choices(helped).map { it.id }.toSet())
        val ferry=e.apply(helped,AdventureAction("b",1,"bridge","return"))
        assertEquals(AdventureOutcome.APPLIED,ferry.outcome)
        assertEquals("ferry",ferry.run.sceneId)
        assertTrue(ferry.run.inventory.isEmpty())
        val walked=e.apply(e.start("walked"),AdventureAction("c",0,"bank","walk")).run
        assertEquals(listOf("path"),e.choices(walked).map { it.id })
        assertEquals("path",e.apply(walked,AdventureAction("d",1,"bridge","path")).run.sceneId)
        assertEquals(AdventureKey.of(d),AdventureKey.of(AdventureImport.validate(AdventureExport.encode(d)).definition!!))
    }
}
