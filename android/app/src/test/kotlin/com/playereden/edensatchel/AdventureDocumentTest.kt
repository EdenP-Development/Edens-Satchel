package com.playereden.edensatchel

import com.playereden.edensatchel.core.*
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class AdventureDocumentTest {
    private val definition=BuiltInAdventures.breakfast
    @Test fun exactDefinitionExport() {
        val out=ByteArrayOutputStream()
        assertTrue(AdventureDocument.writeAndVerify(definition,{out},{ByteArrayInputStream(out.toByteArray())}))
        val restored=AdventureImport.validate(out.toByteArray()).definition!!
        assertEquals(AdventureKey.of(definition),AdventureKey.of(restored))
    }
    @Test fun mismatchedReadbackRejected() {
        assertFalse(AdventureDocument.writeAndVerify(definition,{ByteArrayOutputStream()},{ByteArrayInputStream(byteArrayOf(0))}))
    }
    @Test fun unavailableStreamsRejected() {
        assertFalse(AdventureDocument.writeAndVerify(definition,{null},{null}))
        assertFalse(AdventureDocument.writeAndVerify(definition,{ByteArrayOutputStream()},{null}))
    }
}
